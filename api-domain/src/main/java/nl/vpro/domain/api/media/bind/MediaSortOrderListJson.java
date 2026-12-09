package nl.vpro.domain.api.media.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.node.ObjectNode;

import nl.vpro.domain.api.Order;
import nl.vpro.domain.api.media.*;
import nl.vpro.util.IntegerVersion;
import nl.vpro.util.Version;

/**
 * @author Michiel Meeuwissen
 * @since 5.5
 */
public class MediaSortOrderListJson {

    private static final IntegerVersion V55 = Version.of(5, 5);

    public static class Serializer extends ValueSerializer<MediaSortOrderList> {

        @Override
        public void serialize(MediaSortOrderList mediaSortOrders, JsonGenerator jgen, SerializationContext serializerProvider) {

            if (mediaSortOrders != null) {
                boolean backwards = Compatibility.versionBefore(V55) || mediaSortOrders.size() <= 1;
                if(backwards) {
                    for (MediaSortOrder so : mediaSortOrders) {
                        if (so instanceof TitleSortOrder) {
                            backwards = false;
                            break;
                        }
                    }
                }
                if (backwards) {
                    jgen.writeStartObject();
                    for (MediaSortOrder so : mediaSortOrders) {
                        jgen.writeStringProperty(so.getField().name(), so.getOrder().name());
                    }
                    jgen.writeEndObject();

                } else {
                    jgen.writeStartArray();
                    for (MediaSortOrder so : mediaSortOrders) {
                        if ((so.getOrder() == null || so.getOrder() == Order.ASC) && (!(so instanceof TitleSortOrder))) {
                            jgen.writeString(so.getField().name());
                        } else {
                            jgen.writePOJO(so);
                        }
                    }
                    jgen.writeEndArray();
                }
            } else {
                jgen.writeNull();

            }
        }
    }
    public static class Deserializer extends ValueDeserializer<MediaSortOrderList> {

        @Override
        public MediaSortOrderList deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
            MediaSortOrderList list = new MediaSortOrderList();
            JsonToken token = jsonParser.currentToken();
            switch (token) {
                case START_OBJECT -> {
                    jsonParser.nextToken();
                    while (jsonParser.hasToken(JsonToken.PROPERTY_NAME)) {
                        String[] nextField = jsonParser.getString().split(":", 2);
                        MediaSortField field = MediaSortField.valueOf(nextField[0]);
                        jsonParser.nextToken();
                        if (jsonParser.hasToken(JsonToken.VALUE_STRING)) {
                            Order order = Order.valueOf(jsonParser.getString());
                            list.add(new MediaSortOrder(field, order));
                        } else {
                            TitleSortOrder titleSortOrder = jsonParser.readValueAs(TitleSortOrder.class);
                            list.add(titleSortOrder);
                        }
                        jsonParser.nextToken();
                    }
                }
                case START_ARRAY -> {
                    while (jsonParser.nextToken() != JsonToken.END_ARRAY) {
                        switch (jsonParser.currentToken()) {
                            case START_OBJECT -> {
                                ObjectNode o = jsonParser.readValueAsTree();
                                if (o.get("field").asString().equals("title")) {
                                    list.add(deserializationContext.readTreeAsValue(o, TitleSortOrder.class));
                                } else {
                                    list.add(deserializationContext.readTreeAsValue(o, MediaSortOrder.class));

                                }
                            }
                            case VALUE_STRING -> {
                                MediaSortField sf = MediaSortField.valueOf(jsonParser.getString());
                                list.add(new MediaSortOrder(sf));
                            }
                        }
                    }
                }
            }
            return list;
        }
    }
}
