package zzzank.probejs.docs;

import zzzank.probejs.lang.typescript.RequestAwareFiles;
import zzzank.probejs.plugin.ProbeJSPlugin;
import zzzank.probejs.plugin.ProbeJSPlugins;

/**
 * Collects the convertible types assigned by all plugins.
 * <p>
 * The actual {@code type $X_ = $X | ...} injection happens in {@code ScriptDump#loadClasses},
 * after every plugin has requested its files, so a file that is requested by a plugin other than
 * this one also gets its declaration.
 *
 * @author ZZZank
 * @see zzzank.probejs.lang.typescript.ScriptDump
 */
public class InjectTypeDecl implements ProbeJSPlugin {

    @Override
    public byte priority() {
        return 100;
    }

    @Override
    public void modifyFiles(RequestAwareFiles files) {
        var scriptDump = files.scriptDump();
        ProbeJSPlugins.forEachPlugin(p -> p.assignType(scriptDump));
    }
}
