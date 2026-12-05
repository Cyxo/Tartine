package tartine.tx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import tartine.dex.DexAnnotation;
import tartine.dex.DexClass;
import tartine.dex.DexMethod;

/**
 * Carries DEX annotations into the JVM class file. Retrofit reads its HTTP
 * verbs off interface methods and Gson reads {@code @SerializedName} off
 * fields, so guests need the real {@code RuntimeVisibleAnnotations}
 * attribute, not just the values the translator happens to inline.
 *
 * <p>DEX system metadata (visibility {@code SYSTEM}) is not a JVM annotation
 * and is skipped, except two carriers: {@code AnnotationDefault}, whose
 * nested annotation becomes each abstract method's {@code AnnotationDefault}
 * attribute (a JDK annotation proxy would otherwise answer {@code null} where
 * Android answers the declared default), and {@code Signature}, whose string
 * parts become the class/member generic-signature attribute Gson needs to
 * resolve {@code List<Foo>} element types (without it every parameterized
 * field deserializes to {@code LinkedTreeMap}). {@code Throws} maps onto the
 * JVM {@code Exceptions} attribute for the same reason, and
 * {@code InnerClass}/{@code EnclosingClass} become the JVM nested-class
 * metadata reflection uses for canonical names.
 */
final class TxAnnotations {

    /** DEX system annotation carrying a generic type signature. */
    private static final String SIGNATURE = "Ldalvik/annotation/Signature;";
    /** DEX system annotation carrying a method's declared exceptions. */
    private static final String THROWS = "Ldalvik/annotation/Throws;";
    /** DEX system annotation describing one nested class. */
    private static final String INNER_CLASS = "Ldalvik/annotation/InnerClass;";
    /** DEX system annotation naming a member class's enclosing class. */
    private static final String ENCLOSING_CLASS =
            "Ldalvik/annotation/EnclosingClass;";
    /** DEX system annotation listing an outer class's member classes. */
    private static final String MEMBER_CLASSES =
            "Ldalvik/annotation/MemberClasses;";

    private TxAnnotations() {
    }

    /** Wraps {@code out} so every visited member gets its DEX annotations. */
    static ClassVisitor annotate(ClassVisitor out, DexClass cls) {
        return annotate(out, cls, type -> null);
    }

    /** Annotation bridge with a dex lookup for MemberClasses metadata. */
    static ClassVisitor annotate(ClassVisitor out, DexClass cls,
            Function<String, DexClass> dexLookup) {
        final Map<String, Object> defaults = defaults(cls);
        final String classSignature = genericSignature(cls.annotations);
        return new ClassVisitor(Opcodes.ASM9, out) {

            @Override
            public void visit(int version, int access, String name,
                    String signature, String superName, String[] interfaces) {
                super.visit(version, access, name,
                        signature != null ? signature : classSignature,
                        superName, interfaces);
                emitNesting(this, cls, dexLookup);
                for (DexAnnotation annotation : cls.annotations) {
                    emit(this, annotation);
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name,
                    String descriptor, String signature, Object value) {
                String fieldSignature = signature;
                FieldVisitor fv;
                DexClass.DexField match = null;
                for (DexClass.DexField field : cls.fields) {
                    if (field.name.equals(name)
                            && field.type.equals(descriptor)) {
                        match = field;
                        break;
                    }
                }
                if (match != null && fieldSignature == null) {
                    fieldSignature = genericSignature(match.annotations);
                }
                fv = super.visitField(access, name, descriptor,
                        fieldSignature, value);
                if (match != null) {
                    for (DexAnnotation annotation : match.annotations) {
                        emit(fv, annotation);
                    }
                }
                return fv;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name,
                    String descriptor, String signature, String[] exceptions) {
                DexMethod method = find(cls, name, descriptor);
                String methodSignature = signature;
                String[] thrown = exceptions;
                if (method != null) {
                    if (methodSignature == null) {
                        methodSignature = genericSignature(method.annotations);
                    }
                    if (thrown == null) {
                        thrown = thrownTypes(method.annotations);
                    }
                }
                MethodVisitor mv = super.visitMethod(access, name, descriptor,
                        methodSignature, thrown);
                if (method == null) {
                    return mv;
                }
                for (DexAnnotation annotation : method.annotations) {
                    emit(mv, annotation);
                }
                for (int index = 0;
                        index < method.parameterAnnotations.size(); index++) {
                    for (DexAnnotation annotation
                            : method.parameterAnnotations.get(index)) {
                        if (annotation.system) {
                            continue;
                        }
                        AnnotationVisitor av = mv.visitParameterAnnotation(
                                index, annotation.type, annotation.visible);
                        if (av != null) {
                            elements(av, annotation.elements);
                            av.visitEnd();
                        }
                    }
                }
                Object defaultValue = defaults.get(name);
                if (defaultValue != null) {
                    AnnotationVisitor av = mv.visitAnnotationDefault();
                    if (av != null) {
                        value(av, null, defaultValue);
                        av.visitEnd();
                    }
                }
                return mv;
            }
        };
    }

    /**
     * Emits the JVM InnerClasses entry for a nested class. Reflection reads
     * this attribute for getSimpleName/getDeclaringClass; without it a member
     * class keeps its binary '$' spelling in getCanonicalName, which breaks
     * libraries such as Realm that derive generated class names from it.
     */
    private static void emitNesting(ClassVisitor cv, DexClass cls,
            Function<String, DexClass> dexLookup) {
        DexAnnotation enclosing = annotation(cls, ENCLOSING_CLASS);
        String outerName = null;
        if (enclosing != null) {
            DexAnnotation.Element value = enclosing.element("value");
            if (value != null
                    && value.value instanceof DexAnnotation.TypeValue type) {
                outerName = TxDescriptors.internal(type.descriptor);
            }
        }
        DexAnnotation inner = annotation(cls, INNER_CLASS);
        if (inner != null) {
            cv.visitInnerClass(TxDescriptors.internal(cls.type), outerName,
                    innerName(cls), innerAccess(cls));
        }

        // The JVM checks that the outer and nested class agree on their
        // InnerClasses entries. DEX carries the outer side in MemberClasses.
        DexAnnotation members = annotation(cls, MEMBER_CLASSES);
        DexAnnotation.Element value = members == null
                ? null : members.element("value");
        if (value == null || !(value.value instanceof List<?> declared)) {
            return;
        }
        for (Object item : declared) {
            if (!(item instanceof DexAnnotation.TypeValue type)) {
                continue;
            }
            DexClass nested = dexLookup.apply(type.descriptor);
            cv.visitInnerClass(TxDescriptors.internal(type.descriptor),
                    TxDescriptors.internal(cls.type),
                    nested == null ? null : innerName(nested),
                    nested == null ? 0 : innerAccess(nested));
        }
    }

    private static DexAnnotation annotation(DexClass cls, String type) {
        for (DexAnnotation annotation : cls.annotations) {
            if (annotation.type.equals(type)) {
                return annotation;
            }
        }
        return null;
    }

    private static String innerName(DexClass cls) {
        DexAnnotation inner = annotation(cls, INNER_CLASS);
        if (inner != null) {
            DexAnnotation.Element name = inner.element("name");
            if (name != null && name.value instanceof String value) {
                return value;
            }
        }
        return null;
    }

    private static int innerAccess(DexClass cls) {
        DexAnnotation inner = annotation(cls, INNER_CLASS);
        if (inner != null) {
            DexAnnotation.Element flags = inner.element("accessFlags");
            if (flags != null && flags.value instanceof Integer value) {
                return value;
            }
        }
        return 0;
    }

    /**
     * The JVM generic signature carried by a DEX {@code Signature} system
     * annotation, or null when the member has none. DEX splits the signature
     * into arbitrary string parts; the JVM attribute is their concatenation.
     */
    private static String genericSignature(List<DexAnnotation> annotations) {
        for (DexAnnotation annotation : annotations) {
            if (!annotation.type.equals(SIGNATURE)) {
                continue;
            }
            DexAnnotation.Element value = annotation.element("value");
            if (value == null || !(value.value instanceof List<?> parts)) {
                return null;
            }
            StringBuilder signature = new StringBuilder();
            for (Object part : parts) {
                signature.append(part);
            }
            return signature.toString();
        }
        return null;
    }

    /** The internal names declared by a DEX {@code Throws} annotation. */
    private static String[] thrownTypes(List<DexAnnotation> annotations) {
        for (DexAnnotation annotation : annotations) {
            if (!annotation.type.equals(THROWS)) {
                continue;
            }
            DexAnnotation.Element value = annotation.element("value");
            if (value == null || !(value.value instanceof List<?> parts)) {
                return null;
            }
            List<String> thrown = new ArrayList<>();
            for (Object part : parts) {
                if (part instanceof DexAnnotation.TypeValue typeValue) {
                    thrown.add(TxDescriptors.internal(typeValue.descriptor));
                }
            }
            return thrown.toArray(new String[0]);
        }
        return null;
    }

    private static DexMethod find(DexClass cls, String name, String desc) {
        for (DexMethod method : cls.methods) {
            if (method.name.equals(name) && desc(method).equals(desc)) {
                return method;
            }
        }
        return null;
    }

    private static String desc(DexMethod method) {
        return "(" + String.join("", method.parameterTypes) + ")"
                + method.returnType;
    }

    /** Default element values declared by an annotation type, keyed by name. */
    private static Map<String, Object> defaults(DexClass cls) {
        for (DexAnnotation annotation : cls.annotations) {
            if (!annotation.type.equals(DexAnnotation.ANNOTATION_DEFAULT)) {
                continue;
            }
            DexAnnotation.Element carrier = annotation.element("value");
            if (carrier == null
                    || !(carrier.value instanceof DexAnnotation nested)) {
                continue;
            }
            Map<String, Object> out = new HashMap<>();
            for (DexAnnotation.Element element : nested.elements) {
                out.put(element.name, element.value);
            }
            return out;
        }
        return Map.of();
    }

    private static void emit(ClassVisitor cv, DexAnnotation annotation) {
        if (annotation.system) {
            return;
        }
        AnnotationVisitor av = cv.visitAnnotation(annotation.type,
                annotation.visible);
        if (av != null) {
            elements(av, annotation.elements);
            av.visitEnd();
        }
    }

    private static void emit(FieldVisitor fv, DexAnnotation annotation) {
        if (annotation.system) {
            return;
        }
        AnnotationVisitor av = fv.visitAnnotation(annotation.type,
                annotation.visible);
        if (av != null) {
            elements(av, annotation.elements);
            av.visitEnd();
        }
    }

    private static void emit(MethodVisitor mv, DexAnnotation annotation) {
        if (annotation.system) {
            return;
        }
        AnnotationVisitor av = mv.visitAnnotation(annotation.type,
                annotation.visible);
        if (av != null) {
            elements(av, annotation.elements);
            av.visitEnd();
        }
    }

    private static void elements(AnnotationVisitor av,
            List<DexAnnotation.Element> elements) {
        for (DexAnnotation.Element element : elements) {
            value(av, element.name, element.value);
        }
    }

    /** Writes one element value, recursing into arrays and sub-annotations. */
    private static void value(AnnotationVisitor av, String name,
            Object value) {
        if (value == DexAnnotation.NULL) {
            av.visit(name, null);
        } else if (value instanceof DexAnnotation.EnumValue enumValue) {
            av.visitEnum(name, enumValue.type, enumValue.name);
        } else if (value instanceof DexAnnotation.TypeValue typeValue) {
            av.visit(name, Type.getType(typeValue.descriptor));
        } else if (value instanceof DexAnnotation nested) {
            AnnotationVisitor child = av.visitAnnotation(name, nested.type);
            if (child != null) {
                elements(child, nested.elements);
                child.visitEnd();
            }
        } else if (value instanceof List<?> list) {
            AnnotationVisitor array = av.visitArray(name);
            if (array != null) {
                for (Object item : list) {
                    value(array, null, item);
                }
                array.visitEnd();
            }
        } else {
            av.visit(name, value);
        }
    }
}
