package nl.vpro.sourcingservice;

import io.github.yskszk63.jnhttpmultipartformdatabodypublisher.MultipartFormDataBodyPublisher;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.logging.log4j.CloseableThreadContext;
import org.apache.logging.log4j.ThreadContext;
import org.apache.tika.mime.*;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.windowed.WindowedRateLimiter;
import org.meeuw.time.TimeUtils;
import org.springframework.jmx.export.annotation.ManagedAttribute;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import nl.vpro.domain.media.AVFileFormat;
import nl.vpro.domain.media.update.UploadResponse;
import nl.vpro.logging.simple.Level;
import nl.vpro.logging.simple.SimpleLogger;
import nl.vpro.util.*;

import static nl.vpro.i18n.MultiLanguageString.en;
import static nl.vpro.i18n.MultiLanguageString.nl;


/**
 * Straight forward client for some relevant parts of the
 * sourcing services (
 * '<a href="https://test.sourcing-audio.cdn.npoaudio.nl/api/documentation">audio</a>'
 * '<a href="https://test.sourcing-video.cdn.npoaudio.nl/api/documentation">video</a>').
 *  <p>
 * <a href='https://sourcing-service.acc.metadata.bijnpo.nl/docs#endpoints-POSTapi-ingest--assetIngest--multipart-assetonly'>version 2</a>
 *
 */
@Log4j2
public abstract class AbstractSourcingServiceImpl implements SourcingService {

    public static final String NAME = "NPO Sourcing Service";

    private static final String FILE   = "file";

    private static final ObjectMapper MAPPER = new JsonMapper();
    private static final ObjectReader V2READER;
    private static final ObjectReader JSONREADER;
    static {
        V2READER = MAPPER.readerFor(StatusResponse.class).with(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION);
        JSONREADER = MAPPER.readerFor(ObjectNode.class).with(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION);

    }

    /**
     * How often to report that we are still waiting for the response of an upload, after the whole file was sent.
     */
    static final Duration WAITING_INTERVAL = Duration.ofSeconds(5);

    /**
     * Its own scheduler, so that its threads never have an upload phase ({@code UploadUtils}) set: in the GUI a message replaces the previous one of
     * the same upload and phase, and like the progress messages (logged from threads of the http client), the waiting messages must have no phase.
     */
    private static final ScheduledExecutorService WAITING_SCHEDULER = Executors.newSingleThreadScheduledExecutor(
        Thread.ofPlatform().name(AbstractSourcingServiceImpl.class.getSimpleName() + "-waiting").daemon(true).factory()
    );

    private final HttpClient client = HttpClient
        .newBuilder()
        .version(HttpClient.Version.HTTP_1_1) // GOAWAY trouble?
        .build();

    private final Configuration configuration;

    private final MeterRegistry meterRegistry;

    /**
     * 'Unlimited' is represented by this value for {@link WindowedRateLimiter#getAllowedPerWindow()}, so that the window is
     * maintained, and calls are still counted.
     */
    private static final long UNLIMITED = Long.MAX_VALUE;

    /**
     * Limits the number of status calls, to protect the sourcing service. Per {@link Caller}, so that background processes can't use up all calls for interactive ones.
     */
    private final Map<Caller, WindowedRateLimiter> statusRateLimiters = new EnumMap<>(Caller.class);

    AbstractSourcingServiceImpl(
        Configuration configuration,
        MeterRegistry meterRegistry) {

        this.configuration = configuration;
        this.meterRegistry = meterRegistry;
        this.statusRateLimiters.put(Caller.BACKGROUND, WindowedRateLimiter.builder()
            .window(configuration.statusWindow())
            .bucketCount(configuration.bucketCount())
            .allowedPerWindow(allowed(configuration.statusAllowedPerWindow()))
            .maxPerBucket(configuration.statusMaxPerBucket())
            .build());
        this.statusRateLimiters.put(Caller.INTERACTIVE, WindowedRateLimiter.builder()
            .window(configuration.statusWindow())
            .bucketCount(configuration.bucketCount())
            .allowedPerWindow(allowed(configuration.interactiveStatusAllowedPerWindow()))
            .maxPerBucket(configuration.interactiveStatusMaxPerBucket())
            .build());

        log.info("Initializing {} with configuration {}", this.getClass().getSimpleName(), configuration);
    }


    protected  String getFileName(String mid, String mimeType) {
        String ext;
        final String defaultExt = "." + defaultFormat().name().toLowerCase();
        try {

            MimeType tika = MimeTypes.getDefaultMimeTypes().getRegisteredMimeType(mimeType);
            if (tika == null) {
                tika = MimeTypes.getDefaultMimeTypes().forName(mimeType);
            }
            if (!tika.getExtensions().isEmpty()) {
                if (tika.getExtensions().contains(defaultExt)) {
                    ext = defaultExt;
                } else {
                    ext = tika.getExtension();
                }
            } else {
                ext = defaultExt;
            }
        } catch (MimeTypeException e) {
            log.warn(e.getMessage(), e);
            ext = defaultExt;
        }
        return mid + ext;
    }

    protected abstract AVFileFormat defaultFormat();




    @Override
    public CompletableFuture<UploadResponse> upload(
        SimpleLogger logger,
        String mid,
        long fileSize,
        String contentType,
        InputStream inputStream,
        @Nullable String profile,
        @Nullable String errors
    ) {
        final HttpRequest.Builder uploadRequestBuilder = uploadRequestBuilder(mid);

        final MultipartFormDataBodyPublisher body = new MultipartFormDataBodyPublisher();
        final String fileName = getFileName(mid, contentType);
        AtomicReference<FileSizeFormatter> formatter = new AtomicReference<>(FileSizeFormatter.DEFAULT.withPattern("#"));
        AtomicReference<String> prev = new AtomicReference<>("");
        final var mdc = ThreadContext.getImmutableContext();
        final AtomicReference<Instant> sent = new AtomicReference<>();
        final AtomicReference<ScheduledFuture<?>> waiting = new AtomicReference<>();
        final AtomicBoolean done = new AtomicBoolean(false);
        body.addChannel(FILE, fileName,
            () -> WrappedReadableByteChannel
                .builder()
                .inputStream(inputStream)
                .batchSize((long) configuration.chunkSize())
                .consumer(l -> {
                        try (var ignored = CloseableThreadContext.putAll(mdc)) {
                            String progress = formatter.get().format(l);
                            while (prev.get().equals(progress)) {
                                formatter.set(formatter.get().withExtraDigit());
                                progress = formatter.get().format(l);
                            }
                            prev.set(progress);
                            logger.info(
                                en("Uploaded %s/%s to %s")
                                    .nl("Geüpload %s/%s naar %s")
                                    .formatted(
                                        progress,
                                        FileSizeFormatter.DEFAULT.format(fileSize),
                                        configuration.cleanBaseUrl()));

                            if (l == fileSize && sent.compareAndSet(null, Instant.now())) {
                                logger.info(
                                    en("Ready. Waiting for response")
                                        .nl("Klaar. Wacht op antwoord")
                                );
                                // Processing a large file may take minutes before the sourcing service responds, so show that we are still waiting
                                waiting.set(WAITING_SCHEDULER.scheduleAtFixedRate(() -> {
                                    try (var ignored2 = CloseableThreadContext.putAll(mdc)) {
                                        logger.info(
                                            en("Ready. Waiting for response (%s)")
                                                .nl("Klaar. Wacht op antwoord (%s)")
                                                .formatted(waited(sent.get()))
                                                .get()
                                        );
                                    }
                                }, WAITING_INTERVAL.toSeconds(), WAITING_INTERVAL.toSeconds(), TimeUnit.SECONDS));
                                if (done.get()) {
                                    // the request completed already, while this was being scheduled
                                    waiting.get().cancel(false);
                                }
                            }
                        }
                    }
                )
                .build(),
            contentType
        );
        if (profile != null) {
            logger.info("Profile for {}: {}", mid, profile);
            body.add("profile", profile);
        }
        String callbackUrl = getCallbackUrl(mid);
        if (callbackUrl != null) {
            String authentication = configuration.callbackAuthentication();
            // log before adding the authentication, which must not end up in logs (also not when it is a query parameter)
            logger.info("Callback URL for {}: {}{}", mid, callbackUrl, authentication == null ? "" : " (with authentication)");
            if (authentication != null) {
                if (configuration.useParameterAuthentication()) {
                    callbackUrl = URLUtils.addQueryParameter(callbackUrl, "authentication", authentication);
                } else {
                    callbackUrl = URLUtils.addAuthentication(callbackUrl, authentication);
                }
            }
            body.add("callback_url", callbackUrl);
        } else {
            logger.debug("No callback URL configured for {}", mid);
        }

        final HttpRequest post = uploadRequestBuilder
            .header("Content-Type", body.contentType())
            .POST(body)
            .build();

        logger.info(en("Posting {} for {} to {}")
            .nl("Posting {} voor {} naar {}").slf4jArgs(fileName, mid, post.uri()));

        final CompletableFuture<HttpResponse<String>> asyncSend = client.sendAsync(post, HttpResponse.BodyHandlers.ofString())
            .whenComplete((response, throwable) -> {
                done.set(true);
                final ScheduledFuture<?> w = waiting.get();
                if (w != null) {
                    w.cancel(false);
                }
                if (sent.get() != null) {
                    try (var ignored = CloseableThreadContext.putAll(mdc)) {
                        logger.info(
                            (response == null ?
                                en("No response after waiting %s")
                                    .nl("Geen antwoord na %s wachten") :
                                en("Response after waiting %s")
                                    .nl("Antwoord na %s wachten")
                            ).formatted(waited(sent.get())).get()
                        );
                    }
                }
            });


        return asyncSend.thenApply((response) -> {
            final boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
            meter("upload", response);

            if (!success) {
                logger.warn("Status code for {}: {}", post.uri(), response.statusCode());
            }  else {
                logger.info("Status code for {}: {}", post.uri(), response.statusCode());

            }


            String status;
            String responseBody;
            try {
                final JsonNode bodyNode = JSONREADER.readTree(response.body());
                logger.info("{} {}", mid, ResponseBodies.redact(bodyNode.toString()));
                status = Optional.ofNullable(bodyNode.get("status")).map(JsonNode::stringValue).orElse("<no status>");
                responseBody = Optional.ofNullable(bodyNode.get("response")).map(JsonNode::stringValue).orElse("<no response>");
                if (!success) {
                    throw new SourcingServiceException(response.statusCode(), ResponseBodies.redact(bodyNode.toString()));
                }
            } catch (SourcingServiceException sse) {
                throw sse;
            } catch (Exception e) {
                if (success) {
                    logger.error(response.uri() + ":" + e.getClass() + " " + e.getMessage(), e);
                }
                status = null;
                responseBody = null;
            }

            // Silly sourcing service gives HTML back on 404's, and on errors a debug page with everything about the request (including our
            // credentials). Only a short, redacted summary goes to the upload logger (so to the GUI) and into the UploadResponse. The body
            // itself is logged once, as it is, only to the server log (which is not accessible to users), as it may help to understand problems.
            // Not for a 404: that is clear enough, and its page contains nothing but markup.
            final boolean html = isHtml(response);
            final String summary = ResponseBodies.summary(ResponseBodies.text(response.body(), html));
            final String httpBody = html ? "HTML:" + summary : summary;
            if (!success && response.statusCode() != 404 && response.body() != null && !response.body().isBlank()) {
                log.warn("{} {} {}: {}", mid, response.uri(), response.statusCode(), response.body());
            }

            logger.log(success ? Level.INFO : Level.ERROR,
                nl("{} {} geüpload: {} ({}) {} {}")
                    .en("{} {} uploaded: {} ({}) {} {}")
                        .slf4jArgs(
                            mid,
                            response.uri(),
                            status == null ? "no status" : status, response.statusCode(),
                            FileSizeFormatter.DEFAULT.format(fileSize),
                            httpBody).build());

            boolean retryable = true;
            if (response.statusCode() == 404) {
                retryable = false;
            }


            return new UploadResponse(
                mid,
                response.statusCode(),
                status,
                responseBody == null ? httpBody : responseBody,
                fileSize,
                "v2:" + configuration.cleanBaseUrl(),
                retryable
            );
        });
   }


    @Override
    public Optional<StatusResponse> status(String mid, Caller caller) throws IOException, InterruptedException {
        acquireStatusPermit(mid, caller);
        final HttpRequest statusRequest = statusRequest(mid);
        final HttpResponse<String> statusResponse = client.send(statusRequest, HttpResponse.BodyHandlers.ofString());
        meter("status", statusResponse);
        if (statusResponse.statusCode() >= 400 && statusResponse.statusCode() < 500) {
            log.info("{} {}: {}", caller, mid, statusResponse.statusCode());
            return Optional.empty();
        }
        if (statusResponse.statusCode() > 299) {
            throw new IllegalArgumentException(statusRequest + ":" + statusResponse.statusCode() + ":" + summary(statusResponse));
        }

        return Optional.of(V2READER.forType(StatusResponse.class).readValue(statusResponse.body()));
    }

    @Override
    public DeleteResponse delete(String mid, int daysBeforeHardDelete) throws IOException, InterruptedException {
        final HttpRequest statusRequest = deleteRequest(mid, daysBeforeHardDelete);
        final HttpResponse<String> statusResponse = client.send(statusRequest, HttpResponse.BodyHandlers.ofString());
        meter("status.delete", statusResponse);
        if (statusResponse.statusCode() == 404) {
            return new DeleteResponse("not found", "Already deleted?");
        }
        if (statusResponse.statusCode() > 299) {
            throw new IllegalArgumentException(statusRequest + ":" + statusResponse.statusCode() + ":" + summary(statusResponse));
        }
        try {
            return JSONREADER.forType(DeleteResponse.class).readValue(statusResponse.body());
        } catch (Exception e) {
            throw new SourcingServiceException(statusResponse.statusCode(), "Could not parse body of delete request " + summary(statusResponse));
        }
    }


    /**
     * Waits at most {@link Configuration#STATUS_MAX_WAIT} for a permit to do a status call. If it is clear that waiting
     * that long will not suffice, it gives up immediately.
     * @throws RateLimitedException if no permit could be acquired in time
     */
    protected void acquireStatusPermit(String mid, Caller caller) throws RateLimitedException, InterruptedException {
        final WindowedRateLimiter limiter = limiter(caller);
        if (!limiter.tryAcquire(Configuration.STATUS_MAX_WAIT)) {
            meterRegistry.counter("sourcing." + implName() + ".status.ratelimited", "caller", caller.name()).increment();
            throw new RateLimitedException("Status call (" + caller + ") for " + mid + " to " + name() + " was rate limited (" + limiter + ", retry after " + limiter.retryAfter() + ")");
        }
    }

    private WindowedRateLimiter limiter(Caller caller) {
        return statusRateLimiters.get(caller);
    }

    private static long allowed(long allowedPerWindow) {
        return allowedPerWindow <= 0 ? UNLIMITED : allowedPerWindow;
    }

    /**
     * @return The maximal number of status calls per {@link #getStatusWindow() window}. Zero means 'unlimited'.
     */
    @ManagedAttribute(description = "Maximal number of status calls per window. Zero or negative means unlimited")
    public long getStatusAllowedPerWindow() {
        return getAllowedPerWindow(Caller.BACKGROUND);
    }

    /**
     * Changes the maximal number of status calls per window. Calls already done in the current window remain accounted for.
     */
    @ManagedAttribute
    public void setStatusAllowedPerWindow(long allowedPerWindow) {
        limiter(Caller.BACKGROUND).setAllowedPerWindow(allowed(allowedPerWindow));
    }

    /**
     * @return The (sliding) window in which at most {@link #getStatusAllowedPerWindow()} status calls are done, as ISO-8601 duration.
     */
    @ManagedAttribute(description = "Sliding window for the maximal number of status calls (e.g. PT10S)")
    public String getStatusWindow() {
        return limiter(Caller.BACKGROUND).getWindow().toString();
    }

    @ManagedAttribute
    public void setStatusWindow(String window) {
        final Duration duration = TimeUtils.parseDurationOrThrow(window);
        statusRateLimiters.values().forEach(l -> l.setWindow(duration));
    }

    /**
     * @return The maximal number of status calls per bucket ({@link #getStatusBucketDuration()}), to avoid bursts. Zero means 'unlimited'.
     */
    @ManagedAttribute(description = "Maximal number of status calls per bucket, to avoid bursts. Zero or negative means unlimited")
    public long getStatusMaxPerBucket() {
        return limiter(Caller.BACKGROUND).getMaxPerBucket();
    }

    @ManagedAttribute
    public void setStatusMaxPerBucket(long maxPerBucket) {
        limiter(Caller.BACKGROUND).setMaxPerBucket(maxPerBucket);
    }

    /**
     * @return The duration of one bucket of the {@link #getStatusWindow() window}, as ISO-8601 duration
     */
    @ManagedAttribute(description = "Duration of one bucket of the window (the window is divided in 20 buckets)")
    public String getStatusBucketDuration() {
        return limiter(Caller.BACKGROUND).getBucketDuration().toString();
    }

    /**
     * @return The number of status calls in the current window (also counted if unlimited)
     */
    @ManagedAttribute(description = "Number of status calls in the current window")
    public long getStatusCount() {
        return limiter(Caller.BACKGROUND).getCount();
    }

    /**
     * Like {@link #getStatusAllowedPerWindow()}, but for {@link Caller#INTERACTIVE interactive} callers (e.g. the GUI), which have their own limiter, with the same window.
     * @since 8.19
     */
    @ManagedAttribute(description = "Maximal number of interactive (e.g. GUI) status calls per window. Zero or negative means unlimited")
    public long getInteractiveStatusAllowedPerWindow() {
        return getAllowedPerWindow(Caller.INTERACTIVE);
    }

    @ManagedAttribute
    public void setInteractiveStatusAllowedPerWindow(long allowedPerWindow) {
        limiter(Caller.INTERACTIVE).setAllowedPerWindow(allowed(allowedPerWindow));
    }

    @ManagedAttribute(description = "Maximal number of interactive (e.g. GUI) status calls per bucket, to avoid bursts. Zero or negative means unlimited")
    public long getInteractiveStatusMaxPerBucket() {
        return limiter(Caller.INTERACTIVE).getMaxPerBucket();
    }

    @ManagedAttribute
    public void setInteractiveStatusMaxPerBucket(long maxPerBucket) {
        limiter(Caller.INTERACTIVE).setMaxPerBucket(maxPerBucket);
    }

    @ManagedAttribute(description = "Number of interactive (e.g. GUI) status calls in the current window")
    public long getInteractiveStatusCount() {
        return limiter(Caller.INTERACTIVE).getCount();
    }

    private long getAllowedPerWindow(Caller caller) {
        final long allowed = limiter(caller).getAllowedPerWindow();
        return allowed == UNLIMITED ? 0 : allowed;
    }

    protected abstract String implName();

    protected void meter(String name, HttpResponse<?> response) {
        meterRegistry.counter("sourcing." + implName() + "." + name , "status", String.valueOf(response.statusCode())).increment();
    }

    @Nullable
    protected String getCallbackUrl(String mid) {
        return configuration.callBackUrl(mid);
    }


    protected HttpRequest statusRequest(String mid) {
        return request("ingest/" + encodePathSegment(mid) + "/status")
            .GET().build();
    }

    protected HttpRequest.Builder uploadRequestBuilder(String mid) {
        return request(getUploadPath().formatted(encodePathSegment(mid)));
    }

    @SneakyThrows
    protected HttpRequest deleteRequest(String mid, int daysBeforeHardDelete) {
            ObjectNode node = MAPPER.createObjectNode();
            node.put("days_before_hard_delete", daysBeforeHardDelete);
            return request("ingest/" + encodePathSegment(mid) + "/delete")
                .POST(HttpRequest.BodyPublishers.ofByteArray(MAPPER.writeValueAsBytes(node)))
                .header("Content-Type", "application/json")
                .build();
    }

    protected HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder()
            .header("Authorization", "Bearer " +
                Optional.ofNullable(configuration.token()).orElseThrow(() -> new IllegalStateException("No token configured")))
            .uri(URI.create(forPath(path)));
    }


    /**
     * Mids may contain characters which are not allowed in a URI path (e.g. spaces), so they must be encoded when used as a path segment.
     */
    static String encodePathSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }

    String forPath(String path) {
        return configuration.cleanBaseUrl() + "api/" + path;
    }


    @ManagedAttribute
    @Override
    public String getUploadString() {
        return forPath(getUploadPath());
    }

    public String getUploadPath() {
        return "ingest/%s/upload";
    }

    @ManagedAttribute
    public String getBaseUrl() {
        return configuration.cleanBaseUrl();
    }


    @Override
    public String toString() {
        return getUploadString();
    }

    @Override
    public String name() {
        return NAME + " (" + implName().toUpperCase() + ")";
    }




    static String waited(Instant since) {
        return Duration.between(since, Instant.now()).toSeconds() + "s";
    }

    static boolean isHtml(HttpResponse<?> response) {
        return response.headers().firstValue("content-type").orElse("text/plain").startsWith("text/html");
    }

    /**
     * A short, redacted version of the body of a response, for in messages of exceptions (see {@link ResponseBodies#summary(String)}).
     */
    static String summary(HttpResponse<String> response) {
        return ResponseBodies.summary(ResponseBodies.text(response.body(), isHtml(response)));
    }
}
