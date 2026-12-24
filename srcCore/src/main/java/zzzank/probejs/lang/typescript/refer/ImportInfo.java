package zzzank.probejs.lang.typescript.refer;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.utils.Asser;

import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * @author ZZZank
 */
public final class ImportInfo {
    public static ImportInfo of(ClassPath path) {
        return new ImportInfo(path, 0);
    }

    public static ImportInfo ofDefault(ClassPath path) {
        return new ImportInfo(path, toPos(ImportType.ORIGINAL) | toPos(ImportType.TYPE));
    }

    public static ImportInfo ofType(ClassPath path) {
        return new ImportInfo(path, toPos(ImportType.TYPE));
    }

    public static ImportInfo ofOriginal(ClassPath path) {
        return new ImportInfo(path, toPos(ImportType.ORIGINAL));
    }

    public static ImportInfo ofStatic(ClassPath path) {
        return new ImportInfo(path, toPos(ImportType.STATIC));
    }

    private static int toPos(ImportType type) {
        return 1 << type.ordinal;
    }

    public final ClassPath path;
    public int imports;

    private ImportInfo(ClassPath path, int imports) {
        this.path = Asser.tNotNull(path, "ClassPath");
        this.imports = imports;
    }

    public ImportInfo addType(@NotNull ImportType type) {
        imports |= toPos(type);
        return this;
    }

    public ImportInfo addTypes(@NotNull ImportType... types) {
        for (val type : types) {
            addType(type);
        }
        return this;
    }

    public ImportInfo mergeWith(@NotNull ImportInfo addition) {
        if (!path.equals(addition.path)) {
            throw new IllegalArgumentException(String.format(
                "import info not targeting the same path (%s != %s)",
                path,
                addition.path
            ));
        }
        imports |= addition.imports;
        return this;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ImportInfo info && path.equals(info.path) && imports == info.imports;
    }

    @Override
    public int hashCode() {
        return path.hashCode();
    }

    public Stream<ImportType> getTypes() {
        return IntStream.range(0, ImportType.ALL.size())
            .filter(i -> ((imports >> i) & 1) != 0)
            .mapToObj(ImportType.ALL::get);
    }
}
