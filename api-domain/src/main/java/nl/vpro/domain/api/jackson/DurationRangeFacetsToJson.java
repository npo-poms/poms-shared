/*
 * Copyright (C) 2014 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api.jackson;

import java.time.Duration;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.TreeNode;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.node.StringNode;

import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import nl.vpro.domain.api.*;

/**
 * @author Michiel Meeuwissen
 * @since 5.3
 */
public class DurationRangeFacetsToJson {

    private DurationRangeFacetsToJson() {
    }

    public static class Serializer extends ValueSerializer<DurationRangeFacets<?>> {

        @Override
        public void serialize(DurationRangeFacets<?> value, JsonGenerator jgen, SerializationContext provider) {
            jgen.writeStartArray();
            for(RangeFacet<Duration> item : value.getRanges()) {
                jgen.writePOJO(item);
            }
            jgen.writeEndArray();
        }
    }

    public static class Deserializer extends ValueDeserializer<DurationRangeFacets<?>> {

        @Override
        public DurationRangeFacets<?> deserialize(JsonParser jp, DeserializationContext ctxt) {
            DurationRangeFacets<?> result = new DurationRangeFacets<>();

            TreeNode treeNode = jp.objectReadContext().readTree(jp);
            if(treeNode instanceof ArrayNode arrayNode) {
                for(JsonNode jsonNode : arrayNode) {
                    if(jsonNode.isString()) {
                        result.addRanges(new DurationRangeInterval(jsonNode.stringValue()));
                    } else {
                        result.addRanges(ParserUtil.treeToValue(jp, jsonNode, DurationRangeFacetItem.class));
                    }
                }
            } else if(treeNode instanceof ObjectNode) {
                result.addRanges(ParserUtil.treeToValue(jp, treeNode, DurationRangeFacetItem.class));
            } else if(treeNode instanceof StringNode) {
                result.addRanges(new DurationRangeInterval(((StringNode)treeNode).stringValue()));
            } else {
                throw new IllegalArgumentException("Unsupported node: " + treeNode.toString());
            }

            return result;
        }
    }
}
