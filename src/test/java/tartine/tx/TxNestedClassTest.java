package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import tartine.dex.DexAnnotation;
import tartine.dex.DexClass;

/** DEX nested-class metadata becomes JVM reflection metadata. */
class TxNestedClassTest {
    @Test
    void memberClassHasItsJavaCanonicalName() throws Exception {
        DexClass innerDex = new DexClass("Ltest/Outer$Inner;", 0,
                "Ljava/lang/Object;", List.of(), List.of(), List.of(),
                List.of(new DexAnnotation("Ldalvik/annotation/InnerClass;",
                                false, true, List.of(
                                        new DexAnnotation.Element(
                                                "accessFlags", 0x0a),
                                        new DexAnnotation.Element(
                                                "name", "Inner"))),
                        new DexAnnotation("Ldalvik/annotation/EnclosingClass;",
                                false, true, List.of(
                                        new DexAnnotation.Element("value",
                                                new DexAnnotation.TypeValue(
                                                        "Ltest/Outer;"))))));
        DexClass outerDex = new DexClass("Ltest/Outer;", 0,
                "Ljava/lang/Object;", List.of(), List.of(), List.of(),
                List.of(new DexAnnotation("Ldalvik/annotation/MemberClasses;",
                        false, true, List.of(new DexAnnotation.Element("value",
                                List.of(new DexAnnotation.TypeValue(
                                        "Ltest/Outer$Inner;")))))));
        Map<String, DexClass> dexClasses = Map.of(
                "Ltest/Outer;", outerDex, "Ltest/Outer$Inner;", innerDex);
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("test.Outer", classBytes(outerDex, dexClasses));
        classes.put("test.Outer$Inner", classBytes(innerDex, dexClasses));

        ClassLoader loader = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> findClass(String name)
                    throws ClassNotFoundException {
                byte[] bytes = classes.get(name);
                if (bytes == null) {
                    throw new ClassNotFoundException(name);
                }
                return defineClass(name, bytes, 0, bytes.length);
            }
        };
        Class<?> inner = loader.loadClass("test.Outer$Inner");

        assertEquals("Inner", inner.getSimpleName());
        assertEquals("test.Outer.Inner", inner.getCanonicalName());
        assertEquals(loader.loadClass("test.Outer"), inner.getDeclaringClass());
    }

    private static byte[] classBytes(DexClass dexClass,
            Map<String, DexClass> dexClasses) {
        ClassWriter writer = new ClassWriter(0);
        ClassVisitor visitor = TxAnnotations.annotate(writer, dexClass,
                dexClasses::get);
        visitor.visit(Opcodes.V21, dexClass.accessFlags,
                dexClass.type.substring(1, dexClass.type.length() - 1), null,
                "java/lang/Object", null);
        visitor.visitEnd();
        return writer.toByteArray();
    }
}
