package nl.vpro.domain.media;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Objects;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.*;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

import nl.vpro.domain.DomainObject;
import nl.vpro.domain.media.support.SimpleValueMediaObjectOwnableListItem;


/**
 * Represents one target group {@link TargetGroupType} in a {@link TargetGroups} list.
 */
@Entity
@XmlAccessorType(XmlAccessType.NONE)
@XmlType(name = "targetGroupType")
@Getter
@Setter
@JsonSerialize(using = TargetGroup.Serializer.class)
@JsonDeserialize(using = TargetGroup.Deserializer.class)
public class TargetGroup extends DomainObject implements SimpleValueMediaObjectOwnableListItem<TargetGroup, TargetGroups, TargetGroupType> {

    @Serial
    private static final long serialVersionUID = 6530310295897331244L;

    @ManyToOne(targetEntity = TargetGroups.class, fetch = FetchType.LAZY)
    @XmlTransient
    private TargetGroups parent;

    @Enumerated(EnumType.STRING)
    @XmlValue
    public TargetGroupType value;


    public TargetGroup() {}

    @lombok.Builder(builderClassName = "Builder")
    public TargetGroup(TargetGroupType value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TargetGroup that = (TargetGroup) o;
        return value == that.value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }


    @Override
    public TargetGroup clone() {
        try {
            return (TargetGroup) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException();
        }

    }

    @Override
    public int compareTo(TargetGroup o) {
        return 0;

    }


    public static class Serializer extends ValueSerializer<TargetGroup> {
        @Override
        public void serialize(TargetGroup value, JsonGenerator gen, SerializationContext serializers) {
            gen.writeString(value.getValue().name());
        }
    }


    public static class Deserializer extends ValueDeserializer<TargetGroup> {
        @Override
        public TargetGroup deserialize(JsonParser p, DeserializationContext ctxt) {
            try {
                return new TargetGroup(TargetGroupType.valueOf(p.getValueAsString()));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }
}
