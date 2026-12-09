package nl.vpro.domain.api.jackson;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.api.StandardMatchType;
import nl.vpro.domain.api.TextMatcher;

/**
 * @author Michiel Meeuwissen
 * @since 2.3
 */
public class TextMatcherJson extends AbstractTextMatcherJson<TextMatcher, StandardMatchType> {
    private static final TextMatcherJson SERIALIZER = new TextMatcherJson();

    public TextMatcherJson() {
        super(TextMatcher::new, StandardMatchType::valueOf);
    }

    public static class Serializer extends ValueSerializer<TextMatcher> {
        @Override
        public void serialize(TextMatcher value, JsonGenerator jgen, SerializationContext provider) {
            SERIALIZER.serialize(value, jgen, provider);
        }
    }

    public static class Deserializer extends ValueDeserializer<TextMatcher> {
        @Override
        public TextMatcher deserialize(JsonParser p, DeserializationContext ctxt) {
            return SERIALIZER.deserialize(p, ctxt);
        }
    }



}
