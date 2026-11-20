package zzzank.probejs;

import lombok.val;
import zzzank.probejs.features.minecraft.DumpMessage;
import zzzank.probejs.features.rhizo.RhizoClazzRemapper;
import zzzank.probejs.features.rhizo.RhizoState;
import zzzank.probejs.lang.java.remap.RemapperBridge;
import zzzank.probejs.lang.java.remap.RhinoDefault;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.utils.GameUtils;
import zzzank.probejs.utils.ProbeText;
import zzzank.probejs.utils.registry.RegistryInfos;

/**
 * @author ZZZank
 */
public class ProbeDumpingThread extends Thread {

    public static ProbeDumpingThread INSTANCE;

    public final boolean cleanOldDumps;
    public final DumpMessage.Factory entryFactory;

    public static boolean exists() {
        return INSTANCE != null && INSTANCE.isAlive();
    }

    public static ProbeDumpingThread create(DumpMessage.Factory entryFactory, boolean cleanOldDumps) {
        if (exists()) {
            throw new IllegalStateException("There's already a thread running");
        }
        INSTANCE = new ProbeDumpingThread(entryFactory, cleanOldDumps);
        return INSTANCE;
    }

    private ProbeDumpingThread(DumpMessage.Factory entryFactory, boolean cleanOldDumps) {
        super("ProbeDumpingThread");
        this.entryFactory = entryFactory;
        this.cleanOldDumps = cleanOldDumps;
    }

    @Override
    public void run() {
        RemapperBridge.set(RhizoState.REMAPPER ? new RhizoClazzRemapper() : new RhinoDefault());
        RegistryInfos.refresh();

        val probeDump = new ProbeDump(cleanOldDumps);
        probeDump.addScript(ScriptDump.CLIENT_DUMP.apply(probeDump.sharedDump));
        probeDump.addScript(ScriptDump.SERVER_DUMP.apply(probeDump.sharedDump));
        probeDump.addScript(ScriptDump.STARTUP_DUMP.apply(probeDump.sharedDump));
        try {
            probeDump.trigger(entryFactory);
        } catch (Throwable e) {
            try (var entry = entryFactory.addEntry(ProbeText.literal("ERROR").red())) {
                entry.provideBody(ProbeText.literal(e.toString()));
            }
            GameUtils.logThrowable(e);
        }
    }
}
