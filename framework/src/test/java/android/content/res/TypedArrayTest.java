package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.util.TypedValue;
import org.junit.jupiter.api.Test;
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
