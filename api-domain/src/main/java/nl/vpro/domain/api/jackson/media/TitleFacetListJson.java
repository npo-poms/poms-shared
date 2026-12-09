package nl.vpro.domain.api.jackson.media;

import nl.vpro.domain.api.jackson.ParserUtil;

import java.io.IOException;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import nl.vpro.domain.api.FacetOrder;
import nl.vpro.domain.api.media.MediaSearch;
import nl.vpro.domain.api.media.TitleFacet;
import nl.vpro.domain.api.media.TitleFacetList;
import nl.vpro.domain.api.media.TitleSearch;

/**
 * @author Michiel Meeuwissen
 * @since 5.5
 */
public class TitleFacetListJson {

    private TitleFacetListJson() {
    }

    public static class Serializer extends ValueSerializer<TitleFacetList> {
        @Override
        public void serialize(TitleFacetList facets, JsonGenerator jgen, SerializationContext provider) {
            if (facets.getFacets() == null)  {
                // backwards compatible
                writeBackwards(jgen, facets);
            } else {
                jgen.writeStartArray();
                if (facets.getMax() != null) {
                    writeBackwards(jgen, facets);
                }
                for (TitleFacet facet : facets.getFacets()) {
                    jgen.writePOJO(facet);
                }
                jgen.writeEndArray();
            }
        }
    }
    public static class Deserializer extends ValueDeserializer<TitleFacetList> {

        @Override
        public TitleFacetList deserialize(JsonParser jp, DeserializationContext ctxt) {
            TitleFacetList result = new TitleFacetList();
            if(jp.streamReadContext().inObject()) {
                JsonNode jsonNode = jp.readValueAsTree();
                if (! readBackwards(result, jp, jsonNode)) {
                    TitleFacet f = ParserUtil.treeToValue(jp, jsonNode, TitleFacet.class);
                    result.setFacets(Arrays.asList(f));
                }
            } else if(jp.streamReadContext().inArray()) {
                List<TitleFacet> list = new ArrayList<>();
                Iterator<JsonNode> i = ParserUtil.readArrayValues(jp, JsonNode.class);
                while(i.hasNext()) {
                    JsonNode n = i.next();
                    if (isBackwards(n)) {
                        readBackwards(result, jp, n);
                    } else {
                        list.add(ParserUtil.treeToValue(jp, n, TitleFacet.class));
                    }

                }
                if (!list.isEmpty()) {
                    result.setFacets(list);
                }
            } else {
                throw new IllegalStateException();
            }
            return result;
        }
    }

    protected static void writeBackwards(JsonGenerator jgen, TitleFacetList facets) {
        jgen.writeStartObject();
        jgen.writePOJOProperty("max", facets.getMax());
        jgen.writePOJOProperty("sort", facets.getSort());
        jgen.writeEndObject();
    }

    protected static boolean isBackwards(JsonNode n) {
        if (n.isObject()) {
            ObjectNode node = (ObjectNode) n;
            JsonNode max = node.get("max");
            JsonNode sort = node.get("sort");
            if (max != null || sort != null) {
                return true;
            }
            if (node.size() == 0) {
                return true;
            }

        }
        return false;
    }

    protected static boolean readBackwards(TitleFacetList result, JsonParser jp, JsonNode jsonNode) {
        boolean readbackwards = false;
        JsonNode filter = jsonNode.get("filter");
        if (filter != null) {
            result.setFilter(ParserUtil.treeToValue(jp, filter, MediaSearch.class));
            readbackwards = true;
        }
        JsonNode subSearch = jsonNode.get("subSearch");
        if (subSearch != null) {
            TitleSearch object = ParserUtil.treeToValue(jp, subSearch, TitleSearch.class);
            result.setSubSearch(object);
        }
        JsonNode max = jsonNode.get("max");
        if (max != null) {
            result.setMax(max.intValue());
            readbackwards = true;
        }
        JsonNode sort  = jsonNode.get("sort");
        if (sort != null) {
            result.setSort(FacetOrder.backwardCompatibleValueOf(sort.stringValue()));
            readbackwards = true;
        }
        return readbackwards;
    }

}
