package tartine.dex;

import com.android.tools.smali.dexlib2.AnnotationVisibility;
import com.android.tools.smali.dexlib2.iface.Annotation;
import com.android.tools.smali.dexlib2.iface.AnnotationElement;
import com.android.tools.smali.dexlib2.iface.value.AnnotationEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.ArrayEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.BooleanEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.ByteEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.CharEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.DoubleEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.EncodedValue;
import com.android.tools.smali.dexlib2.iface.value.EnumEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.FloatEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.IntEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.LongEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.NullEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.ShortEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue;
import com.android.tools.smali.dexlib2.iface.value.TypeEncodedValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * One annotation in our own model: its type descriptor, whether it is
 * runtime-visible, and its element values. Values are boxed Java
 * primitives/String for the scalar kinds, a {@link String} descriptor for a
 * class literal, an {@link EnumValue} for an enum constant, a nested
 * {@link DexAnnotation} for a sub-annotation, a {@link List} for an array and
 * {@link #NULL} for an explicit null.
 */
public final class DexAnnotation {

    /** An enum constant: its declaring type descriptor and constant name. */
    public static final class EnumValue {
        public final String type;
        public final String name;

        public EnumValue(String type, String name) {
            this.type = type;
            this.name = name;
        }
    }

    /** A class literal: the referenced type's descriptor. */
    public static final class TypeValue {
        public final String descriptor;

        public TypeValue(String descriptor) {
            this.descriptor = descriptor;
        }
    }

    /** Marker for an explicit {@code null} element value. */
    public static final Object NULL = new Object();

    /** DEX's system annotation carrying an annotation type's defaults. */
    public static final String ANNOTATION_DEFAULT =
            "Ldalvik/annotation/AnnotationDefault;";

    public final String type;
    /** True for DEX runtime visibility (JVM RuntimeVisibleAnnotations). */
    public final boolean visible;
    /** True for DEX system metadata (never a JVM annotation attribute). */
    public final boolean system;
    public final List<Element> elements;

    /** One name/value pair; the value follows the model documented above. */
    public static final class Element {
        public final String name;
        public final Object value;

        public Element(String name, Object value) {
            this.name = name;
            this.value = value;
        }
    }

    /** Builds a non-system annotation of {@code type} with its elements. */
    public DexAnnotation(String type, boolean visible, List<Element> elements) {
        this(type, visible, false, elements);
    }

    /** Builds an annotation with its DEX visibility flags. */
    public DexAnnotation(String type, boolean visible, boolean system,
            List<Element> elements) {
        this.type = type;
        this.visible = visible;
        this.system = system;
        this.elements = Collections.unmodifiableList(new ArrayList<>(elements));
    }

    /** The element named {@code name}, or null when the annotation lacks it. */
    public Element element(String name) {
        for (Element element : elements) {
            if (element.name.equals(name)) {
                return element;
            }
        }
        return null;
    }

    /** Converts a dexlib2 annotation set to our model, in declaration order. */
    static List<DexAnnotation> from(
            Set<? extends Annotation> annotations) {
        List<DexAnnotation> out = new ArrayList<>();
        if (annotations == null) {
            return out;
        }
        for (Annotation annotation : annotations) {
            out.add(from(annotation));
        }
        return out;
    }

    /** Converts one dexlib2 annotation, including nested values. */
    public static DexAnnotation from(Annotation annotation) {
        List<Element> elements = new ArrayList<>();
        for (AnnotationElement element : annotation.getElements()) {
            elements.add(new Element(element.getName(),
                    value(element.getValue())));
        }
        return new DexAnnotation(annotation.getType(),
                annotation.getVisibility() == AnnotationVisibility.RUNTIME,
                annotation.getVisibility() == AnnotationVisibility.SYSTEM,
                elements);
    }

    /** Converts a sub-annotation value (no visibility of its own). */
    private static DexAnnotation nested(AnnotationEncodedValue value) {
        List<Element> elements = new ArrayList<>();
        for (AnnotationElement element : value.getElements()) {
            elements.add(new Element(element.getName(),
                    value(element.getValue())));
        }
        return new DexAnnotation(value.getType(), true, false, elements);
    }

    /** Boxes a dexlib2 EncodedValue into the model's value representation. */
    private static Object value(EncodedValue ev) {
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
        if (ev instanceof TypeEncodedValue v) {
            return new TypeValue(v.getValue());
        }
        if (ev instanceof EnumEncodedValue v) {
            return new EnumValue(v.getValue().getType(),
                    v.getValue().getName());
        }
        if (ev instanceof ArrayEncodedValue v) {
            List<Object> items = new ArrayList<>();
            for (EncodedValue item : v.getValue()) {
                items.add(value(item));
            }
            return items;
        }
        if (ev instanceof AnnotationEncodedValue v) {
            return nested(v);
        }
        if (ev instanceof NullEncodedValue) {
            return NULL;
        }
        // Method handles/proto references have no JVM annotation equivalent;
        // they cannot appear in a real annotation, so a null keeps the class
        // loadable instead of failing the whole translation.
        return NULL;
    }
}
