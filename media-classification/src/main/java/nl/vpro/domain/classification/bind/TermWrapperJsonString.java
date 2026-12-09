package nl.vpro.domain.classification.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

/**
 * Used to let the terms list in the MediaObject json be just an array of strings (see MSE-1267)
 *
 * @author Michiel Meeuwissen
 */
public class TermWrapperJsonString {

    private TermWrapperJsonString() {
    }

    public static class Serializer extends ValueSerializer<AbstractTermWrapper> {
        @Override
        public void serialize(AbstractTermWrapper value, JsonGenerator jgen, SerializationContext provider) {
            jgen.writeString(value.getName());
        }
    }

    public static abstract class Deserializer<T extends AbstractTermWrapper> extends ValueDeserializer<T> {
        @Override
        public T deserialize(JsonParser jp, DeserializationContext ctxt) {
            T wrapper = getTermWrapper();
            wrapper.setName(jp.getString());
            return wrapper;
        }
        protected abstract T getTermWrapper();

    }
}
