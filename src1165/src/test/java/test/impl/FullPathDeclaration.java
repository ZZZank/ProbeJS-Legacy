package test.impl;

import zzzank.probejs.lang.java.clazz.ClassPath;
import zzzank.probejs.lang.typescript.Declaration;

/// always format a [ClassPath] as its full string representation ([ClassPath#getFirstValidPath()])
public class FullPathDeclaration extends Declaration {
    public static final Declaration INSTANCE = new FullPathDeclaration();

    @Override
    protected String computeSymbol(ClassPath path) {
        return path.getFirstValidPath();
    }

    @Override
    public String getSymbol(ClassPath path) {
        return path.getFirstValidPath();
    }
}
