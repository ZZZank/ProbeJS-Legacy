package zzzank.probejs.lang.typescript.code.type.ts;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.typescript.Declaration;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.lang.typescript.refer.ImportInfos;

import java.util.List;
import java.util.Objects;

public class TSVariableType extends BaseType {
    public static String formatGenericParam(List<TSVariableType> types, Declaration declaration) {
        if (types.isEmpty()) {
            return "";
        }
        return Types.join(", ", "<", ">", types).line(declaration, FormatType.VARIABLE);
    }

    public String symbol;
    @Nullable
    public BaseType extend;
    @Nullable
    public BaseType defaultTo;

    public TSVariableType(String symbol, @Nullable BaseType extend, @Nullable BaseType defaultTo) {
        this.symbol = symbol;
        this.extend = extend == Types.ANY ? null : extend;
        this.defaultTo = defaultTo;
    }

    @Override
    public ImportInfos getImportInfos(@NotNull FormatType type) {
        return ImportInfos.of()
            .fromCode(extend, type)
            .fromCode(defaultTo, type);
    }

    @Override
    public String line(Declaration declaration, FormatType formatType) {
        if (formatType != FormatType.VARIABLE) {
            return symbol;
        }
        val builder = new StringBuilder();
        //name
        builder.append(symbol);
        if (extend != null) {
            builder.append(" extends ").append(extend.line(declaration, FormatType.RETURN));
        }
        if (defaultTo != null) {
            builder.append(" = ").append(defaultTo.line(declaration, FormatType.RETURN));
        }
        return builder.toString();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof TSVariableType other
            && symbol.equals(other.symbol)
            && Objects.equals(extend, other.extend)
            && Objects.equals(defaultTo, other.defaultTo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, extend, defaultTo);
    }

    @Override
    public String toString() {
        return "TSVariableType['%s' extend=%s, defaultTo=%s]".formatted(symbol, extend, defaultTo);
    }
}
