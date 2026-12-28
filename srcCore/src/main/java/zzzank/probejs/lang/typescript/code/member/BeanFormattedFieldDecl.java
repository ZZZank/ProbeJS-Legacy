package zzzank.probejs.lang.typescript.code.member;

import zzzank.probejs.lang.typescript.Declaration;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.js.JSPrimitiveType;
import zzzank.probejs.lang.typescript.refer.ImportInfos;

import java.util.ArrayList;
import java.util.List;

/**
 * @author ZZZank
 */
public class BeanFormattedFieldDecl extends FieldDecl {
    public BeanFormattedFieldDecl(String name, BaseType type) {
        super(name, type);
    }

    @Override
    public ImportInfos getImportInfos() {
        if (isStatic || isFinal || type instanceof JSPrimitiveType) {
            return super.getImportInfos();
        }

        return type.getImportInfos(BaseType.FormatType.RETURN)
            .addAll(type.getImportInfos(BaseType.FormatType.INPUT));
    }

    @Override
    public List<String> format(Declaration declaration) {
        if (isStatic || isFinal || type instanceof JSPrimitiveType) {
            return super.format(declaration);
        }

        var lines = new ArrayList<String>((this.comments.size() + 1) * 2);

        var getter = new BeanDecl.Getter(this.name, this.type);
        getter.comments.addAll(this.comments);
        lines.addAll(getter.format(declaration));

        var setter = new BeanDecl.Setter(this.name, this.type);
        setter.comments.addAll(this.comments);
        lines.addAll(setter.format(declaration));

        return lines;
    }
}
