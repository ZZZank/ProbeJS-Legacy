package zzzank.probejs.lang.java.type.impl;

import zzzank.probejs.lang.java.type.TypeAdapter;
import zzzank.probejs.lang.java.type.TypeDescriptor;
import zzzank.probejs.utils.CollectUtils;
import zzzank.probejs.utils.ReflectUtils;

import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

public final class ParamType extends TypeDescriptor.MaybeConsolidatable {
    public final TypeDescriptor base;
    public final List<TypeDescriptor> params;

    public ParamType(ParameterizedType parameterizedType) {
        this(
            TypeAdapter.getTypeDescriptionShallow(parameterizedType.getRawType()),
            collectParams(parameterizedType)
        );
    }

    /// @see ReflectUtils#collectTypeParameters(Class) similar
    private static List<TypeDescriptor> collectParams(ParameterizedType parameterized) {
        if (!(parameterized.getRawType() instanceof Class<?>)) {
            // just in case
            return CollectUtils.mapToList(
                parameterized.getActualTypeArguments(),
                TypeAdapter::getTypeDescriptionShallow
            );
        }

        var result = new ArrayList<TypeDescriptor>();
        var usedNames = new HashSet<String>();

        while (parameterized.getRawType() instanceof Class<?> c) {
            var parameters = c.getTypeParameters();
            var arguments = parameterized.getActualTypeArguments();

            if (parameters.length == arguments.length) {
                for (int i = 0; i < parameters.length; i++) {
                    if (usedNames.add(parameters[i].getName())) {
                        result.add(TypeAdapter.getTypeDescriptionShallow(arguments[i]));
                    }
                }
            }

            if (ReflectUtils.isNonStaticMemberClass(c) && parameterized.getOwnerType() instanceof ParameterizedType parameterizedOwner) {
                parameterized = parameterizedOwner;
            } else {
                break;
            }
        }

        return result;
    }

    public ParamType(TypeDescriptor base, List<TypeDescriptor> params) {
        this.base = base;
        this.params = params;
    }

    @Override
    public boolean canConsolidate() {
        return this.params.stream().anyMatch(TypeDescriptor::canConsolidate);
    }

    @Override
    protected TypeDescriptor consolidateImpl(Function<VariableType, TypeDescriptor> mapping) {
        return new ParamType(this.base, CollectUtils.mapToList(this.params, t -> t.consolidate(mapping)));
    }

    @Override
    public Class<?> asClass() {
        return base.asClass();
    }

    @Override
    public Stream<TypeDescriptor> stream() {
        return Stream.concat(base.stream(), params.stream().flatMap(TypeDescriptor::stream));
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof ParamType another && base.equals(another.base) && params.equals(another.params));
    }

    @Override
    public int hashCode() {
        return base.hashCode() * 31 + params.hashCode();
    }

    @Override
    public String toString() {
        return "ParamType(%s%s)".formatted(base, params);
    }
}
