package nl.vpro.sourcingservice;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseBodiesTest {

    static String debugPage() throws IOException {
        try (InputStream in = ResponseBodiesTest.class.getResourceAsStream("laravel-debug-page.html")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void summaryOfDebugPage() throws IOException {
        final String summary = ResponseBodies.summary(ResponseBodies.text(debugPage(), true));
        assertThat(summary)
            .startsWith("Sourcing Service Acc Internal Server Error")
            .contains("cURL error 28: Operation timed out after 30001 milliseconds")
            .doesNotContain("Exception trace", "select", "personal_access_tokens", "Bearer", "FAKE", "callback_url");
        assertThat(summary.length()).isLessThanOrEqualTo(ResponseBodies.SUMMARY_LENGTH);
    }

    @Test
    void redactDebugPage() throws IOException {
        final String redacted = ResponseBodies.redact(ResponseBodies.text(debugPage(), true));
        assertThat(redacted)
            .contains("Bearer ***", "authentication=***", "`token` = '***'", "Exception trace")
            .doesNotContain("FAKEtoken", "FAKEsecret", "a5062e28477622179ea360c11df1c8427b9b48798193e3e9ddc6392ce3ca5abc");
    }

    @Test
    void redactUserInfo() {
        assertThat(ResponseBodies.redact("https://user:secret@example.org/path"))
            .isEqualTo("https://***@example.org/path");
    }

    @Test
    void shortTextUnchanged() {
        assertThat(ResponseBodies.summary("<h1>Upload failed</h1>")).isEqualTo("<h1>Upload failed</h1>");
        assertThat(ResponseBodies.summary(null)).isNull();
    }

    @Test
    void longTextTruncated() {
        assertThat(ResponseBodies.summary("x".repeat(1000))).hasSize(ResponseBodies.SUMMARY_LENGTH).endsWith("…");
    }
}
