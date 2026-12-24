package test;

import org.junit.jupiter.api.Test;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.BasicMemberCollector;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.java.type.TypeAdapter;
import zzzank.probejs.lang.java.type.impl.ClassType;
import zzzank.probejs.lang.java.type.impl.ParamType;
import zzzank.probejs.lang.transpiler.Transpiler;
import zzzank.probejs.lang.transpiler.TypeConverter;
import zzzank.probejs.lang.typescript.code.member.ClassDecl;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.lang.typescript.code.type.ts.TSVariableType;
import zzzank.probejs.utils.ReflectUtils;

import java.lang.reflect.TypeVariable;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @author ZZZank
 */
public class InnerClassTypeParametersTest {

    static class Outer<T> {
        public class Inner<T2> implements Iterator<T2> {
            public T get() {
                return null;
            }

            @Override
            public boolean hasNext() {
                return false;
            }

            @Override
            public T2 next() {
                return null;
            }
        }

        public Outer<Integer>.Inner<String> field;
    }

    static class ShadowOuter<T> {
        public class ShadowInner<T> {
            public T get() {
                return null;
            }
        }

        public ShadowOuter<Integer>.ShadowInner<String> field;
    }

    static class LevelOuter<A> {
        public class LevelMid<B> {
            public class LevelDeep<C> {
                public A getA() {
                    return null;
                }

                public B getB() {
                    return null;
                }

                public C getC() {
                    return null;
                }
            }
        }

        public LevelOuter<Integer>.LevelMid<String>.LevelDeep<Long> field;
    }

    static class StaticOuter<T> {
        public static class StaticMid<U> {
            public class Deep<V> {
                public U getU() {
                    return null;
                }

                public V getV() {
                    return null;
                }
            }
        }

        public StaticMid<String>.Deep<Integer> field;
    }

    private static List<String> parameterNames(Class<?> clazz) {
        return ReflectUtils.collectTypeParameters(clazz)
            .stream()
            .map(TypeVariable::getName)
            .toList();
    }

    private static ParamType readParamType(Class<?> owner, String fieldName) throws NoSuchFieldException {
        var field = owner.getDeclaredField(fieldName);
        var descriptor = TypeAdapter.getTypeDescription(field.getGenericType());
        return assertInstanceOf(ParamType.class, descriptor);
    }

    @Test
    public void collectTypeParameters() {
        assertEquals(List.of("T2", "T"), parameterNames(Outer.Inner.class));
        // Inner.T shadows Outer.T, so Outer.T should not be collected
        assertEquals(List.of("T"), parameterNames(ShadowOuter.ShadowInner.class));
        assertEquals(List.of("C", "B", "A"), parameterNames(LevelOuter.LevelMid.LevelDeep.class));
        // StaticMid is a static member, so StaticOuter.T is not captured
        assertEquals(List.of("V", "U"), parameterNames(StaticOuter.StaticMid.Deep.class));
    }

    @Test
    public void paramTypeIncludesOwnerArguments() throws Exception {
        var innerField = readParamType(Outer.class, "field");
        assertEquals(
            List.of(new ClassType(String.class), new ClassType(Integer.class)),
            innerField.params
        );

        // shadowed ShadowOuter.T is skipped
        var shadowField = readParamType(ShadowOuter.class, "field");
        assertEquals(List.of(new ClassType(String.class)), shadowField.params);

        var deepField = readParamType(LevelOuter.class, "field");
        assertEquals(
            List.of(new ClassType(Long.class), new ClassType(String.class), new ClassType(Integer.class)),
            deepField.params
        );

        var staticDeepField = readParamType(StaticOuter.class, "field");
        assertEquals(
            List.of(new ClassType(Integer.class), new ClassType(String.class)),
            staticDeepField.params
        );
    }

    @Test
    public void transpileInnerClass() {
        var classRegistry = new ClassRegistry(new BasicMemberCollector());
        classRegistry.addClass(Outer.Inner.class);
        classRegistry.walkClass();

        var transpiler = new Transpiler(new TypeConverter());
        var files = transpiler.dump(classRegistry.getFoundClasses());
        var file = files.get(ClassPath.ofJava(Outer.Inner.class));

        var classDecl = file.findCode(ClassDecl.class).orElseThrow();
        assertEquals(
            List.of(
                // inner variable before outer
                Types.genericAndDefault("T2", Types.ANY),
                Types.genericAndDefault("T", Types.ANY)
            ), classDecl.variableTypes
        );

        var lines = file.format();
        assertTrue(
            lines.stream().anyMatch(line -> line.contains(
                "class $InnerClassTypeParametersTest$Outer$Inner<T2 = any, T = any>")),
            () -> String.join("\n", lines)
        );
        assertTrue(lines.stream().anyMatch(line -> line.contains("\"get\"(): T")));
    }

    @Test
    public void transpileShadowedInnerClass() {
        var classRegistry = new ClassRegistry(new BasicMemberCollector());
        classRegistry.addClass(ShadowOuter.ShadowInner.class);
        classRegistry.walkClass();

        var transpiler = new Transpiler(new TypeConverter());
        var files = transpiler.dump(classRegistry.getFoundClasses());
        var file = files.get(ClassPath.ofJava(ShadowOuter.ShadowInner.class));

        var classDecl = file.findCode(ClassDecl.class).orElseThrow();
        assertEquals(List.of(new TSVariableType("T", Types.ANY, Types.ANY)), classDecl.variableTypes);

        var lines = file.format();
        assertTrue(lines.stream().anyMatch(line -> line.contains(
            "class $InnerClassTypeParametersTest$ShadowOuter$ShadowInner<T = any> {")));
        assertTrue(lines.stream().anyMatch(line -> line.contains("\"get\"(): T")));
    }
}
