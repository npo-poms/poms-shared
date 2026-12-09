package nl.vpro.domain.gtaa;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import tools.jackson.databind.DatabindContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.jsontype.impl.TypeIdResolverBase;
import tools.jackson.databind.type.TypeFactory;

/**
 * @author Michiel Meeuwissen
 * @since 5.11
 */
public class GTAAConceptIdResolver extends TypeIdResolverBase {

    private static boolean inited = false;
    static {
        init();
    }

    @SuppressWarnings("unchecked")
    static void init() {
        if (! inited) {
            for (JsonSubTypes.Type type : GTAAConcept.class.getAnnotation(JsonSubTypes.class).value()) {
                Scheme.init((Class<? extends GTAAConcept>) type.value());
            }
            inited = true;
        }
    }

    @Override
    public String idFromValue(DatabindContext context, Object value) {
        return idFromValueAndType(context, value, value.getClass());

    }

    @Override
    public String idFromValueAndType(DatabindContext context, Object value, Class<?> suggestedType) {
        return suggestedType.getAnnotation(GTAAScheme.class).value().getJsonObjectType();

    }

    @Override
    public JsonTypeInfo.Id getMechanism() {
        return JsonTypeInfo.Id.CUSTOM;
    }
    @Override
    public JavaType typeFromId(DatabindContext context, String objectType) {
        return TypeFactory.createDefaultInstance()
            .constructSimpleType(Scheme.ofJsonObjectType(objectType).getImplementation(), new JavaType[0]);
    }
}
