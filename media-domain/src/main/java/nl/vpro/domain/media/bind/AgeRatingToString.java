package nl.vpro.domain.media.bind;

import lombok.extern.slf4j.Slf4j;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.media.AgeRating;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
@Slf4j
public class AgeRatingToString {

    private AgeRatingToString() {
    }

    public static class Serializer extends ValueSerializer<AgeRating> {

        @Override
        public void serialize(AgeRating value, JsonGenerator jgen, SerializationContext provider) {
            if (value == AgeRating.NOT_YET_RATED){
                jgen.writeNull();
            } else {
                jgen.writeString(value.getXmlValue());
            }
        }
    }

    public static class Deserializer extends ValueDeserializer<AgeRating> {
        @Override
        public AgeRating deserialize(JsonParser jp, DeserializationContext ctxt) {
            try {
                return AgeRating.xmlValueOf(jp.getString());
            } catch (IllegalArgumentException iae) {
                log.warn(iae.getMessage());
                return null;
            }
        }
    }

}
