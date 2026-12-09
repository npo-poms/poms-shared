package nl.vpro.domain.api.jackson;

import java.util.*;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.api.*;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
public class DateRangeMatcherListJson {

    private static final String VALUE = "value";
    private static final String MATCH = "match";

    private DateRangeMatcherListJson() {}

    public static class Serializer extends ValueSerializer<DateRangeMatcherList> {
        @Override
        public void serialize(DateRangeMatcherList value, JsonGenerator jgen, SerializationContext provider) {
            if (value.getMatch() != MatcherList.DEFAULT_MATCH) {
                jgen.writeStartObject();
                jgen.writeArrayPropertyStart(VALUE);
                for (DateRangeMatcher matcher : value.asList()) {
                    jgen.writePOJO(matcher);
                }
                jgen.writeEndArray();
                if (value.getMatch() != null) {
                    jgen.writeStringProperty(MATCH, value.getMatch().name());
                }
                jgen.writeEndObject();
            } else {
                jgen.writeStartArray();
                for (DateRangeMatcher matcher : value.asList()) {
                    jgen.writePOJO(matcher);
                }
                jgen.writeEndArray();

            }
        }
    }

    public static class Deserializer extends ValueDeserializer<DateRangeMatcherList> {

        @Override
        public DateRangeMatcherList deserialize(JsonParser jp, DeserializationContext ctxt) {
            if (jp.streamReadContext().inObject()) {
                JsonNode jsonNode = jp.readValueAsTree();
                JsonNode m = jsonNode.get(MATCH);
                Match match = m == null ? Match.MUST : Match.valueOf(m.asString().toUpperCase());

                List<DateRangeMatcher> list = new ArrayList<>();
                if (jsonNode.has(VALUE)) {
                    for (JsonNode child : jsonNode.get(VALUE)) {
                        DateRangeMatcher dm = ParserUtil.treeToValue(jp, child, DateRangeMatcher.class);
                        list.add(dm);
                    }
                } else {
                    list.add(ParserUtil.treeToValue(jp, jsonNode, DateRangeMatcher.class));
                }
                return new DateRangeMatcherList(list, match);
            } else if (jp.streamReadContext().inArray()) {
                List<DateRangeMatcher> list = new ArrayList<>();
                Iterator<DateRangeMatcher> i = ParserUtil.readArrayValues(jp, DateRangeMatcher.class);
                while (i.hasNext()) {
                    list.add(i.next());
                }
                return new DateRangeMatcherList(list.toArray(new DateRangeMatcher[0]));
            } else {
                throw new IllegalStateException();
            }
        }
    }
}
