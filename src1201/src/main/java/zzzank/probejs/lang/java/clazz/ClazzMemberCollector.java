package zzzank.probejs.lang.java.clazz;

import dev.latvian.mods.kubejs.KubeJS;
import dev.latvian.mods.rhino.JavaMembers;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.type.TypeReplacementCollector;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Member;
import java.util.stream.Stream;

public class ClazzMemberCollector extends FilteringMemberCollector {
    private final JavaMembers members;

    public ClazzMemberCollector() {
        this(Object.class, new TypeReplacementCollector(), new MethodIndexStore());
    }

    protected ClazzMemberCollector(
        Class<?> clazz,
        TypeReplacementCollector typeReplacementCollector,
        MethodIndexStore methodIndexStore
    ) {
        super(clazz, typeReplacementCollector, methodIndexStore);
        this.members = lookupMembers(clazz);
    }

    private static JavaMembers lookupMembers(Class<?> clazz) {
        var scriptManager = KubeJS.getStartupScriptManager();
        return JavaMembers.lookupClass(
            scriptManager.context,
            scriptManager.topLevelScope,
            clazz,
            clazz,
            false
        );
    }

    @Override
    protected Stream<RemappedMethod> allAccessibleMethods(Class<?> target) {
        var collector = reTarget(target);
        return collector.members
            .getAccessibleMethods(KubeJS.getStartupScriptManager().context, false)
            .stream()
            .filter(info -> filterMember(info.method))
            .map(info -> new RemappedMethod(info.method, info.name));
    }

    @Override
    public Stream<MethodInfo> methods() {
        return super.methods().sorted(MethodInfo.commonComparator());
    }

    @Override
    public ClazzMemberCollector reTarget(Class<?> clazz) {
        return clazz == this.clazz ? this : new ClazzMemberCollector(clazz, typeReplacementCollector, methodIndexStore);
    }

    @Override
    public Stream<ConstructorInfo> constructors() {
        return members.getAccessibleConstructors()
            .stream()
            .filter(ClazzMemberCollector::filterMember)
            .map(ConstructorInfo::new);
    }

    @Override
    public Stream<FieldInfo> fields() {
        return members.getAccessibleFields(KubeJS.getStartupScriptManager().context, false)
            .stream()
            // those not declared by it will be inherited from super
            .filter(info -> info.field.getDeclaringClass() == this.clazz && filterMember(info.field))
            .map(info -> new FieldInfo(info.field, info.name))
            .sorted(FieldInfo.commonComparator());
    }

    private static <T extends Member & AnnotatedElement> boolean filterMember(T member) {
        return !member.isSynthetic();
    }
}
