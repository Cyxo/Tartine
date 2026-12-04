package tartine.tx;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * and is skipped, except {@code Ldalvik/annotation/AnnotationDefault;}: its
 * nested annotation carries the annotation type's element defaults, which
 * become each abstract method's {@code AnnotationDefault} attribute. Without
 * it a JDK annotation proxy would answer {@code null} where Android answers
 * the declared default (Gson's {@code alternate()}, Retrofit's {@code value}).
 */
final class TxAnnotations {

    private TxAnnotations() {
    }

    /** Wraps {@code out} so every visited member gets its DEX annotations. */
    static ClassVisitor annotate(ClassVisitor out, DexClass cls) {
        final Map<String, Object> defaults = defaults(cls);
        return new ClassVisitor(Opcodes.ASM9, out) {

            @Override
            public void visit(int version, int access, String name,
                    String signature, String superName, String[] interfaces) {
                super.visit(version, access, name, signature, superName,
                        interfaces);
                for (DexAnnotation annotation : cls.annotations) {
                    emit(this, annotation);
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name,
                    String descriptor, String signature, Object value) {
                FieldVisitor fv = super.visitField(access, name, descriptor,
                        signature, value);
                for (DexClass.DexField field : cls.fields) {
                    if (!field.name.equals(name)
                            || !field.type.equals(descriptor)) {
                        continue;
                    }
                    for (DexAnnotation annotation : field.annotations) {
                        emit(fv, annotation);
                    }
                    break;
                }
                return fv;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name,
                    String descriptor, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, descriptor,
                        signature, exceptions);
                DexMethod method = find(cls, name, descriptor);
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
