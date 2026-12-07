package android.view.autofill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * AutofillValue value semantics: one typed value per instance, exact
 * equality/hash and type-checked getters.
 */
class AutofillValueTest {

    @Test
    void carriesText() {
        AutofillValue value = AutofillValue.forText("hello");
        assertTrue(value.isText());
        assertEquals("hello", value.getTextValue().toString());
    }

    @Test
    void carriesDate() {
        AutofillValue value = AutofillValue.forDate(1_700_000_000_000L);
        assertTrue(value.isDate());
        assertEquals(1_700_000_000_000L, value.getDateValue());
    }

    @Test
    void carriesToggle() {
        AutofillValue value = AutofillValue.forToggle(true);
        assertTrue(value.isToggle());
        assertTrue(value.getToggleValue());
    }

    @Test
    void carriesListIndex() {
        AutofillValue value = AutofillValue.forList(3);
        assertTrue(value.isList());
        assertEquals(3, value.getListValue());
    }

    @Test
    void nullTextIsAllowed() {
        assertTrue(AutofillValue.forText(null).isText());
        assertEquals(null, AutofillValue.forText(null).getTextValue());
    }

    @Test
    void rejectsMismatchedGetters() {
        AutofillValue text = AutofillValue.forText("x");
        assertThrows(IllegalStateException.class, text::getDateValue);
        assertThrows(IllegalStateException.class, text::getToggleValue);
        assertThrows(IllegalStateException.class, text::getListValue);

        AutofillValue list = AutofillValue.forList(0);
        assertFalse(list.isText());
        assertThrows(IllegalStateException.class, list::getTextValue);
    }

    @Test
    void rejectsNegativeListIndexes() {
        assertThrows(IllegalArgumentException.class,
                () -> AutofillValue.forList(-1));
    }

    @Test
    void equalityAndHashFollowTheTypeAndValue() {
        assertEquals(AutofillValue.forText("a"), AutofillValue.forText("a"));
        assertEquals(AutofillValue.forText("a").hashCode(),
                AutofillValue.forText("a").hashCode());
        assertNotEquals(AutofillValue.forText("a"), AutofillValue.forText("b"));
        assertNotEquals(AutofillValue.forList(1), AutofillValue.forToggle(true));
        assertNotEquals(AutofillValue.forDate(1L), AutofillValue.forList(1));
    }
}
