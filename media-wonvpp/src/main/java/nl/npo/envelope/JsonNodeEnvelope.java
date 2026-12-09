package nl.npo.envelope;

import lombok.SneakyThrows;

import java.time.Instant;
import java.util.*;

import tools.jackson.databind.JsonNode;

import nl.vpro.jackson3.Jackson3Mapper;

/**
 * Kafka value envelop, where the content is more json
 * @param version
 * @param timestamp
 * @param metadata
 * @param type
 * @param contents
 */
public record JsonNodeEnvelope(String version, Instant timestamp, Map<String, Object> metadata, String type, JsonNode contents) {

    final static Jackson3Mapper mapper = Jackson3Mapper.getInstance();

    @SneakyThrows
    public byte[] bytes()  {
        return mapper.mapper().writeValueAsBytes(contents);
    }
}
