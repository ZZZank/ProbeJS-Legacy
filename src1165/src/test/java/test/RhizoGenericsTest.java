package test;

import dev.latvian.mods.rhino.annotations.typing.Generics;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import test.impl.FullPathDeclaration;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.BasicMemberCollector;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.code.member.ClassDecl;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.ts.TSParamType;
import zzzank.probejs.plugin.ProbeJSPlugins;

import java.util.List;

public class RhizoGenericsTest {
    @Generics(String.class)
    public List<?> example;

    @Test
    public void test() {
        var classRegistry = new ClassRegistry(new BasicMemberCollector());
        classRegistry.addClass(this.getClass());
        classRegistry.walkClass();

        var transpiler = ProbeJSPlugins.buildTranspiler();
        var dump = transpiler.dump(classRegistry.getFoundClasses());

        var file = dump.get(ClassPath.ofJava(this.getClass()));
        Assertions.assertNotNull(file, "file");

        var decl = (ClassDecl) file.codes.stream()
            .filter(it -> it instanceof ClassDecl)
            .findFirst()
            .orElseThrow();

        var type = decl.fields.stream()
            .filter(it -> "example".equals(it.name))
            .findFirst()
            .orElseThrow()
            .type;

        Assertions.assertInstanceOf(TSParamType.class, type);

        var formatted = type.line(FullPathDeclaration.INSTANCE, BaseType.FormatType.RETURN);
        Assertions.assertEquals("java.util.List<string>", formatted);
    }
}
