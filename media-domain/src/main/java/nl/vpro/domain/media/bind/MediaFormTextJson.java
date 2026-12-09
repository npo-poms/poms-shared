package nl.vpro.domain.media.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.*;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.node.ObjectNode;

import nl.vpro.domain.media.search.MediaFormText;

public class MediaFormTextJson {

    public static class Serializer extends ValueSerializer<MediaFormText> {

        @Override
        public void serialize(MediaFormText mediaFormText, JsonGenerator jsonGenerator, SerializationContext serializerProvider) {
            if (!mediaFormText.needsAttributes()) {
                if (mediaFormText.getValue() != null) {
                    jsonGenerator.writeString(mediaFormText.getValue());
                } else {
                    jsonGenerator.writeNull();
                }
            } else {
                jsonGenerator.writeStartObject();
                jsonGenerator.writeStringProperty("value", mediaFormText.getValue());
                if (mediaFormText.getBooleanOperator() != null) {
                    jsonGenerator.writeStringProperty("booleanOperator", mediaFormText.getBooleanOperator().name());
                }
                if (mediaFormText.getExactMatching() != null) {
                    jsonGenerator.writeBooleanProperty("exactMatching", mediaFormText.getExactMatching());
                }
                if (mediaFormText.getImplicitWildcard() != null) {
                    jsonGenerator.writeBooleanProperty("implicitWildcard", mediaFormText.getImplicitWildcard());
                  }
                jsonGenerator.writeEndObject();
            }
        }
    }

    public static class Deserializer extends ValueDeserializer<MediaFormText> {

        @Override
        public MediaFormText deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
            JsonToken token = jsonParser.currentToken();
            if (token.isScalarValue()) {
                return new MediaFormText(jsonParser.readValueAs(String.class));
            } else {
                ObjectNode treeNode = jsonParser.readValueAsTree();
                String text = treeNode.get("value").asString();
                MediaFormText formText = new MediaFormText(text);
                if (treeNode.has("booleanOperator")) {
                    MediaFormText.BooleanOperator booleanOperator =
                        MediaFormText.BooleanOperator.valueOf(treeNode.get("booleanOperator").asString());
                    formText.setBooleanOperator(booleanOperator);;
                }
                if (treeNode.has("exactMatching")) {
                    if (!treeNode.get("exactMatching").asBoolean()) {
                        formText.setExactMatching(false);
                    }
                }
                if (treeNode.has("implicitWildcard")) {
                    if (!treeNode.get("implicitWildcard").asBoolean()) {
                        formText.setImplicitWildcard(false);
                    }
                }
                return formText;

            }
        }
    }
}
