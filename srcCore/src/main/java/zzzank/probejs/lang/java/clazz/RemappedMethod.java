package zzzank.probejs.lang.java.clazz;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/// @param name remapped name
public record RemappedMethod(Method method, String name) {

    public Key getMapKey() {
        return new Key(this.name, Arrays.asList(this.method.getParameterTypes()));
    }

    public record Key(String name, List<Class<?>> paramClasses) {
    }
}
