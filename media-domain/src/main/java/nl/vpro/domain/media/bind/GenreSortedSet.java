package nl.vpro.domain.media.bind;

import java.util.SortedSet;
import java.util.TreeSet;

import tools.jackson.core.*;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;

import nl.vpro.domain.bind.AbstractJsonIterable;
import nl.vpro.domain.media.Genre;
import nl.vpro.jackson3.Jackson3Mapper;

/**
 * Might not be needed.
 * @author Michiel Meeuwissen
 * @since 5.12
 */
public class GenreSortedSet {


    public static class Serializer extends ValueSerializer<SortedSet<Genre>> {

        @Override
        public boolean isEmpty(SerializationContext provider, SortedSet<Genre> value) {
            return AbstractJsonIterable.defaultIsEmpty(provider, value);

        }

        @Override
        public void serialize(SortedSet<Genre> genres, JsonGenerator jgen, SerializationContext serializerProvider) {
            jgen.writeStartArray();
            for (Genre gt : genres) {
                jgen.writePOJO(gt);
            }
            jgen.writeEndArray();
        }

    }

    public static class Deserializer extends ValueDeserializer<Iterable<Genre>> {

        @Override
        public Iterable<Genre> deserialize(JsonParser jp, DeserializationContext ctxt) {

            final SortedSet<Genre> types = new TreeSet<>();

            final ArrayNode array = jp.readValueAs(ArrayNode.class);
            for (JsonNode jsonNode : array) {
                Genre type = ctxt.readTreeAsValue(jsonNode, Genre.class);
                types.add(type);
            }
            return types;
        }
    }
}
