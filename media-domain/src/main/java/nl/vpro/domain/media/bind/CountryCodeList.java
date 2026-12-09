package nl.vpro.domain.media.bind;

import lombok.extern.slf4j.Slf4j;

import org.meeuw.i18n.regions.Region;
import tools.jackson.databind.SerializationContext;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.bind.AbstractJsonIterable;

/**
 * Might not be needed.
 * @author Michiel Meeuwissen
 * @since 5.12
 */
@Slf4j
public class CountryCodeList {

    private CountryCodeList() {
    }

    public static class Serializer extends AbstractJsonIterable.Serializer<Region> {

        @Override
        protected void serializeValue(Region value, JsonGenerator jgen, SerializationContext serializerProvider) {
            if (value == null) {
                log.warn("country code is null");
                jgen.writeNull();
            } else {
                jgen.writePOJO(new CountryWrapper(value));
            }
        }
    }

    public static class Deserializer extends AbstractJsonIterable.Deserializer<Region> {

        @Override
        protected Region deserializeValue(JsonNode node, DeserializationContext ctxt) {
            if (node == null) {
                return null;
            }
            try {
                CountryWrapper wrapper = ctxt.readTreeAsValue(node, CountryWrapper.class);
                return wrapper == null ? null : wrapper.getCode();

            } catch (Exception e) {
                log.warn(e.getMessage());
                return null;

            }
        }
    }
}
