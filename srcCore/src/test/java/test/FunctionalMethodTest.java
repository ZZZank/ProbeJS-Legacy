package test;

import lombok.val;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import zzzank.probejs.lang.java.clazz.BasicMemberCollector;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.java.clazz.Clazz;

/**
 * Behaviour of {@link Clazz#getFunctionalMethod()}: the single abstract method of an interface, or
 * {@code null} when the interface is not functional.
 * <p>
 * The result is cached behind a lazily published field, see {@link Clazz#getFunctionalMethod()} for
 * the concurrency reasoning; these tests pin down what the cached value must be.
 */
public class FunctionalMethodTest {

    @Test
    public void singleAbstractMethod() {
        val functional = clazzOf(Single.class).getFunctionalMethod();

        Assertions.assertNotNull(functional);
        Assertions.assertEquals("run", functional.name);
    }

    @Test
    public void multipleAbstractMethods() {
        Assertions.assertNull(clazzOf(Multiple.class).getFunctionalMethod());
    }

    @Test
    public void noAbstractMethod() {
        Assertions.assertNull(clazzOf(None.class).getFunctionalMethod());
    }

    @Test
    public void nonInterface() {
        Assertions.assertNull(clazzOf(Concrete.class).getFunctionalMethod());
    }

    @Test
    public void cachedResultIsStable() {
        val clazz = clazzOf(Single.class);

        Assertions.assertSame(clazz.getFunctionalMethod(), clazz.getFunctionalMethod());
    }

    @Test
    public void cachedNullIsStable() {
        val clazz = clazzOf(Multiple.class);

        Assertions.assertNull(clazz.getFunctionalMethod());
        Assertions.assertNull(clazz.getFunctionalMethod());
    }

    private static Clazz clazzOf(Class<?> type) {
        return new Clazz(type, ClassPath.ofJava(type), new BasicMemberCollector());
    }

    interface Single {
        void run();

        default void runTwice() {
            run();
            run();
        }

        static void create() {
        }
    }

    interface Multiple {
        void run();

        void stop();
    }

    interface None {
        default void run() {
        }
    }

    static class Concrete {
        public void run() {
        }
    }
}
