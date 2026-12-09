package nl.npo.wonvpp.domain;

import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;

import java.io.*;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.checkerframework.checker.nullness.qual.NonNull;

import tools.jackson.core.JacksonException;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.module.SimpleModule;

import nl.npo.envelope.NotifyEnvelope;
import nl.vpro.jackson3.LocaleDeserializer;
import nl.vpro.jackson3.Jackson3Mapper;

@Log4j2
public class Utils {

    private static final ObjectMapper MAPPER = Utils.createObjectMapper();


    public static ObjectMapper createObjectMapper() {
        // The JSON can be a bit sloppy, so some leniency features
        return Jackson3Mapper.getStrictInstance()
            .rebuild()
            .configure(b -> b
                .enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)
                .enable(JsonReadFeature.ALLOW_TRAILING_COMMA)
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
                .addModule(new SimpleModule()
                    .addDeserializer(Locale.class, new LocaleDeserializer() {}) // supports accept empty as null
                )
            )
            .build()
            .mapper();
    }

    /**
     * Read a top-level JSON array into a List<CatalogEntry>
     * @param stream
     * @return
     */
    public static List<CatalogEntry> unmarshal(@NonNull InputStream stream) {
        return MAPPER.readerForListOf(CatalogEntry.class)
            .readValue(stream);
    }

    /**
     * Read a top-level JSON array into a List<CatalogEntry>
     * @param stream
     * @return
     */
    public static List<CatalogEntry> unmarshalEnvelop(@NonNull InputStream stream, Consumer<byte[]> consumer) {
        NotifyEnvelope envelope = MAPPER.readerFor(NotifyEnvelope.class)
            .readValue(stream);
        if (consumer != null) {
            consumer.accept(envelope.bytes());
        }
        return unmarshal(envelope);
    }

    public static List<CatalogEntry> unmarshal(@NonNull NotifyEnvelope envelope) {
        try {

            return unmarshal(new ByteArrayInputStream(envelope.bytes()));
        } catch (JacksonException e) {
            log.warn(new String(envelope.bytes()));
            throw new RuntimeException(e);
        }
    }
}
