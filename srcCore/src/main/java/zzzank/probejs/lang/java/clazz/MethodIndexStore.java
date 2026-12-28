package zzzank.probejs.lang.java.clazz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/// Per-collector-family cache of [MethodIndex] instances. Instances are shared between collectors created
/// through [MemberCollector#reTarget(Class)], keeping the cache scoped to one dump/collector lifecycle.
public final class MethodIndexStore {
    private final Map<Class<?>, MethodIndex> cache = new ConcurrentHashMap<>();

    MethodIndex get(Class<?> clazz, Function<Class<?>, List<RemappedMethod>> loader) {
        var index = cache.get(clazz);
        if (index != null) {
            return index;
        }
        var loaded = new MethodIndex(loader.apply(clazz));
        var existing = cache.putIfAbsent(clazz, loaded);
        return existing == null ? loaded : existing;
    }

    /// A snapshot of the unfiltered methods of a class: already visibility-filtered and remapped for `clazz`,
    /// but before inherited-method filtering.
    public static final class MethodIndex {
        /// name & param type -> methods with this signature
        private final Map<RemappedMethod.Key, List<RemappedMethod>> bySignature;
        /// name -> number of methods with such name
        private final Map<String, Integer> countByOutputName;

        MethodIndex(List<RemappedMethod> methods) {
            var index = new HashMap<RemappedMethod.Key, List<RemappedMethod>>();
            var counts = new HashMap<String, Integer>();
            for (var method : methods) {
                // Object is never emitted as a TS base class, so its methods cannot cover overrides
                // declared by descendants (e.g. equals/hashCode).
                if (method.method().getDeclaringClass() == Object.class) {
                    continue;
                }
                index.computeIfAbsent(method.getMapKey(), k -> new ArrayList<>()).add(method);
                counts.merge(method.name(), 1, Integer::sum);
            }
            index.replaceAll((k, v) -> List.copyOf(v));
            this.bySignature = index;
            this.countByOutputName = Map.copyOf(counts);
        }

        List<RemappedMethod> findBySignature(RemappedMethod method) {
            return bySignature.getOrDefault(method.getMapKey(), List.of());
        }

        int countByOutputName(String name) {
            return countByOutputName.getOrDefault(name, 0);
        }
    }
}
