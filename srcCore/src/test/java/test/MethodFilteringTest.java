package test;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import zzzank.probejs.lang.java.clazz.BasicMemberCollector;
import zzzank.probejs.lang.java.clazz.FilteringMemberCollector;
import zzzank.probejs.lang.java.clazz.MethodIndexStore;
import zzzank.probejs.lang.java.clazz.RemappedMethod;

import java.util.List;

/**
 * @see BasicMemberCollector
 * @author ZZZank
 */
public class MethodFilteringTest {

    @Test
    public void test() {
        var memberCollector = new BasicMemberCollector().reTarget(ClazzC.class);

        var methods = memberCollector.methods().toList();
//        for (var method : methods) {
//            System.out.println(method);
//        }

        var names = methods.stream().map(m -> m.name).toList();

        Assertions.assertTrue(names.contains("modifyReturnType"));
        Assertions.assertTrue(names.contains("nonPublicSuper"));
        Assertions.assertTrue(names.contains("implementInterface"));
        Assertions.assertTrue(names.contains("interfaceOnly"));
        Assertions.assertTrue(names.contains("objectOverriddenByGeneric"));

        Assertions.assertFalse(names.contains("generic"));
        Assertions.assertFalse(names.contains("bothInterfaceAndAbstract"));
    }

    @Test
    public void testBatchOverloadFiltering() {
        var methods = new BasicMemberCollector().reTarget(OverloadChild.class).methods().toList();
        var names = methods.stream().map(m -> m.name).toList();

        // child adds an overload, so the whole group (including the inherited overload) must be kept
        Assertions.assertEquals(2, names.stream().filter("partial"::equals).count());
        // every overload is already covered by parent
        Assertions.assertEquals(0, names.stream().filter("allCovered"::equals).count());
        // inherited-only method
        Assertions.assertEquals(0, names.stream().filter("parentOnly"::equals).count());
        // new method
        Assertions.assertEquals(1, names.stream().filter("newOnly"::equals).count());
    }

    @Test
    public void testStaticMethodDoesNotCoverInstanceMethod() throws NoSuchMethodException {
        var parentMethod = new RemappedMethod(StaticParent.class.getMethod("parentMethod"), "foo");
        var childMethod = new RemappedMethod(StaticChild.class.getMethod("childMethod"), "foo");

        var result = FilteringMemberCollector.filterInherited(
            StaticChild.class,
            List.of(childMethod),
            new MethodIndexStore(),
            parent -> {
                Assertions.assertEquals(StaticParent.class, parent);
                return List.of(parentMethod);
            }
        );

        Assertions.assertEquals(List.of(childMethod), result);
    }

    @SuppressWarnings("unused")
    public static class StaticParent {
        public static void parentMethod() {
        }
    }

    @SuppressWarnings("unused")
    public static class StaticChild extends StaticParent {
        public void childMethod() {
        }
    }

    @SuppressWarnings("unused")
    public static class OverloadParent {
        public void partial(String value) {
        }

        public void allCovered(String value) {
        }

        public void parentOnly(String value) {
        }
    }

    @SuppressWarnings("unused")
    public static class OverloadChild extends OverloadParent {
        public void partial(int value) {
        }

        @Override
        public void allCovered(String value) {
            super.allCovered(value);
        }

        public void newOnly() {
        }
    }

    @SuppressWarnings("unused")
    public interface InterfaceA {

        Object generic();

        CharSequence modifyReturnType();

        CharSequence modifyReturnType(String seq1);

        boolean interfaceOnly();

        Boolean implementInterface(boolean bool);

        void bothInterfaceAndAbstract(String... str);
    }

    @SuppressWarnings("unused")
    public static abstract class ClassB<B> {

        public B generic() {
            return null;
        }

        public abstract Object objectOverriddenByGeneric();

        abstract CharSequence nonPublicSuper(CharSequence seq1);

        public abstract CharSequence modifyReturnType(String seq1);

        public abstract Object sameSignature(Number num);

        public abstract void bothInterfaceAndAbstract(String... str);
    }

    public static abstract class ClazzC<C> extends ClassB<String> implements InterfaceA {
        public String modifyReturnType() {
            return null;
        }

        @Override
        public C objectOverriddenByGeneric() {
            return null;
        }

        @Override
        public String modifyReturnType(String seq1) {
            return null;
        }

        @Override
        public Object sameSignature(Number num) {
            return null;
        }

        @Override
        public CharSequence nonPublicSuper(CharSequence seq1) {
            return null;
        }

        @Override
        public Boolean implementInterface(boolean bool) {
            return null;
        }
    }
}
