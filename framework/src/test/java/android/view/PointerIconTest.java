package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** System pointer icons are shared values; TYPE_NULL clears the cursor. */
class PointerIconTest {

    @Test
    void systemIconsAreShared() {
        PointerIcon text = PointerIcon.getSystemIcon(null, PointerIcon.TYPE_TEXT);
        assertSame(text, PointerIcon.getSystemIcon(null, PointerIcon.TYPE_TEXT));
        assertEquals(PointerIcon.TYPE_TEXT, text.getType());
    }

    @Test
    void nullTypeClearsTheIcon() {
        assertNull(PointerIcon.getSystemIcon(null, PointerIcon.TYPE_NULL));
    }

    @Test
    void invalidTypesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PointerIcon.getSystemIcon(null, 42));
    }

    @Test
    void viewsKeepTheirAssignedIcon() {
        View view = new View(null);
        assertNull(view.getPointerIcon());
        PointerIcon hand = PointerIcon.getSystemIcon(null, PointerIcon.TYPE_HAND);
        view.setPointerIcon(hand);
        assertSame(hand, view.getPointerIcon());
        assertSame(hand, view.onResolvePointerIcon(null, 0));
    }
}
