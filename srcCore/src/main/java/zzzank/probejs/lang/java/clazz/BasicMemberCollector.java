package zzzank.probejs.lang.java.clazz;

import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.remap.RemapperBridge;
import zzzank.probejs.lang.java.type.TypeReplacementCollector;
import zzzank.probejs.utils.ReflectUtils;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Member;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * @author ZZZank
 */
public class BasicMemberCollector extends FilteringMemberCollector {
    protected final Set<String> names = new HashSet<>();

    public BasicMemberCollector() {
        super(Object.class, new TypeReplacementCollector(), new MethodIndexStore());
    }

    protected BasicMemberCollector(
        Class<?> clazz,
        TypeReplacementCollector typeReplacementCollector,
        MethodIndexStore methodIndexStore
    ) {
        super(clazz, typeReplacementCollector, methodIndexStore);
    }

    /// overrides should also call original method to apply default filtering
    protected <T extends AnnotatedElement & Member> boolean filterMember(T member) {
        return !member.isSynthetic();
    }

    @Override
    protected Stream<RemappedMethod> allAccessibleMethods(Class<?> target) {
        var collector = reTarget(target);
        return Arrays.stream(ReflectUtils.methodsSafe(target))
            .mapMulti((method, down) -> {
                if (collector.filterMember(method)) {
                    var name = RemapperBridge.remapMethod(target, method);
                    collector.names.add(name);
                    down.accept(new RemappedMethod(method, name));
                }
            });
    }

    @Override
    public Stream<MethodInfo> methods() {
        return super.methods().sorted(MethodInfo.commonComparator());
    }

    @Override
    public BasicMemberCollector reTarget(Class<?> clazz) {
        return clazz == this.clazz ? this : new BasicMemberCollector(clazz, typeReplacementCollector, methodIndexStore);
    }

    @Override
    public Stream<ConstructorInfo> constructors() {
        return Arrays.stream(ReflectUtils.constructorsSafe(clazz))
            .filter(this::filterMember)
            .map(ConstructorInfo::new);
    }

    @Override
    public Stream<FieldInfo> fields() {
        // those not declared by it will be inherited from super
        return Arrays.stream(ReflectUtils.declaredFieldsSafe(clazz))
            .filter(f -> Modifier.isPublic(f.getModifiers()))
            .filter(f -> !names.contains(RemapperBridge.remapField(clazz, f)))
            .filter(this::filterMember)
            .map(f -> new FieldInfo(f, RemapperBridge.remapField(clazz, f)))
            .sorted(FieldInfo.commonComparator());
    }
}
