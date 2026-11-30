package zzzank.probejs.lang.typescript.code.type.js;

import zzzank.probejs.lang.typescript.Declaration;
import zzzank.probejs.utils.NameUtils;

import java.util.Collection;
import java.util.StringJoiner;

public class JSObjectType extends JSMemberType {

    public JSObjectType(Collection<JSParam> members) {
        super(members);
    }

    @Override
    protected String getMemberName(String name) {
        return NameUtils.quote(name);
    }

    @Override
    public String line(Declaration declaration, FormatType formatType) {
        return formatMembers(new StringJoiner(", ", "{", "}"), declaration, formatType).toString();
    }

    public static class Builder extends JSMemberType.Builder<Builder, JSObjectType> {
        public JSObjectType build() {
            return new JSObjectType(members);
        }
    }
}
