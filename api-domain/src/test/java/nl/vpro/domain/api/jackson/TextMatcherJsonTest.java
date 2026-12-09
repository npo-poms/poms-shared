package nl.vpro.domain.api.jackson;

import java.io.StringReader;
import java.io.StringWriter;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.api.Match;
import nl.vpro.domain.api.TextMatcher;
import nl.vpro.jackson3.Jackson3Mapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
class TextMatcherJsonTest {

    @Test
    void getValueJson() throws Exception {
        TextMatcher in = new TextMatcher("title");
        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, in);

        assertThat(writer.toString()).isEqualTo("\"title\"");
        TextMatcher out = Jackson3Mapper.getInstance().mapper().readValue(new StringReader(writer.toString()), TextMatcher.class);
        assertThat(out.getValue()).isEqualTo("title");
    }

    @Test
    void getValueFromJson() throws Exception {
        TextMatcher matcher = Jackson3Mapper.getInstance().mapper().readValue("\"title\"", TextMatcher.class);

        assertThat(matcher).isEqualTo(new TextMatcher("title"));
    }

    @Test
    void getValueJsonInverse() throws Exception {
        TextMatcher in = new TextMatcher("title", Match.NOT);
        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, in);

        assertThat(writer.toString()).isEqualTo("{\"value\":\"title\",\"match\":\"NOT\"}");
        TextMatcher out = Jackson3Mapper.getInstance().mapper().readValue(new StringReader(writer.toString()), TextMatcher.class);
        assertThat(out.getValue()).isEqualTo("title");
        assertThat(out.getMatch()).isEqualTo(Match.NOT);
    }

    @Test
    void getValueFromJsonInverse() throws Exception {
        TextMatcher matcher = Jackson3Mapper.getInstance().mapper().readValue("{\"value\":\"title\",\"match\":\"not\"}", TextMatcher.class); // lowercase 'not' is working too!

        assertThat(matcher).isEqualTo(new TextMatcher("title", Match.NOT));
    }
}
