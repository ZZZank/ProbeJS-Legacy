package zzzank.probejs.lang.java.clazz;

import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.type.TypeDescriptor;
import zzzank.probejs.lang.java.type.TypeReplacementCollector;
import zzzank.probejs.lang.java.type.impl.VariableType;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

/// @see #filterInherited(Class, List, MethodIndexStore, Function)
public abstract class FilteringMemberCollector implements MemberCollector {
    protected final Class<?> clazz;
    protected final TypeReplacementCollector typeReplacementCollector;
    protected final Map<VariableType, TypeDescriptor> typeReplacement;
    protected final MethodIndexStore methodIndexStore;

    protected FilteringMemberCollector(
        Class<?> clazz,
        TypeReplacementCollector typeReplacementCollector,
        MethodIndexStore methodIndexStore
    ) {
        this.clazz = clazz;
        this.typeReplacementCollector = typeReplacementCollector;
        this.typeReplacement = typeReplacementCollector.getTypeReplacement(clazz);
        this.methodIndexStore = methodIndexStore;
    }

    /// all accessible methods of this class, without filtering
    ///
    /// @param target Target class, NOT always the same as [#clazz]
    protected abstract Stream<RemappedMethod> allAccessibleMethods(Class<?> target);

    @Override
    public Stream<MethodInfo> methods() {
        return filterInherited(
            clazz,
            allAccessibleMethods(clazz).toList(),
            this.methodIndexStore,
            c -> this.allAccessibleMethods(c).toList()
        )
            .stream()
            .map(method -> new MethodInfo(method.method(), method.name(), typeReplacement));
    }

    @Override
    public Class<?> currentTarget() {
        return clazz;
    }

    /// Filter inherited methods in batches grouped by TypeScript-visible method name.
    ///
    /// A method group is dropped only when every method in the group is already covered by the direct
    /// superclass; otherwise the whole group is kept so overloaded methods are not partially shadowed in TS.
    public static List<RemappedMethod> filterInherited(
        Class<?> clazz,
        List<RemappedMethod> methods,
        MethodIndexStore store,
        Function<Class<?>, List<RemappedMethod>> loader
    ) {
        if (methods.isEmpty() || clazz.isInterface()) {
            return methods;
        }
        var parent = clazz.getSuperclass();
        if (parent == null) {
            return methods;
        }

        var parentIndex = store.get(parent, loader);
        var groups = new LinkedHashMap<String, List<RemappedMethod>>();
        for (var raw : methods) {
            // Object methods are not inherited in TS (classes extending Object have no extends clause),
            // so drop them here instead of treating them as inherited members.
            if (raw.method().getDeclaringClass() == Object.class) {
                continue;
            }
            groups.computeIfAbsent(raw.name(), k -> new ArrayList<>()).add(raw);
        }

        var result = new ArrayList<RemappedMethod>(methods.size());
        for (var group : groups.values()) {
            if (
                group.size() != parentIndex.countByOutputName(group.getFirst().name())
                || !group.stream().allMatch(method -> isCoveredByParent(clazz, method, parentIndex))
            ) {
                result.addAll(group);
            }
        }
        return result;
    }

    private static boolean isCoveredByParent(Class<?> clazz, RemappedMethod raw, MethodIndexStore.MethodIndex parentIndex) {
        var method = raw.method();
        if (method.getDeclaringClass().isInterface()) {
            return false;
        }
        if (method.getDeclaringClass() != clazz) {
            // inherited non-interface method; old filterInherited always removes it
            return true;
        }

        var parentMethod = selectParentMethod(
            parentIndex.findBySignature(raw),
            raw.name(),
            Modifier.isStatic(method.getModifiers())
        );
        if (parentMethod == null
            || parentMethod.getDeclaringClass().isInterface()
            || parentMethod.getDeclaringClass() == Object.class) {
            return false;
        }
        // More concrete return types are allowed to stay in the child class
        return Objects.equals(method.getGenericReturnType(), parentMethod.getGenericReturnType());
    }

    private static Method selectParentMethod(List<RemappedMethod> candidates, String name, boolean isStatic) {
        Method selected = null;
        for (var candidate : candidates) {
            if (!candidate.name().equals(name)
                || Modifier.isStatic(candidate.method().getModifiers()) != isStatic) {
                continue;
            }
            var method = candidate.method();
            if (selected == null || preferParentMethod(method, selected)) {
                selected = method;
            }
        }
        return selected;
    }

    private static boolean preferParentMethod(Method candidate, Method current) {
        var candidateDeclaring = candidate.getDeclaringClass();
        var currentDeclaring = current.getDeclaringClass();
        if (candidateDeclaring.isInterface() != currentDeclaring.isInterface()) {
            return !candidateDeclaring.isInterface();
        }
        return currentDeclaring != candidateDeclaring
            && currentDeclaring.isAssignableFrom(candidateDeclaring);
    }
}
