package zzzank.probejs.lang.typescript.code.type.ts;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.Declaration;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.refer.ImportInfo;
import zzzank.probejs.lang.typescript.refer.ImportInfos;
import zzzank.probejs.lang.typescript.refer.ImportType;
import zzzank.probejs.utils.Asser;

import java.util.Objects;

public class TSClassType extends BaseType {
    public ClassPath classPath;

    public TSClassType(ClassPath classPath) {
        Asser.tNotNull(classPath, "classPath");
        this.classPath = classPath;
    }

    @Override
    public ImportInfos getImportInfos(@NotNull FormatType type) {
        return ImportInfos.of(switch (type) {
            case RETURN -> ImportInfo.ofOriginal(classPath);
            case INPUT -> ImportInfo.ofType(classPath);
            case INTERFACE -> ImportInfo.ofStatic(classPath);
            default -> ImportInfo.ofDefault(classPath);
        });
    }

    @Override
    public String line(Declaration declaration, FormatType formatType) {
        val symbol = declaration.getSymbol(classPath);
        if (formatType == FormatType.INPUT) {
            return ImportType.TYPE.fmt(symbol);
        }
        if (formatType == FormatType.INTERFACE) {
            return ImportType.STATIC.fmt(symbol);
        }
        return symbol;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof TSClassType other && Objects.equals(classPath, other.classPath);
    }

    @Override
    public int hashCode() {
        return classPath.hashCode();
    }

    @Override
    public String toString() {
        return "TSClassType[%s]".formatted(classPath);
    }
}
