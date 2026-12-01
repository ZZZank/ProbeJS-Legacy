package zzzank.probejs.utils.config.serde;

import zzzank.probejs.lang.java.type.TypeAdapter;

import java.lang.reflect.Type;

/**
 * @param <I> intermediate object type, used by {@link zzzank.probejs.utils.config.serde.ConfigSerde}
 * @author ZZZank
 */
public interface ConfigSerdeFactory<I> {

    ConfigSerde<I, ?> getSerde(Type type);

    static Class<?> asClass(Type type) {
        if (type instanceof Class<?> c) {
            return c;
        }
        var typeDescriptor = TypeAdapter.getTypeDescriptionShallow(type);
        return typeDescriptor == null ? null : typeDescriptor.asClass();
    }
}
