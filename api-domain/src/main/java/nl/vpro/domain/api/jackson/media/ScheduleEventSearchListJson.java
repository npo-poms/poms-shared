package nl.vpro.domain.api.jackson.media;

import nl.vpro.domain.api.jackson.ParserUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import nl.vpro.domain.api.media.ScheduleEventSearch;

/**
 * @author Michiel Meeuwissen
 * @since 5.3
 */
public class ScheduleEventSearchListJson {

    private ScheduleEventSearchListJson() {
    }


    public static class Serializer extends ValueSerializer<List<ScheduleEventSearch>> {
        @Override
        public void serialize(List<ScheduleEventSearch> value, JsonGenerator jgen, SerializationContext provider) {
            if (value.size() == 1) {
                jgen.writePOJO(value.iterator().next());
            } else {
                jgen.writeStartArray();
                for (ScheduleEventSearch scheduleEventSearch : value) {
                    jgen.writePOJO(scheduleEventSearch);
                }
                jgen.writeEndArray();
            }

        }
    }

    public static class Deserializer extends ValueDeserializer<List<ScheduleEventSearch>> {

        @Override
        public List<ScheduleEventSearch> deserialize(JsonParser jp, DeserializationContext ctxt) {
            if (jp.streamReadContext().inObject()) {
                jp.clearCurrentToken();
                ScheduleEventSearch scheduleEventSearch = jp.readValueAs(ScheduleEventSearch.class);
                return Arrays.asList(scheduleEventSearch);
            } else if (jp.streamReadContext().inArray()) {
                List<ScheduleEventSearch> list = new ArrayList<>();
                Iterator<ScheduleEventSearch> i = ParserUtil.readArrayValues(jp, ScheduleEventSearch.class);
                while (i.hasNext()) {
                    list.add(i.next());
                }
                return list;
            } else {
                throw new IllegalStateException();
            }
        }
    }
}
