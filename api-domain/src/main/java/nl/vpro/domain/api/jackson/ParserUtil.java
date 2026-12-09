package nl.vpro.domain.api.jackson;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import tools.jackson.core.*;

/**
 * Helpers for things that jackson 2 offered on {@link JsonParser} itself.
 * @since 9.0
 */
public class ParserUtil {

    private ParserUtil() {
    }

    /**
     * Reads the values of the array the parser is currently at (the parser must be at {@link JsonToken#START_ARRAY}). Like what {@code jp.clearCurrentToken(); jp.readValuesAs(type)} did in jackson 2.
     */
    public static <T> Iterator<T> readArrayValues(JsonParser jp, Class<T> type) {
        final List<T> result = new ArrayList<>();
        while (jp.nextToken() != JsonToken.END_ARRAY) {
            result.add(jp.readValueAs(type));
        }
        return result.iterator();
    }

    /**
     * Like {@code codec.treeToValue(node, type)} in jackson 2.
     */
    public static <T> T treeToValue(JsonParser jp, TreeNode node, Class<T> type) {
        final ObjectReadContext context = jp.objectReadContext();
        try (JsonParser treeParser = context.treeAsTokens(node)) {
            return context.readValue(treeParser, type);
        }
    }
}
