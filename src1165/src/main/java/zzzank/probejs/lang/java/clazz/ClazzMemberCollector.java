package zzzank.probejs.lang.java.clazz;

import dev.latvian.mods.rhino.util.HideFromJS;
import zzzank.probejs.lang.java.type.TypeReplacementCollector;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Member;

/**
 * @author ZZZank
 */
public class ClazzMemberCollector extends BasicMemberCollector {

    public ClazzMemberCollector() {
        super();
    }

    protected ClazzMemberCollector(
        Class<?> clazz,
        TypeReplacementCollector typeReplacementCollector,
        MethodIndexStore methodIndexStore
    ) {
        super(clazz, typeReplacementCollector, methodIndexStore);
    }

    @Override
    public ClazzMemberCollector reTarget(Class<?> clazz) {
        return clazz == this.clazz ? this : new ClazzMemberCollector(clazz, typeReplacementCollector, methodIndexStore);
    }

    @Override
    protected <T extends AnnotatedElement & Member> boolean filterMember(T member) {
        return super.filterMember(member) && !member.isAnnotationPresent(HideFromJS.class);
    }
}
