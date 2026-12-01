package zzzank.probejs.docs.recipes.doc;

import net.minecraft.resources.ResourceLocation;
import zzzank.probejs.docs.recipes.RecipeDocProvider;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.lang.typescript.code.type.js.JSLambdaType;
import zzzank.probejs.plugin.ProbeJSPlugin;

import java.util.*;
import java.util.function.Supplier;

/**
 * @author ZZZank
 */
public class BuiltinRecipeDocs implements ProbeJSPlugin {

    public static boolean ENABLED = true;

    public static final List<Supplier<? extends RecipeDocProvider>> ALL = new ArrayList<>(Arrays.asList(
        ArsNouveau::new,
        ArtisanWorktables::new,
        Botania::new,
        BotanyPots::new,
        Create::new,
        Cucumber::new,
        CustomMachinery::new,
        DankStorage::new,
        ExtendedCrafting::new,
        IntegratedDynamics::new,
        KubeJS::new,
        Minecraft::new,
        Thermal::new
    ));

    private List<RecipeDocProvider> docs;

    public List<RecipeDocProvider> getDocProviders() {
        if (docs == null) {
            docs = ALL.stream()
                .<RecipeDocProvider>map(Supplier::get)
                .filter(RecipeDocProvider::shouldEnable)
                .toList();
        }
        return docs;
    }

    @Override
    public void addPredefinedRecipeDoc(ScriptDump scriptDump, Map<ResourceLocation, JSLambdaType> predefined) {
        if (!ENABLED) {
            return;
        }
        for (var docProvider : getDocProviders()) {
            docProvider.addPredefinedRecipeDoc(scriptDump, predefined);
        }
    }

    @Override
    public Set<Class<?>> provideJavaClass(ScriptDump scriptDump) {
        if (!ENABLED) {
            return Set.of();
        }
        var result = new HashSet<Class<?>>();
        for (var docProvider : getDocProviders()) {
            docProvider.addPredefinedClass(scriptDump, result);
        }
        return result;
    }
}
