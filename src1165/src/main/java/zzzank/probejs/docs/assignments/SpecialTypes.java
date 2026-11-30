package zzzank.probejs.docs.assignments;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.features.SpecialData;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.snippet.SnippetDump;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.lang.typescript.code.member.TypeDecl;
import zzzank.probejs.lang.typescript.code.ts.Wrapped;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.lang.typescript.code.type.js.JSPrimitiveType;
import zzzank.probejs.plugin.ProbeJSPlugin;
import zzzank.probejs.utils.NameUtils;

import java.util.Collection;
import java.util.Objects;
import java.util.stream.Collectors;

public class SpecialTypes implements ProbeJSPlugin {
    public static final String NAMESPACE = "Special";

    @NotNull
    public static JSPrimitiveType dot(@NotNull String name) {
        return Types.primitive(NAMESPACE + '.' + Objects.requireNonNull(name));
    }

    @Override
    public void addGlobals(ScriptDump scriptDump) {
        val special = new Wrapped.Namespace(NAMESPACE);

        // We define special types regardless of script type
        // because types might be sent to other scripts
        defineLiteralTypes(special, "LangKey", SpecialData.LANG_KEYS.get());
        defineLiteralTypes(special, "RecipeId", SpecialData.RECIPE_IDS.get());
        defineLiteralTypes(special, "LootTable", SpecialData.LOOT_TABLES.get());
        defineLiteralTypes(special, "RawTexture", SpecialData.RAW_TEXTURES.get());
        defineLiteralTypes(special, "Texture", SpecialData.TEXTURES.get());
        defineLiteralTypes(special, "Mod", SpecialData.MODS.get());
        defineLiteralTypes(
            special, "ClassNames",
            scriptDump.recordedClasses.stream()
                .map(clazz -> clazz.classPath)
                .map(ClassPath::getOriginalName)
                .toList()
        );

        scriptDump.addGlobal("special_types", special);
    }

    @Override
    public void addVSCodeSnippets(SnippetDump dump) {
        defineLiteralSnippets(dump, "lang_key", SpecialData.LANG_KEYS.get());
        defineLiteralSnippets(dump, "recipe_id", SpecialData.RECIPE_IDS.get());
        defineLiteralSnippets(dump, "loot_table", SpecialData.LOOT_TABLES.get());
        defineLiteralSnippets(dump, "texture", SpecialData.TEXTURES.get());
        defineLiteralSnippets(dump, "mod", SpecialData.MODS.get());
    }

    private static void defineLiteralTypes(Wrapped.Namespace special, String symbol, Collection<String> literals) {
        val types = literals.stream().map(Types::literal).toArray(BaseType[]::new);
        val declaration = new TypeDecl(symbol, Types.or(types));
        special.addCode(declaration);
    }

    private static void defineLiteralSnippets(SnippetDump dump, String symbol, Collection<String> literals) {
        dump.snippet(symbol)
            .prefix("@" + symbol)
            .choices(literals.stream()
                .map(NameUtils::quote)
                .collect(Collectors.toSet())
            );
    }
}
