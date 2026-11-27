package zzzank.probejs.lang.java.type;

import zzzank.probejs.lang.java.type.impl.*;

import java.lang.reflect.*;

public class TypeAdapter {
    @Deprecated
    public static TypeDescriptor getTypeDescription(AnnotatedType type) {
        return getTypeDescription(type, true);
    }

    @Deprecated
    public static TypeDescriptor getTypeDescriptionShallow(AnnotatedType type) {
        return getTypeDescription(type, false);
    }

    @Deprecated
    public static TypeDescriptor getTypeDescription(AnnotatedType type, boolean recursive) {
        if (type == null) {
            return null;
        }
        return getTypeDescription(type.getType(), recursive);
    }

    public static TypeDescriptor getTypeDescription(Type type) {
        return getTypeDescription(type, true);
    }

    public static TypeDescriptor getTypeDescriptionShallow(Type type) {
        return getTypeDescription(type, false);
    }

    public static TypeDescriptor getTypeDescription(Type type, boolean recursive) {
        if (type == null) {
            return null;
        } else if (type instanceof Class<?> clazz) {
            if (clazz.isArray()) {
                return new ArrayType(getTypeDescription(clazz.componentType(), recursive));
            }
            return new ClassType(clazz);
        } else if (type instanceof GenericArrayType arrayType) {
            return new ArrayType(arrayType);
        } else if (type instanceof ParameterizedType parameterizedType) {
            return new ParamType(parameterizedType);
        } else if (type instanceof TypeVariable<?> typeVariable) {
            return new VariableType(typeVariable, recursive);
        } else if (type instanceof WildcardType wildcardType) {
            return new WildType(wildcardType, recursive);
        }
        throw new RuntimeException("Unknown type to be resolved");
    }
}
