package zzzank.probejs.lang.typescript.refer;

import lombok.val;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.code.Code;
import zzzank.probejs.lang.typescript.code.type.BaseType;

import java.util.*;
import java.util.stream.Stream;

/**
 * @author ZZZank
 */
@NotNullByDefault
public class ImportInfos implements Iterable<ImportInfo> {

    private Map<ClassPath, ImportInfo> raw;

    protected ImportInfos(Map<ClassPath, ImportInfo> raw) {
        this.raw = raw;
    }

    public static ImportInfos of(ImportInfos toCopy) {
        return new ImportInfos(Map.of()).addAll(toCopy);
    }

    public static ImportInfos of() {
        return new ImportInfos(Map.of());
    }

    public static ImportInfos of(ImportInfo info) {
        return new ImportInfos(Map.of(info.path, info));
    }

    public static ImportInfos of(ImportInfo... initial) {
        return of(Arrays.asList(initial));
    }

    public static ImportInfos of(Collection<ImportInfo> infos) {
        if (infos.isEmpty()) {
            return of();
        }
        return new ImportInfos(HashMap.newHashMap(infos.size())).addAll(infos);
    }

    public static ImportInfos of(Stream<ImportInfo> infos) {
        return new ImportInfos(Map.of()).addAll(infos);
    }

    public ImportInfos add(ImportInfo info) {
        if (raw.isEmpty()) {
            raw = Map.of(info.path, info);
        } else {
            var map = raw;
            if (map.size() == 1) {
                map = raw = new HashMap<>(map);
            }

            var existed = map.put(info.path, info);
            if (existed != null) {
                info.imports |= existed.imports;
            }
        }
        return this;
    }

    public ImportInfos addAll(ImportInfos other) {
        for (val info : other.raw.values()) {
            add(info);
        }
        return this;
    }

    public ImportInfos addAll(Stream<ImportInfo> infos) {
        infos.forEach(this::add);
        return this;
    }

    public ImportInfos addAll(Collection<ImportInfo> infos) {
        for (val info : infos) {
            add(info);
        }
        return this;
    }

    public ImportInfos fromCode(@Nullable Code code) {
        return code == null ? this : addAll(code.getImportInfos());
    }

    public ImportInfos fromCode(@Nullable BaseType code, BaseType.FormatType type) {
        return code == null ? this : addAll(code.getImportInfos(type));
    }

    public ImportInfos fromCodes(Stream<? extends @Nullable Code> codes) {
        codes.forEach(this::fromCode);
        return this;
    }

    public ImportInfos fromCodes(Stream<? extends @Nullable BaseType> codes, BaseType.FormatType type) {
        codes.forEach(c -> this.fromCode(c, type));
        return this;
    }

    public ImportInfos fromCodes(Collection<? extends @Nullable Code> codes) {
        for (var code : codes) {
            fromCode(code);
        }
        return this;
    }

    public ImportInfos fromCodes(Collection<? extends @Nullable BaseType> codes, BaseType.FormatType type) {
        for (var code : codes) {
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
    public Iterator<ImportInfo> iterator() {
        return raw.values().iterator();
    }
}
