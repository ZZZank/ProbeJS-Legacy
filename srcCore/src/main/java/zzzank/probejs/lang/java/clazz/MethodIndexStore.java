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
        private final Map<RemappedMethod.Key, List<RemappedMethod>> bySignature;

        MethodIndex(List<RemappedMethod> methods) {
            var index = new HashMap<RemappedMethod.Key, List<RemappedMethod>>();
            for (var method : methods) {
                index.computeIfAbsent(method.getMapKey(), k -> new ArrayList<>()).add(method);
            }
            index.replaceAll((k, v) -> List.copyOf(v));
            this.bySignature = index;
        }

        List<RemappedMethod> findBySignature(RemappedMethod method) {
            return bySignature.getOrDefault(method.getMapKey(), List.of());
        }
    }
}
