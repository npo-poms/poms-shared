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
import nl.vpro.domain.api.ExtendedTextMatcherList;
import nl.vpro.domain.api.StandardMatchType;

/**
 * @author rico
 * @since 4.6
 */
public class ExtendedTextMatcherListJson extends AbstractTextMatcherListJson<ExtendedTextMatcherList, ExtendedTextMatcher, StandardMatchType> {
    private static final ExtendedTextMatcherJson SERIALIZER = new ExtendedTextMatcherJson();
    private static final ExtendedTextMatcherListJson LIST_SERIALIZER = new ExtendedTextMatcherListJson();

    public ExtendedTextMatcherListJson() {
        super(ExtendedTextMatcherList::new, ExtendedTextMatcher.class, SERIALIZER);
    }


    public static class Serializer extends ValueSerializer<ExtendedTextMatcherList> {
        @Override
        public void serialize(ExtendedTextMatcherList value, JsonGenerator gen, SerializationContext serializers) {
            LIST_SERIALIZER.serialize(value, gen);
        }
    }
    public static class Deserializer extends ValueDeserializer<ExtendedTextMatcherList> {
        @Override
        public ExtendedTextMatcherList deserialize(JsonParser p, DeserializationContext ctxt) {
            return LIST_SERIALIZER.deserialize(p);
        }
    }


}



