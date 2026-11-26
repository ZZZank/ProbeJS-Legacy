package zzzank.probejs.lang.typescript.refer;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.code.Code;
import zzzank.probejs.lang.typescript.code.type.BaseType;

import java.util.*;
import java.util.stream.Stream;

/**
 * @author ZZZank
 */
public class ImportInfos implements Iterable<ImportInfo> {

    private Map<ClassPath, ImportInfo> raw;

    protected ImportInfos(Map<ClassPath, ImportInfo> raw) {
        this.raw = raw;
    }

    public static ImportInfos of(@NotNull ImportInfos toCopy) {
        return new ImportInfos(Map.of()).addAll(toCopy);
    }

    public static ImportInfos of() {
        return new ImportInfos(Map.of());
    }

    public static ImportInfos of(@NotNull ImportInfo info) {
        return new ImportInfos(Map.of(info.path, info));
    }

    public static ImportInfos of(@NotNull ImportInfo... initial) {
        return of(Arrays.asList(initial));
    }

    public static ImportInfos of(@NotNull Collection<ImportInfo> infos) {
        if (infos.isEmpty()) {
            return of();
        }
        return new ImportInfos(HashMap.newHashMap(infos.size())).addAll(infos);
    }

    public static ImportInfos of(@NotNull Stream<ImportInfo> infos) {
        return new ImportInfos(Map.of()).addAll(infos);
    }

    public ImportInfos add(@NotNull ImportInfo info) {
        if (raw.isEmpty()) {
            raw = Map.of(info.path, info);
        } else {
            var map = raw;
            if (map.size() == 1) {
                map = raw = new HashMap<>(map);
            }

            var existed = map.put(info.path, info);
            if (existed != null) {
                info.mergeWith(existed);
            }
        }
        return this;
    }

    public ImportInfos addAll(@NotNull ImportInfos other) {
        for (val info : other.raw.values()) {
            add(info);
        }
        return this;
    }

    public ImportInfos addAll(@NotNull Stream<ImportInfo> infos) {
        infos.forEach(this::add);
        return this;
    }

    public ImportInfos addAll(@NotNull Collection<ImportInfo> infos) {
        for (val info : infos) {
            add(info);
        }
        return this;
    }

    public ImportInfos fromCode(Code code) {
        return code == null ? this : addAll(code.getImportInfos());
    }

    public ImportInfos fromCode(@Nullable BaseType code, BaseType.FormatType type) {
        return code == null ? this : addAll(code.getImportInfos(type));
    }

    public ImportInfos fromCodes(@NotNull Stream<? extends Code> codes) {
        codes.forEach(this::fromCode);
        return this;
    }

    public ImportInfos fromCodes(@NotNull Stream<? extends BaseType> codes, BaseType.FormatType type) {
        codes.forEach(c -> this.fromCode(c, type));
        return this;
    }

    public ImportInfos fromCodes(@NotNull Collection<? extends Code> codes) {
        for (val code : codes) {
            fromCode(code);
        }
        return this;
    }

    public ImportInfos fromCodes(@NotNull Collection<? extends BaseType> codes, BaseType.FormatType type) {
        for (val code : codes) {
            fromCode(code, type);
        }
        return this;
    }

    public Collection<ImportInfo> getImports() {
        return raw.values();
    }

    public Map<ClassPath, ImportInfo> getRaw() {
        return Collections.unmodifiableMap(raw);
    }

    @Override
    public @NotNull Iterator<ImportInfo> iterator() {
        return raw.values().iterator();
    }
}
