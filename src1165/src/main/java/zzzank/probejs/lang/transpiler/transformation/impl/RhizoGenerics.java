package zzzank.probejs.lang.transpiler.transformation.impl;

import dev.latvian.mods.rhino.annotations.typing.Generics;
import org.jetbrains.annotations.Nullable;
import zzzank.probejs.lang.java.base.AnnotationHolder;
import zzzank.probejs.lang.java.clazz.Clazz;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.clazz.members.ParamInfo;
import zzzank.probejs.lang.transpiler.TypeConverter;
import zzzank.probejs.lang.transpiler.transformation.ClassTransformer;
import zzzank.probejs.lang.typescript.code.member.ConstructorDecl;
import zzzank.probejs.lang.typescript.code.member.FieldDecl;
import zzzank.probejs.lang.typescript.code.member.MethodDecl;
import zzzank.probejs.lang.typescript.code.member.ParamDecl;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.ts.TSParamType;
import zzzank.probejs.utils.CollectUtils;

import java.util.List;

public final class RhizoGenerics implements ClassTransformer {

    @Override
    public void transformConstructor(Clazz clazz, ConstructorInfo info, ConstructorDecl decl, TypeConverter typeConverter) {
        patchParams(info.params, decl.params, typeConverter);
    }

    @Override
    public void transformMethod(Clazz clazz, MethodInfo info, MethodDecl decl, TypeConverter typeConverter) {
        patchParams(info.params, decl.params, typeConverter);

        var returnTypePatch = getTypePatch(info, decl.returnType, typeConverter);
        if (returnTypePatch != null) {
            decl.returnType = returnTypePatch;
        }
    }

    @Override
    public void transformField(Clazz clazz, FieldInfo info, FieldDecl decl, TypeConverter typeConverter) {
        var typePatch = getTypePatch(info, decl.type, typeConverter);
        if (typePatch != null) {
            decl.type = typePatch;
        }
    }

    public void patchParams(List<ParamInfo> paramInfos, List<ParamDecl> paramDecls, TypeConverter typeConverter) {
        var size = Integer.min(paramInfos.size(), paramDecls.size());
        for (var i = 0; i < size; i++) {
            var paramInfo = paramInfos.get(i);
            var paramDecl = paramDecls.get(i);

            var patch = getTypePatch(paramInfo, paramDecl.type, typeConverter);
            if (patch != null) {
                paramDecl.type = patch;
            }
        }
    }

    @Nullable
    public BaseType getTypePatch(AnnotationHolder info, BaseType original, TypeConverter typeConverter) {
        var generics = info.getAnnotation(Generics.class);
        if (generics == null) {
            return null;
        }

        if (generics.base() != Object.class) {
            return typeConverter.convertType(generics.base());
        } else if (original instanceof TSParamType paramType) {
            return paramType.baseType.withParams(CollectUtils.mapToList(generics.value(), typeConverter::convertType));
        }

        return null;
    }
}
