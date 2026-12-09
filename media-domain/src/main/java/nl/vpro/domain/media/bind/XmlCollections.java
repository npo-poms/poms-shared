package nl.vpro.domain.media.bind;

import java.util.List;

import tools.jackson.core.*;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.media.update.collections.XmlCollection;

public class XmlCollections {

    public static class Serializer extends ValueSerializer<XmlCollection<?>> {
        @Override
        public void serialize(XmlCollection<?> objects, JsonGenerator gen, SerializationContext serializerProvider) {
            gen.writeStartArray();
            for (Object o : objects) {
                gen.writePOJO(o);
            }
            gen.writeEndArray();
        }
    }


    public static class Deserializer extends ValueDeserializer<XmlCollection<?>> {


        @Override
        public XmlCollection<?> deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
            List<?> values = jsonParser.readValueAs(List.class);
            return  new XmlCollection<>(values);
        }
    }
}

