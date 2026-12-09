package nl.vpro.domain.page;

import tools.jackson.databind.ValueDeserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

/**
 * @author Michiel Meeuwissen
 * @since 3.2
 */
public class PageTypeDeserializer extends ValueDeserializer<PageType> {
    @Override
    public PageType deserialize(JsonParser jp, DeserializationContext ctxt) {
        String value = jp.getString();
        if ("NEWS".equals(value)) {
            value = "ARTICLE";
        }
        return PageType.valueOf(value);

    }
}
