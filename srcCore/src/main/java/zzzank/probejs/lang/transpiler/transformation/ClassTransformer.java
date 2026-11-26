package zzzank.probejs.lang.transpiler.transformation;

import zzzank.probejs.lang.java.clazz.Clazz;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.transpiler.TypeConverter;
import zzzank.probejs.lang.typescript.code.member.ClassDecl;
import zzzank.probejs.lang.typescript.code.member.ConstructorDecl;
import zzzank.probejs.lang.typescript.code.member.FieldDecl;
import zzzank.probejs.lang.typescript.code.member.MethodDecl;

public interface ClassTransformer {
    ClassTransformer NO_OP = new ClassTransformer() {};

    default void transform(Clazz clazz, ClassDecl classDecl) {
    }

    default void transform(Clazz clazz, ClassDecl decl, TypeConverter typeConverter) {
        transform(clazz, decl);
    }

    default void transformMethod(Clazz clazz, MethodInfo methodInfo, MethodDecl methodDecl) {
    }

    default void transformMethod(Clazz clazz, MethodInfo info, MethodDecl decl, TypeConverter typeConverter) {
        transformMethod(clazz, info, decl);
    }

    default void transformConstructor(Clazz clazz, ConstructorInfo constructorInfo, ConstructorDecl constructorDecl) {
    }

    default void transformConstructor(Clazz clazz, ConstructorInfo info, ConstructorDecl decl, TypeConverter typeConverter) {
        transformConstructor(clazz, info, decl);
    }

    default void transformField(Clazz clazz, FieldInfo fieldInfo, FieldDecl fieldDecl) {
    }

    default void transformField(Clazz clazz, FieldInfo info, FieldDecl decl, TypeConverter typeConverter) {
        transformField(clazz, info, decl);
    }
}
