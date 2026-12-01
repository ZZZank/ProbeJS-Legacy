package test;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.BasicMemberCollector;
import zzzank.probejs.lang.transpiler.Transpiler;
import zzzank.probejs.lang.transpiler.TypeConverter;
import zzzank.probejs.lang.typescript.tree.TreeIndexFile;
import zzzank.probejs.lang.typescript.tree.TreeNode;

import java.util.List;

/**
 * @author ZZZank
 */
public class TreeIndexFileTest {

    @Test
    public void test() {
        var transpiler = new Transpiler(new TypeConverter());

        var classRegistry = new ClassRegistry(new BasicMemberCollector());
        classRegistry.addClass(Number.class);
        classRegistry.addClass(Integer.class);
        classRegistry.addClass(Float.class);
        classRegistry.addClass(String.class);

        classRegistry.walkClass();

        var files = transpiler.dump(classRegistry.getFoundClasses());

        var tree = TreeNode.buildTree(List.copyOf(files.values()));
        var langNode = tree.children()
            .get("java")
            .children()
            .get("lang");

        var index = new TreeIndexFile(langNode);
        var lines = index.format(true);

        // output should not be empty
        Assertions.assertFalse(lines.isEmpty());

        var text = String.join("\n", lines);

        // has module declaration matching the formatted package path
        var expectedModulePath = TreeNode.formatPackage(langNode.self());
        Assertions.assertTrue(
            text.contains("declare module \"" + expectedModulePath + "\""),
            "expecting declare module for " + expectedModulePath + ", got:\n" + text
        );

        // has cross-package imports (our registered classes reference types outside java.lang)
        var hasImport = lines.stream().anyMatch(l -> l.startsWith("import {"));
        Assertions.assertTrue(hasImport, "should have cross-package imports");
    }
}
