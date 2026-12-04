package tartine.dex;

import com.android.tools.smali.dexlib2.AccessFlags;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Field;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.value.BooleanEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.ByteEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.CharEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.DoubleEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.EncodedValue;
import com.android.tools.smali.dexlib2.iface.value.FloatEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.IntEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.LongEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.ShortEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One class in our own model. */
public final class DexClass {
    /** One field: instance state lives here; statics live in interpreter statics. */
    public static final class DexField {
        public final String name;
        public final String type;
        public final int accessFlags;
        /**
         * DEX static-field initial value (dex {@code static_values_off},
         * via dexlib2 Field#getInitialValue), pre-boxed to its Java value
         * (Integer/Long/String/...); null when the dex carries none. Java
         * folds it into the class's ConstantValue attribute for static
         * final primitives/strings so {@code R.id.*} ints resolve without
         * <clinit> bytecode (DEX applies these before <clinit> too).
         */
        public final Object initialValue;
        /** Runtime-visible/invisible annotations on the field. */
        public final List<DexAnnotation> annotations;

        /** Builds a field entry, including its dex static initial value (nullable). */
        public DexField(String name, String type, int accessFlags, Object initialValue) {
            this(name, type, accessFlags, initialValue, List.of());
        }

        /** Builds a field entry with its annotations. */
        public DexField(String name, String type, int accessFlags,
                Object initialValue, List<DexAnnotation> annotations) {
            this.name = name;
            this.type = type;
            this.accessFlags = accessFlags;
            this.initialValue = initialValue;
            this.annotations = Collections.unmodifiableList(
                    new ArrayList<>(annotations));
        }
    }

    /** Type descriptor, e.g. {@code Ltest/Hello;}. */
    public final String type;
    /** Class-level access flags from the dex {@code class_def_item}. */
    public final int accessFlags;
    /** Superclass descriptor, or null (only {@code Ljava/lang/Object;}). */
    public final String superclass;
    public final List<String> interfaces;
    public final List<DexMethod> methods;
    public final List<DexField> fields;
    /** Class-level annotations (including DEX's AnnotationDefault carrier). */
    public final List<DexAnnotation> annotations;

    /** Builds a parsed class with its members; lists are defensively copied. */
    public DexClass(String type, int accessFlags, String superclass,
            List<String> interfaces, List<DexMethod> methods, List<DexField> fields) {
        this(type, accessFlags, superclass, interfaces, methods, fields,
                List.of());
    }

    /** Builds a parsed class with its members and class annotations. */
    public DexClass(String type, int accessFlags, String superclass,
            List<String> interfaces, List<DexMethod> methods,
            List<DexField> fields, List<DexAnnotation> annotations) {
        this.type = type;
        this.accessFlags = accessFlags;
        this.superclass = superclass;
        this.interfaces = Collections.unmodifiableList(new ArrayList<>(interfaces));
        this.methods = Collections.unmodifiableList(new ArrayList<>(methods));
        this.fields = Collections.unmodifiableList(new ArrayList<>(fields));
        this.annotations = Collections.unmodifiableList(
                new ArrayList<>(annotations));
    }

    /** True when any field is per-instance state (not static). */
    public boolean hasInstanceFields() {
        for (DexField field : fields) {
            if ((field.accessFlags & AccessFlags.STATIC.getValue()) == 0) {
                return true;
            }
        }
        return false;
    }

    /** First method with the given name, or null. */
    public DexMethod method(String name) {
        for (DexMethod method : methods) {
            if (method.name.equals(name)) {
                return method;
            }
        }
        return null;
    }

    static DexClass from(ClassDef classDef) {
        List<DexMethod> methods = new ArrayList<>();
        for (Method method : classDef.getMethods()) {
            methods.add(DexMethod.from(classDef, method));
        }
        List<String> interfaces = new ArrayList<>(classDef.getInterfaces());
        List<DexField> fields = new ArrayList<>();
        for (Field field : classDef.getFields()) {
            fields.add(new DexField(field.getName(), field.getType(),
                    field.getAccessFlags(), javaInitialValue(field.getInitialValue()),
                    DexAnnotation.from(field.getAnnotations())));
        }
        return new DexClass(classDef.getType(), classDef.getAccessFlags(),
                classDef.getSuperclass(), interfaces, methods, fields,
                DexAnnotation.from(classDef.getAnnotations()));
    }

    /**
     * Boxes a dexlib2 EncodedValue into its Java constant representative
     * for the classfile ConstantValue attribute. Arrays/enums/type/method
     * refs cannot be ConstantValues — they answer null (the loader seeds
     * nothing; the guest's <clinit> keeps owning any runtime setup for
     * those, exactly as today's no-value path behaves).
     */
    private static Object javaInitialValue(
            EncodedValue ev) {
        if (ev instanceof IntEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof LongEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof ShortEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof ByteEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof CharEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof FloatEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof DoubleEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof BooleanEncodedValue v) {
            return v.getValue();
        }
        if (ev instanceof StringEncodedValue v) {
            return v.getValue();
        }
        return null;
    }
}
