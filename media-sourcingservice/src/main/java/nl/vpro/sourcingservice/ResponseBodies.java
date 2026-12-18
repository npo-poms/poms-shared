package nl.vpro.sourcingservice;

import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;

/**
 * Makes bodies of responses of the sourcing service fit for logging and for showing in the GUI. On errors it may answer with a
 * (Laravel) debug page, which contains everything about the request, including its {@code Authorization} header and the database
 * queries it did.
 *
 * @since 8.18.5
 */
public final class ResponseBodies {

    /**
     * The length of a {@link #summary(String) summary}.
     */
    static final int SUMMARY_LENGTH = 300;

    /**
     * Sections of a Laravel debug page after the error message itself. A summary ends where the first of these starts.
     */
    private static final List<String> SECTIONS = List.of("Exception trace", "Queries", "Headers", "Body", "Routing");

    private static final String REDACTED = "***";

    private static final List<Pattern> SECRETS = List.of(
        // Authorization headers
        Pattern.compile("(?i)(\\b(?:Bearer|Basic)\\s+)[A-Za-z0-9._~+/=|-]+"),
        // e.g. the authentication query parameter of the callback url
        Pattern.compile("(?i)((?:authentication|token|password|secret|api_key|apikey)\"?\\s*[=:]\\s*\"?)[^&\\s\"',}]+"),
        // user info in urls
        Pattern.compile("(?i)(\\b[a-z][a-z0-9+.-]*://)[^/\\s:@]+:[^/\\s@]+(?=@)"),
        // hashes of tokens, as in the queries of a debug page
        Pattern.compile("\\b()[a-fA-F0-9]{40,}\\b")
    );

    private ResponseBodies() {
    }

    /**
     * The text of a response body: of html only its text, without markup.
     */
    public static String text(String body, boolean html) {
        if (body == null) {
            return null;
        }
        return html ? Jsoup.parse(body).text() : body;
    }

    /**
     * Replaces everything that looks like a credential (bearer tokens, the callback authentication, user info in urls, token hashes)
     * by {@code ***}.
     */
    public static String redact(String text) {
        if (text == null) {
            return null;
        }
        String result = text;
        for (Pattern secret : SECRETS) {
            result = secret.matcher(result).replaceAll("$1" + REDACTED);
        }
        return result;
    }

    /**
     * A short and {@link #redact(String) redacted} version of a response body's text, to show in the GUI: of a debug page only the
     * error message, without the trace, the queries, the headers and the body of the request.
     */
    public static String summary(String text) {
        if (text == null) {
            return null;
        }
        String result = text;
        for (String section : SECTIONS) {
            final int i = result.indexOf(section);
            if (i > 0) {
                result = result.substring(0, i);
            }
        }
        result = redact(result.replaceAll("\\s+", " ").strip());
        if (result.length() > SUMMARY_LENGTH) {
            result = result.substring(0, SUMMARY_LENGTH - 1) + "…";
        }
        return result;
    }
}
