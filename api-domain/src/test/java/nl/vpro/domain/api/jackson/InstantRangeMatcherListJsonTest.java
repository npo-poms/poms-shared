package nl.vpro.domain.api.jackson;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import lombok.extern.log4j.Log4j2;
import nl.vpro.domain.api.*;
import nl.vpro.jackson3.Jackson3Mapper;
import nl.vpro.test.util.jackson3.Jackson3TestUtil;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ValueDeserializer;

/**
 * @author Michiel Meeuwissen
 * @since 3.3
 */
@Log4j2
final class InstantRangeMatcherListJsonTest {

    @Test
    void getValueJson() throws Exception {
        DateRangeMatcher in = new DateRangeMatcher(Instant.EPOCH, Instant.ofEpochMilli(3600000), false,  Match.NOT);
        DateRangeMatcherList list = new DateRangeMatcherList(in);

        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, list);

        assertThat(writer.toString()).isEqualTo("[{\"begin\":0,\"end\":3600000,\"inclusiveEnd\":false,\"match\":\"NOT\"}]");

        DateRangeMatcherList out = Jackson3Mapper.getInstance().mapper().readValue(new StringReader(writer.toString()), DateRangeMatcherList.class);
        assertThat(out.asList()).containsExactly(new DateRangeMatcher(Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT));
        assertThat(out.getMatch()).isEqualTo(Match.MUST);
    }

    @Test
    void getValueFromJson() throws Exception {
        DateRangeMatcherList matcher = Jackson3Mapper.getInstance().mapper().readValue("[{\"begin\":0,\"end\":3600000,\"match\":\"NOT\",\"inclusiveEnd\":false}]", DateRangeMatcherList.class);

        assertThat(matcher.size()).isEqualTo(1);
        assertThat(matcher.iterator().next()).isEqualTo(new DateRangeMatcher(
            Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT));
    }


    @Test
    void getValueFromJsonNatty() throws Exception {
        DateRangeMatcherList matcher = Jackson3Mapper.getInstance().mapper().readValue("[{\"begin\":0,\"end\":\"now\",\"match\":\"NOT\",\"inclusiveEnd\":false}]", DateRangeMatcherList.class);

        assertThat(matcher.size()).isEqualTo(1);

        assertThat(matcher.iterator().next().getEnd()).isCloseTo(Instant.now(), within(10, ChronoUnit.SECONDS));
    }


    @Test
    void getValueFromJsonSingular() throws Exception {
        DateRangeMatcherList matcher = Jackson3Mapper.getInstance().mapper().readValue("{\"begin\":0,\"end\":3600000,\"match\":\"NOT\",\"inclusiveEnd\":false}", DateRangeMatcherList.class);

        assertThat(matcher.size()).isEqualTo(1);
        assertThat(matcher.iterator().next()).isEqualTo(new DateRangeMatcher(
            Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT));
    }

    @Test
    void getValueJsonInverse() throws Exception {
        DateRangeMatcher in = new DateRangeMatcher(Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT);
        DateRangeMatcherList list = new DateRangeMatcherList(Collections.singletonList(in), Match.NOT);

        StringWriter writer = new StringWriter();
        Jackson3Mapper.getInstance().mapper().writeValue(writer, list);

        assertThat(writer.toString()).isEqualTo("{\"value\":[{\"begin\":0,\"end\":3600000,\"inclusiveEnd\":false,\"match\":\"NOT\"}],\"match\":\"NOT\"}");

        DateRangeMatcherList out = Jackson3Mapper.getInstance().mapper().readValue(new StringReader(writer.toString()), DateRangeMatcherList.class);
        assertThat(out.asList()).containsExactly(new DateRangeMatcher(Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT));
        assertThat(out.getMatch()).isEqualTo(Match.NOT);
    }

    @Test
    void getValueFromJsonInverse() throws Exception {
        DateRangeMatcherList matcher = Jackson3Mapper.getInstance().mapper().readValue("{\"value\":[{\"begin\":0,\"end\":3600000,\"match\":\"NOT\",\"inclusiveEnd\":false}],\"match\":\"not\"}", DateRangeMatcherList.class);

        assertThat(matcher.size()).isEqualTo(1);
        assertThat(matcher.iterator().next()).isEqualTo(new DateRangeMatcher(Instant.EPOCH, Instant.ofEpochMilli(3600000), false, Match.NOT));
    }
    
    public record B(String b) {
        
    }
    public static class BDerializer extends ValueDeserializer<B> {
        @Override
        public B deserialize(JsonParser jp, DeserializationContext ctxt) {
            JsonNode jsonNode = jp.readValueAsTree();
            return new B(jsonNode.get("b").asString());
        }
    }
    public record A(String a,
                    @JsonDeserialize(using = BDerializer.class)
                    B b
    ) {
        
    }
    
    @Test
    void test() {
        String example = """
               {
                   "a" : "a",
                   "b" : {
                     "b" : "b"
                   }
                 }
            """;
        Jackson3TestUtil.roundTripAndSimilar(new A("a", new B("b")), example);
        
        A a = Jackson3Mapper.getInstance().mapper().readValue(example, A.class);
        log.info("{}", a);
        
    }
}
