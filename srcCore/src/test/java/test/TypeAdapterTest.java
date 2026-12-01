package test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import zzzank.probejs.lang.java.type.TypeAdapter;
import zzzank.probejs.lang.java.type.TypeDescriptor;
import zzzank.probejs.lang.java.type.impl.*;

import java.lang.reflect.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

public class TypeAdapterTest {

    @ParameterizedTest
    @MethodSource("provideArgs")
    public void test(Type type, Class<?> erasedType, TypeDescriptor expected) {
        var descriptor = TypeAdapter.getTypeDescription(type);

        assertEquals(expected, descriptor);
        assertEquals(expected.asClass(), descriptor.asClass());
        assertEquals(erasedType, descriptor.asClass());
        assertInstanceOf(expected.getClass(), descriptor);

        if (expected instanceof ClassType classType) {
            assertEquals(classType.clazz, ((ClassType) descriptor).clazz);
        } else if (expected instanceof ArrayType arrayType) {
            assertEquals(arrayType.component, ((ArrayType) descriptor).component);
        } else if (expected instanceof ParamType paramType) {
            assertEquals(paramType.base, ((ParamType) descriptor).base);
            assertEquals(paramType.params, ((ParamType) descriptor).params);
        } else if (expected instanceof VariableType variableType) {
            assertEquals(variableType.getSymbol(), ((VariableType) descriptor).getSymbol());
            assertEquals(variableType.getDescriptors(), ((VariableType) descriptor).getDescriptors());
        } else if (expected instanceof WildType wildType) {
            assertEquals(wildType.bound, ((WildType) descriptor).bound);
        }
    }

    static Stream<Arguments> provideArgs() {
        return Arrays.stream(TestObject.class.getDeclaredMethods())
            .filter(it -> Modifier.isStatic(it.getModifiers()))
            .map(it -> {
                var parameterType = it.getParameterTypes()[0];
                try {
                    return Arguments.argumentSet(
                        it.getName(),
                        it.getGenericParameterTypes()[0], // Type
                        it.getParameterTypes()[0], // Class
                        // `0` for any primitive since `int` is the only primitive type currently
                        it.invoke(null, parameterType.isPrimitive() ? 0 : null) // TypeDescriptor
                    );
                } catch (IllegalAccessException | InvocationTargetException e) {
                    throw new RuntimeException(e);
                }
            });
    }

    private static Method methodOf(String name) {
        for (Method method : TestObject.class.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return method;
            }
        }
        throw new IllegalStateException("no such method in TestObject: " + name);
    }

    /// Obtains the type variable declared by the given `TestObject` method.
    ///
    /// `TypeVariable` is `equals()`/`hashCode()`-comparable across different `Method` instances, so the
    /// descriptor built from it here is comparable with the one produced by [TypeAdapter].
    private static TypeVariable<?> typeVariableOf(String methodName) {
        return methodOf(methodName).getTypeParameters()[0];
    }

    /// Obtains the first type argument of the given `TestObject` method's first parameter, which is expected
    /// to be a wildcard.
    private static WildcardType wildcardOf(String methodName) {
        var parameterized = (ParameterizedType) methodOf(methodName).getGenericParameterTypes()[0];
        return (WildcardType) parameterized.getActualTypeArguments()[0];
    }

    @SuppressWarnings("unused")
    static class TestObject {
        public static TypeDescriptor basicClass(String ignored) {
            return new ClassType(String.class);
        }

        public static TypeDescriptor primitiveClass(int ignored) {
            return new ClassType(int.class);
        }

        public static TypeDescriptor arrayClass(int[] ignored) {
            return new ArrayType(new ClassType(int.class));
        }

        public static TypeDescriptor objectArrayClass(String[] ignored) {
            return new ArrayType(new ClassType(String.class));
        }

        public static TypeDescriptor multiDimArrayClass(int[][] ignored) {
            return new ArrayType(new ArrayType(new ClassType(int.class)));
        }

        public static TypeDescriptor parameterized(List<String> ignored) {
            return new ParamType(new ClassType(List.class), List.of(new ClassType(String.class)));
        }

        public static TypeDescriptor nestedParameterized(Map<String, List<Integer>> ignored) {
            return new ParamType(new ClassType(Map.class), List.of(
                new ClassType(String.class),
                new ParamType(new ClassType(List.class), List.of(new ClassType(Integer.class)))
            ));
        }

        public static TypeDescriptor paramTypeWithWildcard(List<? extends CharSequence> ignored) {
            return new ParamType(new ClassType(List.class), List.of(
                new WildType(wildcardOf("paramTypeWithWildcard"), true)
            ));
        }

        public static TypeDescriptor paramTypeWithLowerBoundedWildcard(List<? super Integer> ignored) {
            return new ParamType(new ClassType(List.class), List.of(
                new WildType(wildcardOf("paramTypeWithLowerBoundedWildcard"), true)
            ));
        }

        public static TypeDescriptor paramTypeWithUnboundedWildcard(List<?> ignored) {
            return new ParamType(new ClassType(List.class), List.of(WildType.NO_BOUND));
        }

        public static <T> TypeDescriptor genericArray(T[] ignored) {
            return new ArrayType(new VariableType(typeVariableOf("genericArray")));
        }

        public static <T> TypeDescriptor genericArrayOfParameterized(List<String>[] ignored) {
            return new ArrayType(new ParamType(new ClassType(List.class), List.of(new ClassType(String.class))));
        }

        public static <T extends Number> TypeDescriptor variableUpperBounded(T ignored) {
            return new VariableType(typeVariableOf("variableUpperBounded"));
        }

        public static <T> TypeDescriptor variableUnbounded(T ignored) {
            return new VariableType(typeVariableOf("variableUnbounded"));
        }

        public static <T extends Number & Comparable<T>> TypeDescriptor variableMultiBounded(T ignored) {
            return new VariableType(typeVariableOf("variableMultiBounded"));
        }
    }
}
