package nl.vpro.sourcingservice;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import lombok.extern.log4j.Log4j2;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;

import nl.vpro.domain.media.update.UploadResponse;
import nl.vpro.logging.log4j2.CaptureListFromLogger;
import nl.vpro.logging.log4j2.CaptureStringFromLogger;
import nl.vpro.logging.simple.Log4j2SimpleLogger;
import nl.vpro.logging.simple.SimpleLogger;
import nl.vpro.logging.simple.StringBuilderSimpleLogger;
import nl.vpro.test.jupiter.LoggingAssert;
import nl.vpro.util.FileCachingInputStream;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static nl.vpro.poms.shared.UploadUtils.loggingConsumer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log4j2
@WireMockTest
final class AudioSourcingServiceImplTest {

    AudioSourcingServiceImpl impl;
    SimpleMeterRegistry meterRegistry;

    @BeforeEach
    public void setUp(WireMockRuntimeInfo wireMock) {
        Configuration configuration = new Configuration(
            wireMock.getHttpBaseUrl(),
            null,
            null,
            "token",
            1000,
            null,
            false,
            0,
            null,
            100,
            100
        );
        meterRegistry = new SimpleMeterRegistry();
        impl = new AudioSourcingServiceImpl(configuration, meterRegistry);
    }

    @Test
    void uploadAudio() throws InterruptedException, ExecutionException {
        stubFor(post(UrlPattern.ANY).willReturn(ok()));
        final Instant start = Instant.now();

        byte[] bytes = "foobar".getBytes();

        final SimpleLogger logger = Log4j2SimpleLogger.simple(log);
        final FileCachingInputStream cachingInputStream = FileCachingInputStream.builder()
            .input(new ByteArrayInputStream(bytes))
            .noProgressLogging()
            .batchSize(1024 * 1024)
            .startImmediately(false)
            .batchConsumer(loggingConsumer(logger, "audio"))
            .build();
        final UploadResponse upload = impl.upload(logger, "mid",
            bytes.length,
            "audio/mpeg",
            cachingInputStream,
            null,
            "m.meeuwissen.vpro@gmail.com"
        ).get();
        log.info("Took {} {}", Duration.between(start, Instant.now()), upload);

        List<ServeEvent> allServeEvents = getAllServeEvents();
        ServeEvent serveEvent = allServeEvents.getLast();
        assertThat(serveEvent.getRequest().isMultipart()).isTrue();
        log.info(serveEvent.getRequest().getHeaders());
        String boundary = serveEvent.getRequest().getHeader("Content-Type").split("boundary=")[1];
        assertThat(serveEvent.getRequest().getBodyAsString()).isEqualToNormalizingNewlines(
            """
                --%s
                Content-Disposition: form-data; name="file"; filename="mid.mp3"
                Content-Type: audio/mpeg

                foobar
                --%s--
                """.formatted(boundary, boundary)

        );
        log.info(serveEvent.toString());
        assertThat(meterRegistry.get("sourcing.audio.upload").tag("status", "200").counter().count()).isEqualTo(1);
    }

    @Test
    void reportsWaitingForSlowResponse() throws InterruptedException, ExecutionException {
        stubFor(post(UrlPattern.ANY).willReturn(ok().withFixedDelay(6_000)));
        final byte[] bytes = "foobar".getBytes();
        final StringBuilder messages = new StringBuilder();
        final SimpleLogger logger = StringBuilderSimpleLogger.builder().stringBuilder(messages).build().chain(Log4j2SimpleLogger.simple(log));

        final UploadResponse upload = impl.upload(logger, "mid",
            bytes.length,
            "audio/mpeg",
            new ByteArrayInputStream(bytes),
            null,
            null
        ).get();

        assertThat(upload.getStatusCode()).isEqualTo(200);
        assertThat(messages.toString())
            .containsPattern("(Waiting for response|Wacht op antwoord) \\(5s\\)")
            .containsPattern("(Response after waiting|Antwoord na) 6s");
    }

    @Test
    void uploadDebugPageErrorResponse() throws Exception {
        stubFor(post(UrlPattern.ANY).willReturn(aResponse()
            .withStatus(500)
            .withHeader("Content-Type", "text/html; charset=UTF-8")
            .withBody(ResponseBodiesTest.debugPage())));
        final StringBuilder messages = new StringBuilder();
        final SimpleLogger logger = StringBuilderSimpleLogger.builder().stringBuilder(messages).build();

        final UploadResponse response = impl.upload(logger, "mid", 6, "audio/mpeg", new ByteArrayInputStream("foobar".getBytes()), null, null).get();

        assertThat(response.getStatusCode()).isEqualTo(500);
        assertThat(response.getResponse())
            .startsWith("HTML:Sourcing Service Acc Internal Server Error")
            .doesNotContain("Bearer", "FAKE", "select", "callback_url");
        // what goes to the GUI: only the summary, once
        assertThat(messages.toString())
            .doesNotContain("Bearer", "FAKE", "select", "callback_url", "Exception trace");
        assertThat(messages.toString().split("cURL error 28", -1)).hasSize(2);
    }

    /**
     * The page of an error is logged to the server log, but a 404 is clear enough without it.
     */
    @ParameterizedTest
    @CsvSource({"404, false", "500, true"})
    @LoggingAssert(warnings = LoggingAssert.ANY, errors = LoggingAssert.ANY, currentThreadOnly = false) // the response is handled in a thread of the http client
    void uploadErrorPageInServerLog(int status, boolean pageLogged, CaptureListFromLogger serverLog) throws ExecutionException, InterruptedException {
        stubFor(post(UrlPattern.ANY).willReturn(aResponse()
            .withStatus(status)
            .withHeader("Content-Type", "text/html; charset=UTF-8")
            .withBody("<!DOCTYPE html><html><head><style>body{margin:0}</style></head><body><h1>Oops</h1></body></html>")));
        final StringBuilder messages = new StringBuilder();

        final UploadResponse response = impl.upload(StringBuilderSimpleLogger.builder().stringBuilder(messages).build(),
            "mid", 6, "audio/mpeg", new ByteArrayInputStream("foobar".getBytes()), null, null).get();

        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(serverLog.getEvents().stream().anyMatch(e -> e.getMessage().getFormattedMessage().contains("<style>"))).isEqualTo(pageLogged);
        // the summary is always logged
        assertThat(messages.toString()).contains("(" + status + ")").contains("Oops").doesNotContain("<style>");
    }

    @Test
    void uploadMalformedHtmlErrorResponse() throws ExecutionException, InterruptedException {
        stubFor(post(UrlPattern.ANY).willReturn(aResponse()
            .withStatus(500)
            .withHeader("Content-Type", "Text/HTML; charset=UTF-8")
            .withBody("<h1>Upload failed</h1>")));

        try (CaptureStringFromLogger capture = CaptureStringFromLogger.info()) {
            var response = impl.upload(
                Log4j2SimpleLogger.simple(log),
                "mid",
                6,
                "audio/mpeg",
                new ByteArrayInputStream("foobar".getBytes()),
                null,
                null
            );
            assertThat(response.get().getStatusCode()).isEqualTo(500);
            assertThat(response.get().getResponse()).isEqualTo("<h1>Upload failed</h1>");
            assertThat(capture.get().contains("ERROR"));
        }

    }

    @Test
    void statusOfMidWithSpace() throws IOException, InterruptedException {
        stubFor(get(urlEqualTo("/api/ingest/1P0000DD%20BEGINVRAGEN/status")).willReturn(notFound()));
        assertThat(impl.status("1P0000DD BEGINVRAGEN")).isEmpty();
        verify(getRequestedFor(urlEqualTo("/api/ingest/1P0000DD%20BEGINVRAGEN/status")));
    }

    @Test
    void encodePathSegment() {
        assertThat(AbstractSourcingServiceImpl.encodePathSegment("WO_VPRO_123")).isEqualTo("WO_VPRO_123");
        assertThat(AbstractSourcingServiceImpl.encodePathSegment("1P0000DD BEGINVRAGEN")).isEqualTo("1P0000DD%20BEGINVRAGEN");
        assertThat(AbstractSourcingServiceImpl.encodePathSegment("a+b/c")).isEqualTo("a%2Bb%2Fc");
    }

    @Test
    void statusIsRateLimited() throws IOException, InterruptedException {
        stubFor(get(UrlPattern.ANY).willReturn(notFound()));
        assertThat(impl.getStatusAllowedPerWindow()).isEqualTo(0);
        assertThat(impl.getStatusWindow()).isEqualTo("PT10S");

        // one call per minute: the second one would need to wait much longer than the max wait, so fails immediately
        impl.setStatusWindow("1m");
        impl.setStatusAllowedPerWindow(1);
        assertThat(impl.status("WO_VPRO_123")).isEmpty();
        final Instant start = Instant.now();
        assertThatThrownBy(() -> impl.status("WO_VPRO_123"))
            .isInstanceOf(RateLimitedException.class)
            .hasMessageContaining("1/1 per PT1M");
        assertThat(Duration.between(start, Instant.now())).isLessThan(Configuration.STATUS_MAX_WAIT);
        assertThat(impl.getStatusCount()).isEqualTo(1);
        assertThat(meterRegistry.get("sourcing.audio.status.ratelimited").counter().count()).isEqualTo(1);
        assertThat(meterRegistry.get("sourcing.audio.status").tag("status", "404").counter().count()).isEqualTo(1);

        // raising the limit keeps the count, but allows one more
        impl.setStatusAllowedPerWindow(2);
        assertThat(impl.status("WO_VPRO_123")).isEmpty();
        assertThat(impl.getStatusCount()).isEqualTo(2);

        // a burst is avoided by the maximum per bucket, even if the window would allow it
        // (a long window, so buckets of 3 minutes, so the test doesn't depend on timing. The 2 calls until now are moved to the current bucket)
        impl.setStatusWindow("1h");
        impl.setStatusAllowedPerWindow(10);
        impl.setStatusMaxPerBucket(3);
        assertThat(impl.status("WO_VPRO_123")).isEmpty();
        assertThatThrownBy(() -> impl.status("WO_VPRO_123"))
            .isInstanceOf(RateLimitedException.class)
            .hasMessageContaining("3/10 per PT1H");
        impl.setStatusMaxPerBucket(0);

        impl.setStatusAllowedPerWindow(0);
        assertThat(impl.getStatusAllowedPerWindow()).isEqualTo(0);
        assertThat(impl.status("WO_VPRO_123")).isEmpty();
        assertThat(impl.status("WO_VPRO_123")).isEmpty();
    }

    /**
     * Background and interactive callers have their own limiter, so the background can't use up the calls of the interactive ones (and vice versa)
     */
    @Test
    void statusRateLimitedPerCaller() throws IOException, InterruptedException {
        stubFor(get(UrlPattern.ANY).willReturn(notFound()));
        impl.setStatusWindow("1m");
        impl.setStatusAllowedPerWindow(1);
        impl.setInteractiveStatusAllowedPerWindow(2);
        assertThat(impl.getStatusWindow()).isEqualTo("PT1M");

        assertThat(impl.status("WO_VPRO_123")).isEmpty(); // background
        assertThatThrownBy(() -> impl.status("WO_VPRO_123", SourcingService.Caller.BACKGROUND))
            .isInstanceOf(RateLimitedException.class)
            .hasMessageContaining("BACKGROUND");

        // the interactive limiter is not affected
        assertThat(impl.status("WO_VPRO_123", SourcingService.Caller.INTERACTIVE)).isEmpty();
        assertThat(impl.status("WO_VPRO_123", SourcingService.Caller.INTERACTIVE)).isEmpty();
        assertThatThrownBy(() -> impl.status("WO_VPRO_123", SourcingService.Caller.INTERACTIVE))
            .isInstanceOf(RateLimitedException.class)
            .hasMessageContaining("INTERACTIVE");

        assertThat(impl.getStatusCount()).isEqualTo(1);
        assertThat(impl.getInteractiveStatusCount()).isEqualTo(2);
        assertThat(meterRegistry.get("sourcing.audio.status.ratelimited").tag("caller", "BACKGROUND").counter().count()).isEqualTo(1);
        assertThat(meterRegistry.get("sourcing.audio.status.ratelimited").tag("caller", "INTERACTIVE").counter().count()).isEqualTo(1);

        impl.setInteractiveStatusAllowedPerWindow(0);
        assertThat(impl.getInteractiveStatusAllowedPerWindow()).isEqualTo(0);
        assertThat(impl.status("WO_VPRO_123", SourcingService.Caller.INTERACTIVE)).isEmpty();
    }

    @Test
    void rejectsNonPositiveChunkSize() {
        assertThatThrownBy(() -> new Configuration(
            "http://localhost/",
            null,
            null,
            "token",
            0,
            null,
            false,
            0,
            null,
            0,
            0
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void delete() throws IOException, InterruptedException {
        stubFor(post(UrlPattern.ANY).willReturn(ok()));
        final Instant start = Instant.now();

        try {
            final DeleteResponse deleteResponse = impl.delete("my_mid", 1);

            log.info("Took {}", Duration.between(start, Instant.now()));
        } catch (SourcingServiceException se) {
            log.info("Took {}", Duration.between(start, Instant.now()), se);
        }

        List<ServeEvent> allServeEvents = getAllServeEvents();
        ServeEvent serveEvent = allServeEvents.getLast();
        assertThat(serveEvent.getRequest().getBodyAsString()).isEqualTo(
            """
                {"days_before_hard_delete":1}""");
    }

    @Test
    void delete404() throws IOException, InterruptedException {
        stubFor(post(UrlPattern.ANY).willReturn(notFound()));
        final Instant start = Instant.now();

        final DeleteResponse deleteResponse = impl.delete("my_mid", 1);

        assertThat(deleteResponse.getResponse()).isEqualTo("Already deleted?");
    }

}
