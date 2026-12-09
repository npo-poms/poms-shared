/*
 * Copyright (C) 2014 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.page.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.page.PageType;

/**
 * @author Roelof Jan Koekoek
 * @since 3.0
 */
public class PageTypeToDisplay {

    private PageTypeToDisplay() {
    }

    public static class Serializer extends ValueSerializer<PageType> {

        @Override
        public void serialize(PageType pageType, JsonGenerator jgen, SerializationContext provider) {
            jgen.writeString(pageType.getDisplayName());
        }
    }

    public static class Deserializer extends ValueDeserializer<PageType> {

        @Override
        public PageType deserialize(JsonParser jp, DeserializationContext ctxt) {
            return PageType.valueOfDisplayName(jp.getValueAsString());
        }
    }
}
