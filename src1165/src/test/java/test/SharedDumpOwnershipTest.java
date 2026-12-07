package test;

import lombok.val;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import test.impl.VirtualFileSystem;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.java.clazz.ClazzMemberCollector;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.lang.typescript.SharedDump;
import zzzank.probejs.lang.typescript.TypeScriptFile;
import zzzank.probejs.plugin.ProbeJSPlugins;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A class is written either by every script dump recording it, or by the shared dump alone.
 * <p>
 * A class claimed by no script dump falls back to the shared dump, and a class claimed by any script
 * dump is skipped there because those script dumps write it themselves.
 */
public class SharedDumpOwnershipTest {

    static {
        InitFMLPathsTest.init();
    }

    private static ClassRegistry classRegistry() {
        val classRegistry = new ClassRegistry(new ClazzMemberCollector());
        classRegistry.addClass(Number.class);
        classRegistry.addClass(Integer.class);
        classRegistry.addClass(Float.class);
        classRegistry.addClass(String.class);
        classRegistry.walkClass();
        return classRegistry;
    }

    private static SharedDump openSharedDump(ClassRegistry classRegistry, Set<ClassPath> claimed) throws Exception {
        val fileSystem = new VirtualFileSystem();
        val shared = new SharedDump(fileSystem.getPath("/shared"), classRegistry, ProbeJSPlugins.buildTranspiler());
        shared.locallyEmitted.addAll(claimed);
        shared.open();
        return shared;
    }

    private static Set<ClassPath> pathsOf(SharedDump dump) {
        return dump.files.stream().map(file -> file.path).collect(Collectors.toSet());
    }

    @Test
    public void unclaimedClassesAreProvidedBySharedDump() throws Exception {
        val classRegistry = classRegistry();
        val shared = openSharedDump(classRegistry, Set.of());

        Assertions.assertTrue(
            pathsOf(shared).containsAll(Set.of(
                ClassPath.ofJava(Number.class),
                ClassPath.ofJava(Integer.class),
                ClassPath.ofJava(Float.class),
                ClassPath.ofJava(String.class)
            )),
            "the shared dump must provide every class no script dump claims"
        );
    }

    @Test
    public void claimedClassIsSkippedBySharedDump() throws Exception {
        val classRegistry = classRegistry();
        val claimed = ClassPath.ofJava(Integer.class);
        val unclaimed = pathsOf(openSharedDump(classRegistry, Set.of()));
        val provided = pathsOf(openSharedDump(classRegistry, Set.of(claimed)));

        Assertions.assertFalse(provided.contains(claimed), "a claimed class must not be provided by shared dump");
        Assertions.assertEquals(unclaimed.size() - 1, provided.size());
    }

    @Test
    public void fullyClaimedRegistryLeavesNothingToSharedDump() throws Exception {
        val classRegistry = classRegistry();
        val claimed = classRegistry.getFoundClasses()
            .stream()
            .map(clazz -> clazz.classPath)
            .collect(Collectors.toSet());
        val shared = openSharedDump(classRegistry, claimed);

        Assertions.assertTrue(pathsOf(shared).isEmpty());
    }

    @Test
    public void scriptDumpKeepsClaimedFilesItRecords() {
        val first = ClassPath.ofJava(Number.class);
        val second = ClassPath.ofJava(Integer.class);
        val absent = ClassPath.ofJava(Float.class);

        Map<ClassPath, TypeScriptFile> localFiles = new HashMap<>();
        localFiles.put(first, new TypeScriptFile(first));
        localFiles.put(second, new TypeScriptFile(second));

        // `absent` is claimed by another script dump, which is the only one recording it
        val kept = ScriptDump.selectLocalFiles(localFiles, Set.of(first, absent));

        Assertions.assertEquals(1, kept.size());
        Assertions.assertEquals(first, kept.iterator().next().path);
    }

    @Test
    public void scriptDumpKeepsEverythingWhenEverythingIsClaimed() {
        val first = ClassPath.ofJava(Number.class);
        val second = ClassPath.ofJava(Integer.class);

        Map<ClassPath, TypeScriptFile> localFiles = new HashMap<>();
        localFiles.put(first, new TypeScriptFile(first));
        localFiles.put(second, new TypeScriptFile(second));

        val kept = ScriptDump.selectLocalFiles(localFiles, Set.of(first, second));

        Assertions.assertEquals(2, kept.size());
    }
}
