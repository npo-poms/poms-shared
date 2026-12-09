package nl.vpro.domain.media.update.bind;

import tools.jackson.databind.SerializationContext;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.bind.AbstractJsonIterable;
import nl.vpro.domain.media.UsedLanguage;


/**
 * Might not be needed. It seems that the only thing is currently arranges is that the empy list causes [].
 * @author Michiel Meeuwissen
 * @since 8.2
 */
public class LanguageList {

    private LanguageList() {
    }

    public static class Serializer extends AbstractJsonIterable.Serializer<UsedLanguage> {

        @Override
        protected void serializeValue(UsedLanguage value, JsonGenerator jgen, SerializationContext serializerProvider) {
            jgen.writePOJO(new UsedLanguageUpdateAdapter.Wrapper(value));
        }
    }

    public static class Deserializer extends AbstractJsonIterable.Deserializer<UsedLanguage> {

        @Override
        protected UsedLanguage deserializeValue(JsonNode node, DeserializationContext ctxt) {
            if (node.isString()) {
                return UsedLanguage.of(node.asString());
            } else {
                UsedLanguageUpdateAdapter.Wrapper wrapper = ctxt.readTreeAsValue(node, UsedLanguageUpdateAdapter.Wrapper.class);
                return wrapper.getUsedLanguage();
            }
        }
    }
}
