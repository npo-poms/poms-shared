package nl.vpro.domain.api.jackson;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.api.StandardMatchType;
import nl.vpro.domain.api.TextMatcher;
import nl.vpro.domain.api.TextMatcherList;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
public class TextMatcherListJson extends AbstractTextMatcherListJson<TextMatcherList, TextMatcher, StandardMatchType> {
    private static final TextMatcherJson SERIALIZER = new TextMatcherJson();
    private static final TextMatcherListJson LIST_SERIALIZER = new TextMatcherListJson();

    public TextMatcherListJson() {
        super(TextMatcherList::new, TextMatcher.class, SERIALIZER);
    }


    public static class Serializer extends ValueSerializer<TextMatcherList> {
        @Override
        public void serialize(TextMatcherList value, JsonGenerator gen, SerializationContext serializers) {
            LIST_SERIALIZER.serialize(value, gen);
        }
    }
    public static class Deserializer extends ValueDeserializer<TextMatcherList> {
        @Override
        public TextMatcherList deserialize(JsonParser p, DeserializationContext ctxt) {
            return LIST_SERIALIZER.deserialize(p);
        }
    }

}
