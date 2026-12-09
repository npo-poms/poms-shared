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

import nl.vpro.domain.api.ExtendedTextMatcher;
import nl.vpro.domain.api.StandardMatchType;

/**
 * @author rico
 * @since 4.6
 */
public class ExtendedTextMatcherJson extends AbstractTextMatcherJson<ExtendedTextMatcher, StandardMatchType> {
    private static final ExtendedTextMatcherJson SERIALIZER = new ExtendedTextMatcherJson();

    public ExtendedTextMatcherJson() {
        super(ExtendedTextMatcher::new, StandardMatchType::valueOf);
    }

    public static class Serializer extends ValueSerializer<ExtendedTextMatcher> {
        @Override
        public void serialize(ExtendedTextMatcher value, JsonGenerator jgen, SerializationContext provider) {
            SERIALIZER.serialize(value, jgen, provider);
        }
    }

    public static class Deserializer extends ValueDeserializer<ExtendedTextMatcher> {
        @Override
        public ExtendedTextMatcher deserialize(JsonParser p, DeserializationContext ctxt) {
            return SERIALIZER.deserialize(p, ctxt);
        }
    }

}
