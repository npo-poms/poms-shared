/*
 * Copyright (C) 2014 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api.jackson;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import java.io.IOException;
import java.time.Instant;
import nl.vpro.domain.api.*;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

/**
 * @author Roelof Jan Koekoek
 * @since 3.0
 */
public class DateRangeFacetsToJson {


    private DateRangeFacetsToJson() {}

    public static class Serializer extends ValueSerializer<DateRangeFacets<?>> {

        @Override
        public void serialize(DateRangeFacets<?> value, JsonGenerator jgen, SerializationContext provider) {
            jgen.writeStartArray();
            for(RangeFacet<Instant> item : value.getRanges()) {
                jgen.writePOJO(item);
            }
            jgen.writeEndArray();
        }
    }

    public static class Deserializer extends ValueDeserializer<DateRangeFacets<?>> {

        @Override
        public DateRangeFacets<?> deserialize(JsonParser jp, DeserializationContext ctxt) {
            
            DateRangeFacets<?> result = new DateRangeFacets<>();

            JsonNode treeNode = jp.readValueAsTree();
            if(treeNode instanceof ArrayNode arrayNode) {
                for(JsonNode jsonNode : arrayNode) {
                    result.addRanges(parse(ctxt, jsonNode));
                }
            } else {
                result.addRanges(parse(ctxt, treeNode));
            }
            return result;
        }
    }
    
    private static RangeFacet<Instant> parseAsText(String text) {
        try {
            return DateRangePreset.valueOf(text);
        } catch(IllegalArgumentException e) {
            return new DateRangeInterval(text);
        }
    }
    
    private static RangeFacet<Instant> parseNode(DeserializationContext ctxt, JsonNode node) {
        return ctxt.readTreeAsValue(node, DateRangeFacetItem.class);
    }
    
    private static  RangeFacet<Instant> parse(DeserializationContext ctxt, JsonNode jsonNode) {
        if(jsonNode.isString()) {
            return parseAsText(jsonNode.stringValue());
        } else {
            return parseNode(ctxt, jsonNode);
        }
    }
    
}
