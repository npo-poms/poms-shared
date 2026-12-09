/*
 * Copyright (C) 2016 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api.jackson;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.api.SimpleMatchType;
import nl.vpro.domain.api.SimpleTextMatcher;

/**
 * @author Michiel Meeuwissen
 * @since 4.6
 */
public class SimpleTextMatcherJson extends AbstractTextMatcherJson<SimpleTextMatcher, SimpleMatchType> {
    private static final SimpleTextMatcherJson SERIALIZER = new SimpleTextMatcherJson();

    public SimpleTextMatcherJson() {
        super(SimpleTextMatcher::new, SimpleMatchType::valueOf);
    }

    public static class Serializer extends ValueSerializer<SimpleTextMatcher> {
        @Override
        public void serialize(SimpleTextMatcher value, JsonGenerator jgen, SerializationContext provider) {
            SERIALIZER.serialize(value, jgen, provider);
        }
    }

    public static class Deserializer extends ValueDeserializer<SimpleTextMatcher> {
        @Override
        public SimpleTextMatcher deserialize(JsonParser p, DeserializationContext ctxt) {
            return SERIALIZER.deserialize(p, ctxt);
        }
    }
}
