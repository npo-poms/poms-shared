package nl.vpro.domain.media.bind;

import tools.jackson.databind.SerializationContext;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.bind.AbstractJsonIterable;
import nl.vpro.domain.user.Broadcaster;

/**
 * Might not be needed.
 * @author Michiel Meeuwissen
 * @since 5.12
 */
public class BroadcasterList {

    private BroadcasterList() {
    }

    public static class Serializer extends AbstractJsonIterable.Serializer<Broadcaster> {

        @Override
        protected void serializeValue(Broadcaster value, JsonGenerator jgen, SerializationContext provider) {
            jgen.writePOJO(value);
        }
    }

    public static class Deserializer extends AbstractJsonIterable.Deserializer<Broadcaster> {

        @Override
        protected Broadcaster deserializeValue(JsonNode node, DeserializationContext ctxt) {
            return ctxt.readTreeAsValue(node, Broadcaster.class);
        }
    }
}
