package nl.vpro.domain.api.jackson.page;

import nl.vpro.domain.api.jackson.ParserUtil;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import tools.jackson.core.JsonGenerator;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;

import nl.vpro.domain.api.page.PageSearch;
import nl.vpro.domain.api.page.RelationFacet;
import nl.vpro.domain.api.page.RelationFacetList;
import nl.vpro.domain.api.page.RelationSearch;

/**
 * @author Michiel Meeuwissen
 * @since 3.0
 */
public class RelationFacetListJson {
    private RelationFacetListJson() {
    }

    public static class Serializer extends ValueSerializer<RelationFacetList> {
        @Override
        public void serialize(RelationFacetList facets, JsonGenerator jgen, SerializationContext provider) {
            if (facets.getFilter() != null || facets.getSubSearch() != null) {
                jgen.writeStartObject();
                if (facets.size() == 1) {
                    jgen.writePOJOProperty("value", facets.iterator().next());
                } else {
                    jgen.writeArrayPropertyStart("value");
                    for (RelationFacet matcher : facets) {
                        jgen.writePOJO(matcher);
                    }
                    jgen.writeEndArray();
                }
                if (facets.getFilter() != null) {
                    jgen.writePOJOProperty("filter", facets.getFilter());
                }
                if (facets.getSubSearch() != null) {
                    jgen.writePOJOProperty("subSearch", facets.getSubSearch());
                }
                jgen.writeEndObject();
            } else {
                if (facets.size() == 1) {
                    jgen.writePOJO(facets.iterator().next());
                } else {
                    jgen.writeStartArray();
                    for (RelationFacet facet : facets.getFacets()) {
                        jgen.writePOJO(facet);
                    }
                    jgen.writeEndArray();
                }
            }
        }
    }
    public static class Deserializer extends ValueDeserializer<RelationFacetList> {

        @Override
        public RelationFacetList deserialize(JsonParser jp, DeserializationContext ctxt) {
            if(jp.streamReadContext().inObject()) {
                JsonNode jsonNode = jp.readValueAsTree();
                JsonNode m = jsonNode.get("value");
                if (m == null) {
                    List<RelationFacet> facets = new ArrayList<>();
                    RelationFacet facet = ParserUtil.treeToValue(jp, jsonNode, RelationFacet.class);
                    facets.add(facet);
                    return new RelationFacetList(facets);
                } else {
                    List<RelationFacet> facets = new ArrayList<>();
                    if (m.isArray()) {
                        ArrayNode array = (ArrayNode) m;
                        for (JsonNode node : array) {
                            RelationFacet f = ParserUtil.treeToValue(jp, node, RelationFacet.class);
                            facets.add(f);
                        }
                    } else {
                        facets.add(ParserUtil.treeToValue(jp, m, RelationFacet.class));
                    }
                    RelationFacetList result = new RelationFacetList(facets);
                    JsonNode filter = jsonNode.get("filter");
                    if (filter != null) {
                        result.setFilter(ParserUtil.treeToValue(jp, filter, PageSearch.class));
                    }
                    JsonNode subSearch = jsonNode.get("subSearch");
                    if (subSearch != null) {
                        result.setSubSearch(ParserUtil.treeToValue(jp, subSearch, RelationSearch.class));
                    }
                    return result;

                }
            } else if(jp.streamReadContext().inArray()) {
                List<RelationFacet> list = new ArrayList<>();
                Iterator<RelationFacet> i = ParserUtil.readArrayValues(jp, RelationFacet.class);
                while(i.hasNext()) {
                    list.add(i.next());
                }
                return new RelationFacetList(list);
            } else {
                throw new IllegalStateException();
            }
        }
    }
}
