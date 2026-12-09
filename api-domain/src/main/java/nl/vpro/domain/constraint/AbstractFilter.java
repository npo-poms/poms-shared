/*
 * Copyright (C) 2013 Licensed under the Apache License, Version 2.0
 * VPRO The Netherlands
 */
package nl.vpro.domain.constraint;

import java.util.Objects;

import jakarta.xml.bind.annotation.*;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

/**
 * @author Roelof Jan Koekoek
 * @since 2.0
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlTransient
public abstract class AbstractFilter<T> implements DelegatingDisplayablePredicate<T> {

    protected Constraint<T> constraint;

    public AbstractFilter() {
    }

    public AbstractFilter(Constraint<T> constraint) {
        this.constraint = constraint;
    }

    public Constraint<T> getConstraint() {
        return constraint;
    }

    public void setConstraint(Constraint<T> constraint) {
        this.constraint = constraint;
    }
    @Override
    public Constraint<T> getPredicate() {
        return constraint;
    }

    @Override
    public boolean equals(Object o) {
        if(this == o) {
            return true;
        }
        if(!(o instanceof AbstractFilter filter)) {
            return false;
        }

        if(!Objects.equals(constraint, filter.constraint)) {
            return false;
        }

        return true;
    }

    @Override
    public int hashCode() {
        return constraint != null ? constraint.hashCode() : 0;
    }

    public static class Serializer extends ValueSerializer<Constraint> {
        @Override
        public void serialize(Constraint value, JsonGenerator jgen, SerializationContext provider) {
            if(value != null) {
                jgen.writePOJO(value);
            } else {
                jgen.writeNull();
            }
        }

    }

    public static class DeSerializer extends ValueDeserializer<Constraint> {
        @Override
        public Constraint deserialize(JsonParser jp, DeserializationContext ctxt) {
            return jp.readValueAs(Constraint.class);
        }
    }
}
