package zzzank.probejs.utils;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/// Assertion helpers
public interface Asser {
    /// assert a condition to be `true`
    ///
    /// @throws AssertionError if the condition is `false`
    static void t(boolean condition, String errorMessage) {
        if (!condition) {
            throw new AssertionError(errorMessage);
        }
    }

    /// assert a condition to be `false`
    ///
    /// @throws AssertionError if the condition is `true`
    static void f(boolean condition, String errorMessage) {
        if (condition) {
            throw new AssertionError(errorMessage);
        }
    }

    /// `<name> == null`
    static String nullMessage(String name) {
        return name + " == null";
    }

    /// assert a value to not be null
    ///
    /// @throws AssertionError if the value is `null`
    @NotNull
    static <T> T tNotNull(@Nullable T value, String name) {
        if (value == null) {
            throw new NullPointerException(nullMessage(name));
        }
        return value;
    }

    /// assert a collection, and all its elements, to not be null
    ///
    /// @throws AssertionError if the collection or any element in it is `null`
    @NotNull
    static <T extends Iterable<?>> T tNotNullAll(@Nullable T collection, String name) {
        var notNull = tNotNull(collection, name);
        var elementName = "element in " + name;
        for (var o : collection) {
            tNotNull(o, elementName);
        }
        return notNull;
    }

    /// assert an array, and all its elements, to not be null
    ///
    /// @throws AssertionError if the array or any element in it is `null`
    @NotNull
    static <T> T[] tNotNullAll(T[] collection, String name) {
        tNotNull(collection, name);
        val elementName = "element in " + name;
        for (val o : collection) {
            tNotNull(o, elementName);
        }
        return collection;
    }
}
