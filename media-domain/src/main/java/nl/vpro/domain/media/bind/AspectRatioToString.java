package nl.vpro.domain.media.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.media.AspectRatio;

/**
 * @author Michiel Meeuwissen
 * @since 2.0
 */
public class AspectRatioToString {

    private AspectRatioToString() {
    }

    public static class Serializer extends ValueSerializer<AspectRatio> {

        @Override
        public void serialize(AspectRatio value, JsonGenerator jgen, SerializationContext provider) {
            jgen.writeString(value.toString());
        }
    }

    public static class Deserializer extends ValueDeserializer<AspectRatio> {
        @Override
        public AspectRatio deserialize(JsonParser jp, DeserializationContext ctxt) {
            return AspectRatio.fromString(jp.getString());
        }
    }

}
