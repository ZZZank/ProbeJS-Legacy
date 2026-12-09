package zzzank.probejs;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.api.dump.TSDump;
import zzzank.probejs.api.output.TSFileWriter;
import zzzank.probejs.features.forge_scan.ForgeScanSupport;
import zzzank.probejs.features.minecraft.DumpMessage;
import zzzank.probejs.features.parchment.ParchmentMappingLoader;
import zzzank.probejs.lang.java.ClassRegistry;
import zzzank.probejs.lang.java.clazz.ClazzMemberCollector;
import zzzank.probejs.lang.schema.SchemaDump;
import zzzank.probejs.lang.snippet.SnippetDump;
import zzzank.probejs.lang.typescript.ProbeNamedDump;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.lang.typescript.SharedDump;
import zzzank.probejs.plugin.ProbeJSPlugins;
import zzzank.probejs.utils.CollectUtils;
import zzzank.probejs.utils.FileUtils;
import zzzank.probejs.utils.JsonUtils;
import zzzank.probejs.utils.ProbeText;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProbeDump {
    public static final Path SNIPPET_PATH = ProbePaths.WORKSPACE_SETTINGS.resolve("probe.code-snippets");
    public static final Path CLASS_CACHE = ProbePaths.PROBE.resolve("classes.txt");
    public static final Path EVENT_CACHE = ProbePaths.PROBE.resolve("kube_event.json");

    final ClassRegistry classRegistry = new ClassRegistry(new ClazzMemberCollector());
    final SharedDump sharedDump = new SharedDump(ProbePaths.PROBE.resolve("shared"), classRegistry, ProbeJSPlugins.buildTranspiler());
    final SchemaDump schemaDump = new SchemaDump();
    final SnippetDump snippetDump = new SnippetDump();
    final Collection<ScriptDump> scriptDumps = new ArrayList<>();
    private final boolean cleanOldDumps;

    public ProbeDump(boolean cleanOldDumps) {
        this.cleanOldDumps = cleanOldDumps;
    }

    public void addScript(@NotNull ScriptDump dump) {
        scriptDumps.add(Objects.requireNonNull(dump));
    }

    public void trigger(DumpMessage.Factory entryFactory) throws Exception {
        var namedDumps = Stream.<ProbeNamedDump>concat(Stream.of(sharedDump), scriptDumps.stream()).toList();

        if (ParchmentMappingLoader.ENABLED) {
            try (var message = entryFactory.addEntry("PARCHMENT")) {
                Path path;

                message.provideBody(ProbeText.literal("Downloading parchment mapping"));
                try {
                    path = ParchmentMappingLoader.downloadMapping("1.20.1", "2023.09.03", ProbePaths.EXTERNAL);
                    message.provideBody(ProbeText.literal("Parchment mapping downloaded"));
                } catch (IOException e) {
                    message.provideBody(ProbeText.literal("Error when downloading mapping: " + e));
                    throw e;
                }

                message.provideBody(ProbeText.literal("Loading parchment mapping"));
                try {
                    ParchmentMappingLoader.getOrInitTransformer(path);
                    message.provideBody(ProbeText.literal("Parchment mapping loaded"));
                } catch (IOException e) {
                    message.provideBody(ProbeText.literal("Error when loading mapping: " + e));
                    throw e;
                }
            }
        }

        try (var message = entryFactory.addEntry("WORKSPACE")) {
            // Create the snippets
            ProbeJSPlugins.forEachPlugin(plugin1 -> plugin1.addVSCodeSnippets(snippetDump));
            snippetDump.writeTo(SNIPPET_PATH);

            // And schemas
            ProbeJSPlugins.forEachPlugin(plugin -> plugin.addJsonSchema(schemaDump));
            schemaDump.writeTo(ProbePaths.WORKSPACE_SETTINGS);
            writeVSCodeConfig();
            appendGitIgnore();

            message.provideBody(ProbeText.pjs("dump.snippets_generated"));
        }

        if (cleanOldDumps) {
            try (var message = entryFactory.addEntry("CLEAN")) {
                message.provideBody(ProbeText.pjs("dump.cleaning"));

                for (var i = 0; i < namedDumps.size(); i++) {
                    var dump = namedDumps.get(i);
                    dump.cleanOldDumps();
                    message.provideBody(ProbeText.pjs("removed_script", namedDumps.subList(0, i + 1)
                            .stream()
                            .map(ProbeNamedDump::pjsDumpName)
                            .collect(Collectors.joining(","))));
                }
            }
        }

        try (var message = entryFactory.addEntry("CLASS")) {
            message.provideBody(() -> ProbeText.pjs("dump.walking_classes", classRegistry.foundClasses.size()));

            {
                var forgeScanSupport = ServiceLoader.load(ForgeScanSupport.class)
                    .findFirst()
                    .orElseThrow();
                classRegistry.addClasses(forgeScanSupport.scanForge(ProbeJSLegacy.CONFIG_CLASS_SCANNER.get()));
                classRegistry.addClasses(forgeScanSupport.scanMods(ProbeConfig.fullScanMods.get()));
            }
            for (ScriptDump scriptDump : scriptDumps) {
                classRegistry.addClasses(scriptDump.retrieveClasses());
            }

            classRegistry.walkClass();

            message.provideBody(ProbeText.pjs("dump.class_discovered", classRegistry.foundClasses.size()));
        }

        val index = new AtomicInteger();
        val executor = Executors.newCachedThreadPool(
            runnable -> new Thread(runnable, "ProbeDumpWorker-" + index.getAndIncrement())
        );

        try (var helper = new DumpLayerHelper(executor, entryFactory)) {
            var opened = new ArrayList<ProbeNamedDump>();

            // a class claimed by a script dump is skipped by the shared dump, so every script dump has
            // to finish deciding what it writes before the shared dump begins preparation
            opened.addAll(helper.run(scriptDumps, ProbeDump::openDump));
            opened.addAll(helper.run(List.of(sharedDump), ProbeDump::openDump));

            helper.run(opened, (dump, entry) -> {
                try {
                    entry.provideBody(() -> ProbeText.pjs("dump.report_progress").append(String.format(
                        "[%s/%s]",
                        dump.writers().mapToInt(TSFileWriter::countWrittenFiles).sum(),
                        dump.writers().mapToInt(TSFileWriter::countAcceptedFiles).sum()
                    )));

                    dump.dump();

                    entry.provideBody(ProbeText.pjs("dump.dump_finished", dump.pjsDumpName()).green());
                } finally {
                    helper.release(dump, entry);
                }
            });
        }
    }

    private static void openDump(TSDump dump, DumpMessage message) throws IOException {
        message.provideBody(ProbeText.pjs("dump.dump_initializing"));
        dump.open();
    }

    @FunctionalInterface
    private interface DumpPhase<T extends ProbeNamedDump> {
        void accept(T dump, DumpMessage entry) throws IOException;
    }

    private void writeVSCodeConfig() throws IOException {
        val config = JsonUtils.parseObject(Map.of(
            "json.schemas", List.of(
                Map.of(
                    "fileMatch", List.of("/recipe_schemas/*.json"),
                    "url", "./.vscode/recipe.json"
                )
            )
        ));
        FileUtils.writeMergedConfig(ProbePaths.VSCODE_JSON, config);
    }

    private void appendGitIgnore() throws IOException {
        val toAppends = CollectUtils.ofList(".probe/*", "!.probe/probe-settings.json");
        val toRemoves = CollectUtils.ofList(".probe");

        ArrayList<String> lines;
        try (val reader = Files.newBufferedReader(ProbePaths.GIT_IGNORE)) {
            lines = reader.lines().collect(Collectors.toCollection(ArrayList::new));
        } catch (IOException ignored) {
            lines = new ArrayList<>();
        }

        lines.removeIf(toRemoves::contains);
        toAppends.removeIf(lines::contains);
        lines.addAll(toAppends);

        try (val writer = Files.newBufferedWriter(ProbePaths.GIT_IGNORE)) {
            for (val line : lines) {
                writer.write(line);
                writer.write('\n');
            }
        }
    }

    private static class DumpLayerHelper implements AutoCloseable {
        private final ExecutorService executor;
        private final DumpMessage.Factory messageFactory;
        private final Map<ProbeNamedDump, DumpMessage> messages = new ConcurrentHashMap<>();

        private DumpLayerHelper(ExecutorService executor, DumpMessage.Factory messageFactory) {
            this.executor = executor;
            this.messageFactory = messageFactory;
        }

        /// Apply specified action to all provided dumps, and wait until all actions have finished.
        ///
        /// @return Dumps with action applied successfully
        public <T extends ProbeNamedDump> Collection<T> run(Collection<T> dumps, DumpPhase<T> action) throws InterruptedException {
            var futures = new ArrayList<Future<T>>(dumps.size());
            for (var dump : dumps) {
                // created before the task starts, so that a dump failing right away still has a
                // message to report on; the message outlives this phase and is closed by its writer
                var message = messages.computeIfAbsent(dump, d -> messageFactory.addEntry(d.pjsDumpName()));
                futures.add(executor.submit(() -> {
                    try {
                        action.accept(dump, message);
                        return dump;
                    } catch (Exception e) {
                        val error = ProbeText.pjs("dump.dump_error", dump.pjsDumpName()).red();
                        message.provideBody(error);
                        throw e;
                    }
                }));
            }

            var results = new ArrayList<T>(dumps.size());
            for (var future : futures) {
                try {
                    results.add(future.get());
                } catch (ExecutionException e) {
                    // only reachable when the failure reporting of a dump failed as well
                    ProbeJS.LOGGER.error("Failed to run a dump task", e.getCause());
                }
            }

            return results;
        }

        public void release(ProbeNamedDump dump, DumpMessage message) {
            // marked before the message is dropped, so that a task failing right now reports to the log
            // instead of looking up a message that is no longer there
            if (messages.remove(dump, message)) {
                message.close();
            }
        }

        @Override
        public void close() throws Exception {
            // a message must not be closed while the task reporting on it is still running, which can
            // only happen when a phase was interrupted instead of waiting for its tasks
            executor.shutdownNow();
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                ProbeJS.LOGGER.warn("Dump workers are still running, dump report may be incomplete");
            }

            /// pop stale messages due to corresponding dump failing
            for (var entry : messages.entrySet()) {
                if (!messages.remove(entry.getKey(), entry.getValue())) {
                    continue;
                }
                entry.getValue().close();
            }
        }
    }
}
