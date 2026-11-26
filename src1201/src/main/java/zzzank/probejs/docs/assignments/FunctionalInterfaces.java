package zzzank.probejs.docs.assignments;

import lombok.val;
import zzzank.probejs.lang.typescript.ScriptDump;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.plugin.ProbeJSPlugin;
import zzzank.probejs.utils.CollectUtils;

public class FunctionalInterfaces implements ProbeJSPlugin {

    @Override
    public void assignType(ScriptDump scriptDump) {
        val converter = scriptDump.transpiler.typeConverter;

        for (val recorded : scriptDump.recordedClasses) {
            if (!recorded.isInterface()) {
                continue;
            }

            var functional = recorded.getFunctionalMethod();
            if (functional == null) {
                continue;
            }

            val type = Types.lambda()
                .variableTypes(CollectUtils.mapToList(functional.variableTypes, converter::convertVariableType))
                .returnType(converter.convertType(functional.returnType));
            for (val param : functional.params) {
                type.param(param.name, converter.convertType(param.type), false, param.varArgs);
            }
            scriptDump.assignType(recorded.getOriginal(), type.build());
        }
    }
}
