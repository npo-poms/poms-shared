package nl.vpro.domain.api.jackson;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.api.media.RelationSearch;
import nl.vpro.domain.api.media.RelationSearchList;

/**
 * @author Michiel Meeuwissen
 * @since 3.3
 */
public class RelationSearchListJson {

    private RelationSearchListJson() {
    }


    public static class Serializer extends ValueSerializer<RelationSearchList> {
        @Override
        public void serialize(RelationSearchList value, JsonGenerator jgen, SerializationContext provider) {
            if (value.size() == 1) {
                jgen.writePOJO(value.iterator().next());
            } else {
                jgen.writeStartArray();
                for (RelationSearch relationSearch : value.asList()) {
                    jgen.writePOJO(relationSearch);
                }
                jgen.writeEndArray();
            }

        }
    }

    public static class Deserializer extends ValueDeserializer<RelationSearchList> {

        @Override
        public RelationSearchList deserialize(JsonParser jp, DeserializationContext ctxt) {
            if (jp.streamReadContext().inObject()) {
                jp.clearCurrentToken();
                RelationSearch rs = jp.readValueAs(RelationSearch.class);
                return new RelationSearchList(rs);
            } else if (jp.streamReadContext().inArray()) {
                List<RelationSearch> list = new ArrayList<>();
                Iterator<RelationSearch> i = ParserUtil.readArrayValues(jp, RelationSearch.class);
                while (i.hasNext()) {
                    list.add(i.next());
                }
                return new RelationSearchList(list.toArray(new RelationSearch[0]));
            } else {
                throw new IllegalStateException();
            }
        }
    }
}
