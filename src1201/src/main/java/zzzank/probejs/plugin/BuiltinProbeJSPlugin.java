package zzzank.probejs.plugin;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.util.ClassFilter;
import dev.latvian.mods.rhino.NativeJavaClass;
import net.minecraft.resources.ResourceKey;
import zzzank.probejs.events.*;
import zzzank.probejs.features.kubejs.BindingFilter;
import zzzank.probejs.features.parchment.ParchmentMappingLoader;
import zzzank.probejs.features.rhizo.RhizoState;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.snippet.SnippetDump;
import zzzank.probejs.lang.transpiler.Transpiler;
import zzzank.probejs.lang.transpiler.transformation.ClassTransformerRegistration;
import zzzank.probejs.lang.transpiler.transformation.impl.InjectAnnotation;
import zzzank.probejs.lang.transpiler.transformation.impl.InjectArray;
import zzzank.probejs.lang.transpiler.transformation.impl.InjectSpecialType;
import zzzank.probejs.lang.transpiler.transformation.impl.RhizoReturnsSelf;
import zzzank.probejs.lang.typescript.RequestAwareFiles;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.mixins.AccessScriptManager;

import java.util.Set;
import java.util.stream.Collectors;

public class BuiltinProbeJSPlugin extends KubeJSPlugin implements ProbeJSPlugin {

    @Override
    public void registerEvents() {
        ProbeEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("require", new Require(event.manager));
    }

    @Override
    public void registerClasses(ScriptType type, ClassFilter filter) {
        // lol
        filter.deny("org.jetbrains.java.decompiler");
        filter.deny("com.github.javaparser");
        filter.deny("org.java_websocket");
    }

    @Override
    public void addGlobals(ScriptDump scriptDump) {
        ProbeEvents.ADD_GLOBAL.post(new AddGlobalEventJS(scriptDump));
    }

    @Override
    public void assignType(ScriptDump scriptDump) {
        ProbeEvents.ASSIGN_TYPE.post(new TypeAssignmentEventJS(scriptDump));
    }

    @Override
    public void modifyFiles(RequestAwareFiles files) {
        ProbeEvents.MODIFY_DOC.post(new TypingModificationEventJS(files));
    }

    @Override
    public void denyTypes(Transpiler transpiler) {
        transpiler.reject(Object.class);
        transpiler.reject(Void.class);

        transpiler.reject(Character.TYPE);
        transpiler.reject(Void.TYPE);
        transpiler.reject(Long.TYPE);
        transpiler.reject(Integer.TYPE);
        transpiler.reject(Short.TYPE);
        transpiler.reject(Byte.TYPE);
        transpiler.reject(Double.TYPE);
        transpiler.reject(Float.TYPE);
        transpiler.reject(Boolean.TYPE);
    }

    @Override
    public void registerClassTransformer(ClassTransformerRegistration registration) {
        if (RhizoState.RETURNS_SELF_ANNOTATION) {
            registration.register(new RhizoReturnsSelf());
        }
        if (ParchmentMappingLoader.ENABLED) {
            registration.register(ParchmentMappingLoader.getTransformer());
        }
        registration.register(
            new InjectAnnotation(),
            new InjectArray(),
            new InjectSpecialType(Set.of(ClassPath.ofJava(ResourceKey.class)))
        );
    }

    @Override
    public void addVSCodeSnippets(SnippetDump dump) {
        ProbeEvents.SNIPPETS.post(new SnippetGenerationEventJS(dump));
    }

    @Override
    public Set<Class<?>> provideJavaClass(ScriptDump scriptDump) {
        var classCache = ((AccessScriptManager) scriptDump.manager).getJavaClassCache();
        if (classCache == null) {
            return Set.of();
        }
        return classCache
            .values()
            .stream()
            .flatMap(e -> e.left().stream())
            .map(NativeJavaClass::getClassObject)
            .collect(Collectors.toSet());
    }

    @Override
    public void denyBindings(BindingFilter filter) {
        // let TS server infer `global` as `globalThis`
        filter.denyConstant("global");
    }

    @Override
    public void addChildDump(ScriptDump scriptDump) {
        scriptDump.addChild(scriptDump.filesDump);
        scriptDump.addChild(scriptDump.globalDump);
        scriptDump.addChild(scriptDump.jsConfigDump);

        var jsConfigDump = scriptDump.jsConfigDump;
        jsConfigDump.addTypingProvider(scriptDump.filesDump, scriptDump.globalDump, scriptDump.parent);
    }
}
