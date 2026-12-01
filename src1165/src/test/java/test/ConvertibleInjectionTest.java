package test;

import com.google.common.collect.ArrayListMultimap;
import lombok.val;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.java.clazz.ClazzMemberCollector;
import zzzank.probejs.lang.typescript.RequestAwareFiles;
import zzzank.probejs.lang.typescript.TypeScriptFile;
import zzzank.probejs.lang.typescript.code.member.TypeDecl;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.plugin.ProbeJSPlugins;
import zzzank.probejs.util.BuiltinDocHelper;

import java.util.List;
import java.util.Map;

/**
 * A file can be requested into a script dump by a plugin that assigns no convertible type, and it
 * must still receive its `type $X_ = ...` declaration: the shared dump excludes every requested
 * file, so it cannot inject that declaration as a fallback.
 * <p>
 * Conversely, a class carrying a convertible type must be requested by the dump that records it,
 * so that the shared dump cannot replace its declaration with a plain one.
 */
public class ConvertibleInjectionTest {

    static {
        InitFMLPathsTest.init();
    }

    private static final ClassPath TARGET_PATH = ClassPath.ofJava(Target.class);
    private static final String TARGET_DECL = "export type $Target_";

    @Test
    public void requestedFileWithoutConvertibleStillGetsDeclaration() {
        val files = dumpOfTarget();

        BuiltinDocHelper.injectConvertibleTypeDecls(List.of(files.get(TARGET_PATH)), Map.of());

        Assertions.assertEquals("export type $Target_ = $Target;", declarationOf(files));
    }

    @Test
    public void assignedConvertibleIsIncluded() {
        val files = dumpOfTarget();

        BuiltinDocHelper.injectConvertibleTypeDecls(
            List.of(files.get(TARGET_PATH)),
            convertiblesOf(TARGET_PATH).asMap()
        );

        Assertions.assertEquals("export type $Target_ = ($Target | string);", declarationOf(files));
    }

    @Test
    public void fileThatIsNotGivenIsLeftAlone() {
        val files = dumpOfTarget();

        BuiltinDocHelper.injectConvertibleTypeDecls(List.of(), Map.of());

        Assertions.assertNull(declarationOf(files));
    }

    @Test
    public void requestConvertiblesRequestsRecordedClass() {
        val aware = new RequestAwareFiles(dumpOfTarget(), null);

        for (var path : convertiblesOf(TARGET_PATH).keySet()) {
            aware.markRequested(path);
        }

        Assertions.assertTrue(aware.isRequested(TARGET_PATH));
    }

    @Test
    public void requestConvertiblesSkipsAbsentClass() {
        val aware = new RequestAwareFiles(dumpOfTarget(), null);
        val absent = ClassPath.ofArtificial("absent.Test");

        for (var path : convertiblesOf(absent).keySet()) {
            aware.markRequested(path);
        }

        Assertions.assertFalse(aware.isRequested(absent));
    }

    private static ArrayListMultimap<ClassPath, TypeDecl> convertiblesOf(ClassPath path) {
        val convertibles = ArrayListMultimap.<ClassPath, TypeDecl>create();
        convertibles.put(path, new TypeDecl(null, Types.STRING));
        return convertibles;
    }

    private static Map<ClassPath, TypeScriptFile> dumpOfTarget() {
        val classRegistry = new ClassRegistry(new ClazzMemberCollector());
        classRegistry.addClass(Target.class);
        classRegistry.walkClass();
        return ProbeJSPlugins.buildTranspiler().dump(classRegistry.getFoundClasses());
    }

    private static String declarationOf(Map<ClassPath, TypeScriptFile> files) {
        return files.get(TARGET_PATH)
            .format()
            .stream()
            .map(String::strip)
            .filter(line -> line.startsWith(TARGET_DECL))
            .findFirst()
            .orElse(null);
    }
}

/**
 * Must stay a top-level class: {@link ClassPath#getSimpleName()} prefixes a nested class name with
 * the outer class name, which would make the expected declaration name harder to read.
 */
class Target {
}
