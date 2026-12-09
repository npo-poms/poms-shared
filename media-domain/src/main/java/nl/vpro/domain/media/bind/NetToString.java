package nl.vpro.domain.media.bind;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonGenerator;

import nl.vpro.domain.media.Net;

/**
 * Serialize Net to overlapping Channel scheme. This is necessary because  Net is an object while Channel is an Enum.
 *
 * @author roekoe
 * @since 2.1
 */
public class NetToString extends ValueSerializer<Net> {

    @Override
    public void serialize(Net value, JsonGenerator jgen, SerializationContext provider) {
        jgen.writeString(value.getId());
    }
}
