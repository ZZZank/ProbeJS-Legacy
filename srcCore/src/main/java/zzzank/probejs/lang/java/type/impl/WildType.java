package zzzank.probejs.lang.java.type.impl;

import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.java.type.TypeAdapter;
import zzzank.probejs.lang.java.type.TypeDescriptor;

import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

public final class WildType extends TypeDescriptor.MaybeConsolidatable {
    public static final WildType NO_BOUND = new WildType(null);

    @Nullable
    public final TypeDescriptor bound;

    public WildType(WildcardType wildcardType, boolean checkBounds) {
        bound = TypeAdapter.getTypeDescription(extractBound(wildcardType), checkBounds);
    }

    private WildType(@Nullable TypeDescriptor bound) {
        this.bound = bound;
    }

    @Override
    public Stream<TypeDescriptor> stream() {
        return bound != null ? Stream.of(bound) : Stream.empty();
    }

    @Override
    public Class<?> asClass() {
        return bound == null ? Object.class : bound.asClass();
    }

    @Override
    public boolean canConsolidate() {
        return bound != null && bound.canConsolidate();
    }

    @Override
    protected TypeDescriptor consolidateImpl(Function<VariableType, TypeDescriptor> mapping) {
        if (bound == null) {
            return this;
        }
        var consolidated = bound.consolidate(mapping);
        if (consolidated == bound) {
            return this;
        }
        return new WildType(consolidated);
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof WildType another && Objects.equals(bound, another.bound));
    }

    @Override
    public int hashCode() {
        return bound == null ? 0 : bound.hashCode();
    }

    @Override
    public String toString() {
        return "WildType{bound=%s}".formatted(bound);
    }

    private static Type extractBound(WildcardType wildcardType) {
        // upper
        var bounds = wildcardType.getUpperBounds();
        if (bounds[0] != Object.class) {
            return bounds[0];
        }

        // lower
        bounds = wildcardType.getLowerBounds();
        if (bounds.length > 0) {
            return bounds[0];
        }

        // fallback
        return null;
    }
}
