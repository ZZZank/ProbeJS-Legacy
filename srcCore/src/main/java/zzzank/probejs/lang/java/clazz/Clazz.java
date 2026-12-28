package zzzank.probejs.lang.java.clazz;

import java.util.function.Supplier;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.ProbeJS;
import zzzank.probejs.lang.java.base.TypeVariableHolder;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.type.TypeAdapter;
import zzzank.probejs.lang.java.type.TypeDescriptor;
import zzzank.probejs.utils.CollectUtils;
import zzzank.probejs.utils.ReflectUtils;

import java.lang.reflect.Modifier;
import java.util.List;

public class Clazz extends TypeVariableHolder {

    public final ClassPath classPath;

    public final List<ConstructorInfo> constructors;
    public final List<FieldInfo> fields;
    public final List<MethodInfo> methods;

    private volatile boolean functionalMethodInitialized = false;
    private MethodInfo functionalMethod = null;

    @Nullable
    public final TypeDescriptor superClass;
    public final List<TypeDescriptor> interfaces;
    public final ClassAttribute attribute;

    public Clazz(Class<?> clazz, ClassPath path, MemberCollector collector) {
        super(ReflectUtils.collectTypeParameters(clazz), clazz.getAnnotations());

        this.classPath = path;

        collector = collector.reTarget(clazz);
        this.constructors = safeGetList(collector::constructors, "constructors", clazz);
        this.methods = safeGetList(collector::methods, "methods", clazz);
        this.fields = safeGetList(collector::fields, "fields", clazz);

        this.superClass = clazz.getSuperclass() == Object.class
            ? null
            : TypeAdapter.getTypeDescription(clazz.getGenericSuperclass());

        this.interfaces = CollectUtils.mapToList(clazz.getGenericInterfaces(), TypeAdapter::getTypeDescription);
        this.attribute = new ClassAttribute(clazz);
    }

    /// Using a supplier instead of raw stream because there are stateful intermediate operations
    private static <T> List<T> safeGetList(Supplier<Stream<T>> stream, String name, Class<?> clazz) {
        try {
            return stream.get().toList();
        } catch (RuntimeException e) {
            ProbeJS.LOGGER.error("Error when reading {} from {}", name, clazz, e);
            return List.of();
        }
    }

    public boolean isInterface() {
        return attribute.type == ClassType.INTERFACE;
    }

    @Override
    public int hashCode() {
        return classPath.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Clazz clazz && classPath.equals(clazz.classPath);
    }

    public Class<?> getOriginal() {
        return attribute.raw;
    }

    /// @see FunctionalInterface
    public MethodInfo getFunctionalMethod() {
        if (attribute.type != ClassType.INTERFACE) {
            return null;
        }

        if (!functionalMethodInitialized) {
            MethodInfo found = null;
            for (var method : methods) {
                var attributes = method.attributes;
                if (!attributes.isAbstract || attributes.isStatic || attributes.declaringClass == Object.class) {
                    continue;
                }

                if (found == null) {
                    found = method;
                } else {
                    found = null;
                    break;
                }
            }
            functionalMethod = found;
            functionalMethodInitialized = true;
        }
        return functionalMethod;
    }

    @Override
    public String toString() {
        return String.format("Clazz(%s)", this.attribute.raw);
    }

    public enum ClassType {
        INTERFACE,
        ENUM,
        RECORD,
        CLASS
    }

    public static class ClassAttribute {

        public final ClassType type;
        public final int modifiers;
        public final Class<?> raw;

        public ClassAttribute(Class<?> clazz) {
            if (clazz.isInterface()) {
                this.type = ClassType.INTERFACE;
            } else if (clazz.isEnum()) {
                this.type = ClassType.ENUM;
            } else if (clazz.isRecord()) {
                this.type = ClassType.RECORD;
            } else {
                this.type = ClassType.CLASS;
            }

            modifiers = clazz.getModifiers();
            this.raw = clazz;
        }

        public boolean isAbstract() {
            return Modifier.isAbstract(modifiers);
        }
    }
}
