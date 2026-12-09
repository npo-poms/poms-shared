package nl.vpro.domain.api.jackson;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import nl.vpro.domain.api.*;
import nl.vpro.jackson3.Jackson3Mapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
class TextMatcherListJsonTest {

    Jackson3Mapper INSTANCE = Jackson3Mapper.getInstance();
    @Test
    void getValueJson() throws Exception {
        TextMatcher in = new TextMatcher("title", Match.NOT);
        TextMatcherList list = new TextMatcherList(in);

        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, list);

        assertThat(writer.toString()).isEqualTo("{\"value\":\"title\",\"match\":\"NOT\"}");

        TextMatcherList out = INSTANCE.mapper().readValue(new StringReader(writer.toString()), TextMatcherList.class);
        assertThat(out.asList()).containsExactly(new TextMatcher("title", Match.NOT));
        assertThat(out.getMatch()).isEqualTo(Match.MUST);
    }

    @Test
    void getValueFromJson() throws Exception {
        TextMatcherList matcher = INSTANCE.mapper().readValue("[{\"value\":\"title\",\"match\":\"not\"}]", TextMatcherList.class);

        assertThat(matcher.size()).isEqualTo(1);
        assertThat(matcher.iterator().next()).isEqualTo(new TextMatcher("title", Match.NOT));
    }

    @Test
    void getValueJsonInverse() throws Exception {
        TextMatcher in = new TextMatcher("title", Match.NOT);
        TextMatcherList list = new TextMatcherList(Collections.singletonList(in), Match.NOT);

        StringWriter writer = new StringWriter();
        INSTANCE.mapper().writeValue(writer, list);

        assertThat(writer.toString()).isEqualTo("{\"value\":[{\"value\":\"title\",\"match\":\"NOT\"}],\"match\":\"NOT\"}");

        TextMatcherList out = INSTANCE.mapper().readValue(new StringReader(writer.toString()), TextMatcherList.class);
        assertThat(out.asList()).containsExactly(new TextMatcher("title", Match.NOT));
        assertThat(out.getMatch()).isEqualTo(Match.NOT);
    }

    @Test
    void getValueFromJsonInverse() throws Exception {
        TextMatcherList matcher = INSTANCE.mapper().readValue("{\"value\":[{\"value\":\"title\",\"match\":\"not\"}],\"match\":\"not\"}", TextMatcherList.class);

        assertThat(matcher.iterator()).toIterable().hasSize(1);
        assertThat(matcher.iterator().next()).isEqualTo(new TextMatcher("title", Match.NOT));
    }
}
