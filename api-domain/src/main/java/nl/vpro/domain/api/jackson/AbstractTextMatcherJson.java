/*
 * Copyright (C) 2016 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.api.jackson;

import java.util.function.Function;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.api.*;

import static nl.vpro.domain.api.AbstractTextMatcher.DEFAULT_MATCH;
import static nl.vpro.domain.api.TextMatcher.DEFAULT_MATCHTYPE;

/**
 * @author rico
 * @since 4.6
 */
public abstract class AbstractTextMatcherJson<T extends AbstractTextMatcher<S>, S extends MatchType> {

    private static final String VALUE = "value";
    private static final String MATCH = "match";
    private static final String MATCH_TYPE = "matchType";
    private static final String CASE_SENSITIVE= "caseSensitive";
    private static final String FUZZINESS = "fuzziness";
    private static final String SEMANTIC = "semantic";


    protected final Function<String, T> constructor;
    protected final Function<String, S> valueOf;

    protected AbstractTextMatcherJson(Function<String,  T> constructor, Function<String, S> valueOf) {
        this.constructor = constructor;
        this.valueOf = valueOf;
    }


    public final void serialize(T value, JsonGenerator jgen, SerializationContext provider) {
        if ((value.getMatch() != DEFAULT_MATCH) || !(value.getMatchType().getName().equals(DEFAULT_MATCHTYPE.getName())) || ! value.isCaseSensitive() || value.isSemantic()) {
            jgen.writeStartObject();
            jgen.writeStringProperty(VALUE, value.getValue());
            if (value.getMatch() != DEFAULT_MATCH) {
                jgen.writeStringProperty(MATCH, value.getMatch().name());
            }
            if (!value.getMatchType().getName().equals(DEFAULT_MATCHTYPE.getName())) {
                jgen.writeStringProperty(MATCH_TYPE, value.getMatchType().getName());
            }
            if (! value.isCaseSensitive()) {
                jgen.writeBooleanProperty(CASE_SENSITIVE, false);
            }
            if (value.getFuzziness() != null) {
                jgen.writeStringProperty(FUZZINESS, value.getFuzziness());
            }
            if (value.isSemantic()) {
                jgen.writeBooleanProperty(SEMANTIC, value.isSemantic());
            }
            jgen.writeEndObject();
        } else {
            jgen.writeString(value.getValue());
        }
    }

    public final T deserialize(JsonParser jp, DeserializationContext ctxt) {
        if (jp.streamReadContext().inObject()) {
            JsonNode jsonNode = jp.readValueAsTree();
            return from(jsonNode);
        } else {
            return constructor.apply(jp.getString());
        }
    }

    public T from(JsonNode jsonNode) {
        if (jsonNode.isString()) {
            return constructor.apply(jsonNode.stringValue());
        } else {
            JsonNode m = jsonNode.get(MATCH);
            Match match = m == null ? DEFAULT_MATCH : Match.valueOf(m.asString().toUpperCase());
            JsonNode mt = jsonNode.get(MATCH_TYPE);
            S matchType = mt == null ? null : valueOf.apply(mt.asString().toUpperCase());

            T textMatcher = constructor.apply(jsonNode.get(VALUE).asString());
            JsonNode ic = jsonNode.get(CASE_SENSITIVE);
            boolean caseSensitive = ic == null || ic.asBoolean();
            if (! caseSensitive) {
                textMatcher.setCaseSensitive(false);
            }
            JsonNode fuzzinessNode = jsonNode.get(FUZZINESS);
            if (fuzzinessNode != null) {
                String fuzziness = fuzzinessNode.asString().toUpperCase();
                textMatcher.setFuzziness(fuzziness);
            }

            JsonNode semantic = jsonNode.get(SEMANTIC);
            if (semantic != null) {
                textMatcher.setSemantic(semantic.asBoolean());
            }


            textMatcher.setMatch(match);
            textMatcher.setMatchType(matchType);
            return textMatcher;
        }
    }

}
