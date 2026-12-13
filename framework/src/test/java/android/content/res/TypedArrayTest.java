package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.util.TypedValue;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.ResValue;

/**
 * {@code TypedArray.hasValue}/{@code hasValueOrEmpty} follow AOSP: a value
 * counts only when its type is not {@code TYPE_NULL}, while an explicit
 * {@code @empty} ({@code TYPE_NULL}/{@code DATA_NULL_EMPTY}) is present but
 * valueless. Material's {@code MaterialButtonHelper} depends on the
 * distinction to tell an app-supplied {@code android:background} from the
 * {@code @empty} placeholder its own style sets.
 */
class TypedArrayTest {

    private static final int ATTR_A = 0x01010000;
    private static final int ATTR_B = 0x01010001;
    private static final int ATTR_C = 0x01010002;
    private static final int ATTR_D = 0x01010003;

    private static TypedArray array(ResValue... values) {
        int[] attrs = {ATTR_A, ATTR_B, ATTR_C, ATTR_D};
        return new TypedArray(null, null, attrs, values);
    }

    @Test
    void getValueResolvesFlatColorReferenceButKeepsComplexReferences() {
        int flat = 0x7F060001;
        int selector = 0x7F060002;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(flat, new ResValue(TypedValue.TYPE_INT_COLOR_ARGB8,
                0xFFFFFFFF, null, flat));
        host.putValue(selector, FakeAppResourceHost.text("res/color/sel.xml"));
        AppResources.install(host);
        try {
            Resources resources = new Resources();
            TypedArray array = new TypedArray(resources, null,
                    new int[] {ATTR_A, ATTR_B}, new ResValue[] {
                            new ResValue(TypedValue.TYPE_REFERENCE, flat, null, flat),
                            new ResValue(TypedValue.TYPE_REFERENCE, selector,
                                    null, selector)});

            TypedValue out = new TypedValue();
            assertTrue(array.getValue(0, out));
            assertEquals(TypedValue.TYPE_INT_COLOR_ARGB8, out.type,
                    "a flat-color reference resolves to its ARGB value");
            assertEquals(0xFFFFFFFF, out.data);

            assertTrue(array.getValue(1, out));
            assertEquals(TypedValue.TYPE_REFERENCE, out.type,
                    "an XML/complex color reference stays a reference");
            assertEquals(selector, out.data);
        } finally {
            AppResources.install(null);
        }
    }

    @Test
    void drawableAttributeResolvesThroughTheTheme() {
        int style = 0x7F150001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putStyleAttribute(style, ATTR_A,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xFF778899));
        AppResources.install(host);
        try {
            android.content.Context context = new android.content.Context();
            context.getTheme().applyStyle(style, true);
            TypedArray array = new TypedArray(new Resources(),
                    context.getTheme(), new int[] {ATTR_A},
                    new ResValue[] {new ResValue(TypedValue.TYPE_ATTRIBUTE,
                            ATTR_A, null, 0)});

            android.graphics.drawable.Drawable drawable = array.getDrawable(0);

            assertTrue(drawable
                    instanceof android.graphics.drawable.ColorDrawable);
            assertEquals(0xFF778899,
                    ((android.graphics.drawable.ColorDrawable) drawable)
                            .getColor());
        } finally {
            AppResources.install(null);
        }
    }

    @Test
    void attributeValueHasNoResourceId() {
        TypedArray array = array(new ResValue(TypedValue.TYPE_ATTRIBUTE,
                0x0101009A, null, 0));

        assertEquals(0, array.getResourceId(0, 0));
    }

    @Test
    void themeAttributeResourceIdResolvesThroughTheTheme() {
        int style = 0x7F150001;
        int appearance = 0x7F160002;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putStyleAttribute(style, ATTR_A,
                new ResValue(TypedValue.TYPE_REFERENCE, appearance, null,
                        appearance));
        AppResources.install(host);
        try {
            android.content.Context context = new android.content.Context();
            context.getTheme().applyStyle(style, true);
            TypedArray array = new TypedArray(new Resources(),
                    context.getTheme(), new int[] {ATTR_A},
                    new ResValue[] {new ResValue(TypedValue.TYPE_ATTRIBUTE,
                            ATTR_A, null, 0)});

            assertEquals(appearance, array.getResourceId(0, 0),
                    "textAppearance=?attr/... names a style resource");
        } finally {
            AppResources.install(null);
        }
    }

    @Test
    void unresolvedAttributeHasNoValue() {
        TypedArray array = array(null, null, null, null);

        assertFalse(array.hasValue(0));
        assertFalse(array.hasValueOrEmpty(0));
        assertEquals(TypedValue.TYPE_NULL, array.getType(0));
    }

    @Test
    void emptyReadsAsPresentButValueless() {
        ResValue empty = new ResValue(TypedValue.TYPE_NULL,
                TypedValue.DATA_NULL_EMPTY, null, 0);
        TypedArray array = array(empty, null, null, null);

        assertFalse(array.hasValue(0),
                "@empty must not read as an app-supplied value");
        assertTrue(array.hasValueOrEmpty(0),
                "but it is an explicit present marker");
    }

    @Test
    void undefinedNullIsIndistinguishableFromUnset() {
        ResValue undefined = new ResValue(TypedValue.TYPE_NULL,
                TypedValue.DATA_NULL_UNDEFINED, null, 0);
        TypedArray array = array(undefined, null, null, null);

        assertFalse(array.hasValue(0));
        assertFalse(array.hasValueOrEmpty(0));
    }

    @Test
    void resolvedValueCountsAsPresent() {
        ResValue reference = new ResValue(TypedValue.TYPE_REFERENCE, 0x7F020000,
                null, 0x7F020000);
        ResValue attribute = new ResValue(TypedValue.TYPE_ATTRIBUTE, 0x01010000,
                null, 0);
        TypedArray array = array(reference, attribute, null, null);

        assertTrue(array.hasValue(0));
        assertTrue(array.hasValueOrEmpty(0));
        assertTrue(array.hasValue(1));
        assertTrue(array.hasValueOrEmpty(1));
    }

    @Test
    void stringReferenceResolvesToItsResourceText() {
        int stringId = 0x7F020000;
        Resources resources = new Resources() {
            @Override
            public String getString(int id) {
                assertEquals(stringId, id);
                return "example.BottomSheetBehavior";
            }
        };
        ResValue reference = new ResValue(TypedValue.TYPE_REFERENCE, stringId,
                null, stringId);
        TypedArray array = new TypedArray(resources, null,
                new int[] {ATTR_A}, new ResValue[] {reference});

        assertEquals("example.BottomSheetBehavior", array.getString(0));
        assertEquals("example.BottomSheetBehavior", array.getText(0));
    }

    @Test
    void dimensionReferencesResolveThroughResources() {
        int dimensionId = 0x7F020001;
        Resources resources = new Resources() {
            @Override
            public float getDimension(int id) {
                assertEquals(dimensionId, id);
                return 32.0f;
            }

            @Override
            public int getDimensionPixelOffset(int id) {
                assertEquals(dimensionId, id);
                return 33;
            }

            @Override
            public int getDimensionPixelSize(int id) {
                assertEquals(dimensionId, id);
                return 34;
            }
        };
        ResValue reference = new ResValue(TypedValue.TYPE_REFERENCE, dimensionId,
                null, dimensionId);
        TypedArray array = new TypedArray(resources, null,
                new int[] {ATTR_A, ATTR_B, ATTR_C, ATTR_D},
                new ResValue[] {reference, reference, reference, reference});

        assertEquals(32.0f, array.getDimension(0, 0.0f));
        assertEquals(33, array.getDimensionPixelOffset(1, 0));
        assertEquals(34, array.getDimensionPixelSize(2, 0));
        assertEquals(34, array.getLayoutDimension(3, 0));
    }

    @Test
    void emptyCountsInTheIndexList() {
        // AOSP getIndexCount lists every attribute the style/app defined,
        // including @empty (an explicit indicator).
        ResValue empty = new ResValue(TypedValue.TYPE_NULL,
                TypedValue.DATA_NULL_EMPTY, null, 0);
        TypedArray array = array(null, empty, null, null);

        assertEquals(1, array.getIndexCount());
        assertEquals(1, array.getIndex(0));
    }
}
