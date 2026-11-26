package zzzank.probejs.lang.transpiler.transformation;

import lombok.val;
import zzzank.probejs.lang.java.clazz.Clazz;
import zzzank.probejs.lang.java.clazz.members.ConstructorInfo;
import zzzank.probejs.lang.java.clazz.members.FieldInfo;
import zzzank.probejs.lang.java.clazz.members.MethodInfo;
import zzzank.probejs.lang.transpiler.TypeConverter;
import zzzank.probejs.lang.typescript.code.member.ClassDecl;
import zzzank.probejs.lang.typescript.code.member.ConstructorDecl;
import zzzank.probejs.lang.typescript.code.member.FieldDecl;
import zzzank.probejs.lang.typescript.code.member.MethodDecl;
import zzzank.probejs.utils.Asser;

/**
 * @author ZZZank
 */
public final class TransformerSequence implements ClassTransformer {
    private final ClassTransformer[] transformers;

    public TransformerSequence(ClassTransformer[] transformers) {
        this.transformers = Asser.tNotNullAll(transformers.clone(), "transformers");
    }

    @Override
    public void transform(Clazz clazz, ClassDecl decl, TypeConverter typeConverter) {
        for (val transformer : transformers) {
            transformer.transform(clazz, decl, typeConverter);
        }
    }

    @Override
    public void transformConstructor(Clazz clazz, ConstructorInfo info, ConstructorDecl decl, TypeConverter typeConverter) {
        for (val transformer : transformers) {
            transformer.transformConstructor(clazz, info, decl, typeConverter);
        }
    }

    @Override
    public void transformField(Clazz clazz, FieldInfo info, FieldDecl decl, TypeConverter typeConverter) {
        for (val transformer : transformers) {
            transformer.transformField(clazz, info, decl, typeConverter);
        }
    }

    @Override
    public void transformMethod(Clazz clazz, MethodInfo info, MethodDecl decl, TypeConverter typeConverter) {
        for (val transformer : transformers) {
            transformer.transformMethod(clazz, info, decl, typeConverter);
        }
    }
}
