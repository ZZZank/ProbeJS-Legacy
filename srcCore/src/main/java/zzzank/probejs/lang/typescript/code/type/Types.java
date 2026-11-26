package zzzank.probejs.lang.typescript.code.type;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.Declaration;
import zzzank.probejs.lang.typescript.code.type.js.*;
import zzzank.probejs.lang.typescript.code.type.ts.*;
import zzzank.probejs.lang.typescript.code.type.utility.ContextShield;
import zzzank.probejs.lang.typescript.code.type.utility.CustomType;
import zzzank.probejs.lang.typescript.code.type.utility.ImportShield;
import zzzank.probejs.lang.typescript.code.type.utility.WithFormatType;
import zzzank.probejs.lang.typescript.refer.ImportInfos;
import zzzank.probejs.utils.JsonUtils;
import zzzank.probejs.utils.NameUtils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

public interface Types {
    JSPrimitiveType ANY = primitive("any");
    JSPrimitiveType BOOLEAN = primitive("boolean");
    JSPrimitiveType NUMBER = primitive("number");
    JSPrimitiveType STRING = primitive("string");
    JSPrimitiveType NEVER = primitive("never");
    JSPrimitiveType UNKNOWN = primitive("unknown");
    JSPrimitiveType VOID = primitive("void");
    JSPrimitiveType THIS = primitive("this");
    JSPrimitiveType OBJECT = primitive("object");
    JSPrimitiveType NULL = primitive("null");
    JSPrimitiveType UNDEFINED = primitive("undefined");
    JSTupleType EMPTY_ARRAY = Types.tuple().build();
    JSObjectType EMPTY_OBJECT = Types.object().build();

    static JSPrimitiveType literal(String content) {
        return primitive(JsonUtils.STRING_TYPE_ADAPTER.toJson(content));
    }

    static JSPrimitiveType literal(Number content) {
        return primitive(JsonUtils.NUMBER_TYPE_ADAPTER.toJson(content));
    }

    static JSPrimitiveType literal(Boolean content) {
        return primitive(content.toString());
    }

    static JSPrimitiveType literal(Character content) {
        return primitive(JsonUtils.CHAR_TYPE_ADAPTER.toJson(content));
    }

    /**
     * Returns a type that will be as-is in the TypeScript to represent
     * keywords/types not covered, e.g. InstanceType.
     */
    static JSPrimitiveType primitive(String type) {
        return new JSPrimitiveType(type);
    }

    static JSTupleType.Builder tuple() {
        return new JSTupleType.Builder();
    }

    static TSArrayType array(BaseType base) {
        return new TSArrayType(base);
    }

    static BaseType and(BaseType... types) {
        return and(Arrays.asList(types));
    }

    static BaseType and(Collection<? extends BaseType> types) {
        if (types.isEmpty()) {
            return ANY;
        } else if (types.size() == 1) {
            return types.iterator().next();
        }
        return new JSJoinedType.Intersection(types);
    }

    static BaseType or(BaseType... types) {
        return or(Arrays.asList(types));
    }

    static BaseType or(Collection<? extends BaseType> types) {
        if (types.isEmpty()) {
            return NEVER;
        } else if (types.size() == 1) {
            return types.iterator().next();
        }
        return new JSJoinedType.Union(types);
    }

    static BaseType orEnumLike(Collection<?> objects, boolean lowerCase) {
        return orEnumLike(objects.stream(), lowerCase);
    }

    static BaseType orEnumLike(Stream<?> objects, boolean lowerCase) {
        var stream = objects.map(Object::toString);
        if (lowerCase) {
            stream = stream.map(NameUtils.LOWER_CASE);
        }
        return or(stream.map(Types::literal).toList());
    }

    static JSJoinedType join(CharSequence delimiter, BaseType... types) {
        return join(delimiter, Arrays.asList(types));
    }

    static JSJoinedType join(CharSequence delimiter, Collection<? extends BaseType> types) {
        return join(delimiter, "", "", types);
    }

    static JSJoinedType join(CharSequence delimiter, CharSequence prefix, CharSequence suffix, BaseType... types) {
        return join(delimiter, prefix, suffix, Arrays.asList(types));
    }

    static JSJoinedType join(
        @NotNull CharSequence delimiter,
        @NotNull CharSequence prefix,
        @NotNull CharSequence suffix,
        @NotNull Collection<? extends BaseType> types
    ) {
        return new JSJoinedType.Custom(Objects.requireNonNull(types), delimiter, prefix, suffix);
    }

    static TSParamType parameterized(BaseType base, BaseType... params) {
        return parameterized(base, Arrays.asList(params));
    }

    static TSParamType parameterized(BaseType base, Collection<? extends BaseType> params) {
        if (base instanceof TSParamType paramType) {
            base = paramType.baseType;
        }
        return new TSParamType(base, params);
    }

    static TSVariableType generic(String symbol) {
        return generic(symbol, null);
    }

    static TSVariableType generic(String symbol, BaseType extendOn) {
        return generic(symbol, extendOn, null);
    }

    static TSVariableType genericAndDefault(String symbol, BaseType extendAndDefault) {
        return generic(symbol, extendAndDefault, extendAndDefault);
    }

    static TSVariableType generic(String symbol, @Nullable BaseType extendOn, @Nullable BaseType defaultTo) {
        return new TSVariableType(symbol, extendOn, defaultTo);
    }

    /// Note: By default {@link zzzank.probejs.lang.transpiler.ClassTranspiler} will give type variables on class a default value, so there's usually no need of handling generic param fallback manually
    static TSClassType type(Class<?> clazz) {
        return type(ClassPath.ofJava(clazz));
    }

    static TSClassType type(ClassPath classPath) {
        return new TSClassType(classPath);
    }

    static JSTypeOfType typeOf(Class<?> clazz) {
        return typeOf(ClassPath.ofJava(clazz));
    }

    static JSTypeOfType typeOf(ClassPath classPath) {
        return typeOf(type(classPath));
    }

    static JSTypeOfType typeOf(BaseType classType) {
        return new JSTypeOfType(classType);
    }

    static ContextShield contextShield(BaseType type, BaseType.FormatType formatType) {
        if (type instanceof ContextShield contextShield) {
            type = contextShield.inner;
        }
        return new ContextShield(type, formatType);
    }

    static CustomType custom(
        BiFunction<Declaration, BaseType.FormatType, String> formatter,
        Function<BaseType.FormatType, ImportInfos> imports
    ) {
        return new CustomType(formatter, imports);
    }

    static CustomType custom(
        BiFunction<Declaration, BaseType.FormatType, String> formatter
    ) {
        return custom(formatter, (t) -> ImportInfos.of());
    }

    static ImportShield importShield(BaseType type, ImportInfos imports) {
        if (type instanceof ImportShield shield) {
            type = shield.inner;
        }
        return new ImportShield(type, imports);
    }

    static JSLambdaType.Builder lambda() {
        return new JSLambdaType.Builder();
    }

    static JSObjectType.Builder object() {
        return new JSObjectType.Builder();
    }

    static JSObjectType.Builder object(Map<? extends CharSequence, ? extends BaseType> properties) {
        var builder = new JSObjectType.Builder();
        for (var entry : properties.entrySet()) {
            builder.member(entry.getKey().toString(), entry.getValue());
        }
        return builder;
    }

    static TSOptionalType optional(BaseType type) {
        return new TSOptionalType(type);
    }

    static WithFormatType format(String format, BaseType... types) {
        return new WithFormatType(format, types);
    }

    static WithFormatType withComment(BaseType type, String comment) {
        return format("%s /* %s */", type, Types.primitive(comment));
    }

    static TSTernaryType ternary(String symbol, BaseType extend, BaseType ifTrue, BaseType ifFalse) {
        return new TSTernaryType(symbol, extend, ifTrue, ifFalse);
    }

    static TSKeyofType keyof(BaseType inner) {
        return new TSKeyofType(inner);
    }
}
