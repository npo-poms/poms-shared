package nl.vpro.domain.media.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.media.support.AuthorizedDuration;

/**
 * Adapts the Duration of the media domain. (This actually contains an 'authority', but we don't expose that in json).
 * @author Michiel Meeuwissen
 * @since 2.3
 */
public class DurationToJsonTimestamp {

    public static class Serializer extends ValueSerializer<AuthorizedDuration> {

        @Override
        public void serialize(AuthorizedDuration value, JsonGenerator jgen, SerializationContext provider) {
            if (value == null || value.get() == null) {
                jgen.writeNull();
            } else {
                jgen.writeNumber(value.get().toMillis());
            }
        }
    }

    /**
     * @since 2.0
     */

    public static class Deserializer extends ValueDeserializer<AuthorizedDuration> {
        @Override
        public AuthorizedDuration deserialize(JsonParser jp, DeserializationContext ctxt) {
            return AuthorizedDuration.ofMillis(jp.getLongValue());
        }
    }
}
