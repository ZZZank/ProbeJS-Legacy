package zzzank.probejs.lang.transpiler.transformation.impl;

import lombok.val;
import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.java.clazz.Clazz;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.java.clazz.members.ParamInfo;
import zzzank.probejs.lang.java.type.impl.ClassType;
import zzzank.probejs.lang.java.type.impl.ParamType;
import zzzank.probejs.lang.java.type.impl.VariableType;
import zzzank.probejs.lang.transpiler.transformation.ClassTransformer;
import zzzank.probejs.lang.typescript.code.member.ConstructorDecl;
import zzzank.probejs.lang.typescript.code.member.MethodDecl;
import zzzank.probejs.lang.typescript.code.member.ParamDecl;
import zzzank.probejs.lang.typescript.code.type.BaseType;
import zzzank.probejs.lang.typescript.code.type.Types;
import zzzank.probejs.lang.typescript.code.type.ts.TSClassType;
import zzzank.probejs.lang.typescript.code.type.ts.TSParamType;
import zzzank.probejs.utils.CollectUtils;

import java.util.ArrayList;
import java.util.Set;

/// Corrects the *context* ([BaseType.FormatType]) in which the type arguments of a parameter
/// are rendered.
///
/// # Why
///
/// ProbeJS emits a reference to a class in one of two forms, depending on the context it appears
/// in:
///
/// - [BaseType.FormatType#RETURN] - the class itself, e.g. `$Block`
/// - [BaseType.FormatType#INPUT] - the widened alias `$Block_`, which is the union of the class
///   with every type assigned to it, so that duck-typed substitutes are accepted
///
/// Method and constructor parameters are rendered in the [BaseType.FormatType#INPUT] context, so a
/// parameter of type `Block` is emitted as `$Block_`. That widening is desirable for the parameter
/// itself, but not for every type argument of a generic type:
///
/// - for the generic holders listed in [#targets], the argument must denote one exact class
/// - for a functional interface, the argument standing for the return type of its single abstract
///   method must denote one exact class as well
///
/// This transformer pins those type arguments to the [BaseType.FormatType#RETURN] context, by
/// wrapping them in a [BaseType#contextShield].
///
/// Note that [TSParamType] already renders its type arguments in the [BaseType.FormatType#RETURN]
/// context, so these shields leave the emitted output unchanged for the time being; they state
/// the intent explicitly, keeping it independent of how [TSParamType] formats its arguments.
///
/// @param targets Classes whose type arguments must denote one exact class, instead of falling back to the
/// widened alias of the [BaseType.FormatType#INPUT] context.
/// @author ZZZank
public record InjectSpecialType(Set<ClassPath> targets) implements ClassTransformer {
    public InjectSpecialType {
        targets = Set.copyOf(targets);
    }

    public void modifyWrapping(ParamDecl param) {
        if (param.type instanceof TSParamType paramType
            && paramType.baseType instanceof TSClassType baseType
            && targets.contains(baseType.classPath)
        ) {
            param.type = paramType.baseType.withParams(CollectUtils.mapToList(
                paramType.params,
                c -> c.contextShield(BaseType.FormatType.RETURN)
            ));
        }
    }

    private static int findReturnTypeIndex(Clazz clazz) {
        MethodInfo abstractMethod = null;
        for (val method : clazz.methods) {
            var attributes = method.attributes;
            if (!attributes.isAbstract || attributes.isStatic || attributes.declaringClass == Object.class) {
                continue;
            }

            if (abstractMethod == null) {
                abstractMethod = method;
            } else {
                abstractMethod = null;
                break;
            }
        }
        if (abstractMethod == null) {
            return -1;
        }

        if (abstractMethod.returnType instanceof VariableType typeVariable) {
            var typeVars = clazz.variableTypes;
            for (int i = 0, size = typeVars.size(); i < size; i++) {
                if (typeVars.get(i).getSymbol().equals(typeVariable.getSymbol())) {
                    return i;
                }
            }
        }
        return -1;
    }

    public static void modifyLambda(Clazz clazz, ParamDecl param, ParamInfo info) {
        if (info.type instanceof ParamType paramType &&
            paramType.base instanceof ClassType classType &&
            classType.clazz.isAnnotationPresent(FunctionalInterface.class) &&
            param.type instanceof TSParamType tsParamType
        ) {
            val returnIndex = findReturnTypeIndex(clazz);
            if (returnIndex < 0) {
                return;
            }
            val params = new ArrayList<>(tsParamType.params);
            params.set(returnIndex, params.get(returnIndex).contextShield(BaseType.FormatType.RETURN));
            param.type = Types.parameterized(tsParamType.baseType, params);
//            for (int i = 0; i < params.size(); i++) {
//                val p = params.get(i);
//                params.set(i, Types.contextShield(p, returnIndex == i ?
//                    BaseType.FormatType.INPUT :
//                    BaseType.FormatType.RETURN));
//            }
        }
    }

    @Override
    public void transformConstructor(Clazz clazz, ConstructorInfo constructorInfo, ConstructorDecl constructorDecl) {
        for (int i = 0; i < constructorDecl.params.size(); i++) {
            var param = constructorDecl.params.get(i);
            modifyWrapping(param);
            modifyLambda(clazz, param, constructorInfo.params.get(i));
        }
    }

    @Override
    public void transformMethod(Clazz clazz, MethodInfo methodInfo, MethodDecl methodDecl) {
        for (int i = 0; i < methodDecl.params.size(); i++) {
            var param = methodDecl.params.get(i);
            modifyWrapping(param);
            modifyLambda(clazz, param, methodInfo.params.get(i));
        }
    }
}
