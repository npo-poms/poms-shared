package nl.vpro.domain.media.bind;

import tools.jackson.databind.ValueDeserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;

import nl.vpro.domain.media.*;

/**
 * Resolves polymorphism of credits. Make sure to unmarshal as a {@link Person} if that is appropriate, and to {@link Name} otherwise.
 * <p>
 * Using {@link com.fasterxml.jackson.annotation.JsonTypeId} would have been possible too, but that would make the 'objectType' required, and we have to republish everything.
 * <p>
 * There is not real reason, it is simple to recognize by other fields wether we want a Person or not.
 * <p>
 * This class is added as a JsonDeserializer only on {@link Credits}, and to avoid infinite recursion, in all extensions this is overridden by the default again.
 * <p>
 * We do however include {@link Credits#getObjectType()} for the serializer, so other implementors (perhaps we in the future) may choose to switch on that after all.
 *
 * @author Michiel Meeuwissen
 * @since 5.12
 */
public class CreditsDeserializer extends ValueDeserializer<Credits> {
    @Override
    public Credits deserialize(JsonParser jp, DeserializationContext ctxt) {
        JsonNode node = jp.readValueAsTree();
        String objectType = node.has("objectType") ? node.get("objectType").stringValue() : null;
        if ((objectType != null && objectType.equals("person")) || (objectType == null && (node.has("givenName") || node.has("familyName")))) {
            return ctxt.readTreeAsValue(node, Person.class);
        } else {
            return ctxt.readTreeAsValue(node, Name.class);

        }

    }
}
