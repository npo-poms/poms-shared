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
import nl.vpro.domain.api.media.DurationRangeMatcher;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
public class DurationRangeMatcherListJson {

    private DurationRangeMatcherListJson() {}

    public static class Serializer extends ValueSerializer<DurationRangeMatcherList> {
        @Override
        public void serialize(DurationRangeMatcherList value, JsonGenerator jgen, SerializationContext provider) {
            if (value.getMatch() != MatcherList.DEFAULT_MATCH) {
                jgen.writeStartObject();
                jgen.writeArrayPropertyStart("value");
                for (DurationRangeMatcher matcher : value.asList()) {
                    jgen.writePOJO(matcher);
                }
                jgen.writeEndArray();
                jgen.writeStringProperty("match", value.getMatch().name());
                jgen.writeEndObject();
            } else {
                jgen.writeStartArray();
                for (DurationRangeMatcher matcher : value.asList()) {
                    jgen.writePOJO(matcher);
                }
                jgen.writeEndArray();

            }
        }
    }

    public static class Deserializer extends ValueDeserializer<DurationRangeMatcherList> {

        @Override
        public DurationRangeMatcherList deserialize(JsonParser jp, DeserializationContext ctxt) {
            if (jp.streamReadContext().inObject()) {
                JsonNode jsonNode = jp.readValueAsTree();
                JsonNode m = jsonNode.get("match");
                Match match = m == null ? Match.MUST : Match.valueOf(m.asString().toUpperCase());

                List<DurationRangeMatcher> list = new ArrayList<>();
                if (jsonNode.has("value")) {
                    for (JsonNode child : jsonNode.get("value")) {
                        DurationRangeMatcher dm = ParserUtil.treeToValue(jp, child, DurationRangeMatcher.class);
                        list.add(dm);
                    }
                } else {
                    list.add(ParserUtil.treeToValue(jp, jsonNode, DurationRangeMatcher.class));
                }
                return new DurationRangeMatcherList(list, match);
            } else if (jp.streamReadContext().inArray()) {
                List<DurationRangeMatcher> list = new ArrayList<>();
                Iterator<DurationRangeMatcher> i = ParserUtil.readArrayValues(jp, DurationRangeMatcher.class);
                while (i.hasNext()) {
                    list.add(i.next());
                }
                return new DurationRangeMatcherList(list.toArray(new DurationRangeMatcher[0]));
            } else {
                throw new IllegalStateException();
            }
        }
    }
}
