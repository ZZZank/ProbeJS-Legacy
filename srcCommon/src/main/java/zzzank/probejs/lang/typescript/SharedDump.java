package zzzank.probejs.lang.typescript;

import zzzank.probejs.ProbeConfig;
import zzzank.probejs.api.dump.TSFilesDump;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.transpiler.Transpiler;
import zzzank.probejs.util.BuiltinDocHelper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author ZZZank
 */
public class SharedDump extends TSFilesDump implements ProbeNamedDump {
    public final ClassRegistry classRegistry;
    public final Transpiler transpiler;
    /// Class paths that at least one script dump writes itself.
    ///
    /// Filled by every `ScriptDump` while it prepares its own files, and read here when this dump
    /// decides what it has to provide: a class claimed here is written by every script dump that
    /// records it, so this dump must skip it, and every other class is provided by this dump only.
    /// Because of that, this dump is opened only after all script dumps are.
    public final Set<ClassPath> locallyEmitted = ConcurrentHashMap.newKeySet();

    public SharedDump(Path writeTo, ClassRegistry classRegistry, Transpiler transpiler) {
        super(writeTo);
        this.classRegistry = classRegistry;
        this.transpiler = transpiler;
    }

    @Override
    public String pjsDumpName() {
        return "SHARED";
    }

    @Override
    public void open() throws IOException {
        this.files = transpiler.dump(classRegistry.getFoundClasses()
                .stream()
                .filter(clazz -> !locallyEmitted.contains(clazz.classPath))
                .toList())
            .values();
        for (var file : files) {
            BuiltinDocHelper.injectConvertibleTypeDecl(file, Collections.emptyList());

            boolean convertField = ProbeConfig.fieldAsBeaning.get();
            if (file instanceof NativeClassFile nativeFile) {
                BuiltinDocHelper.injectBeaning(nativeFile.nativeClass, convertField);
            }
        }
        super.open();
    }
}
