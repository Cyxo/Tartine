package android.view.inputmethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.view.View;
import org.junit.jupiter.api.Test;

/** The desktop IME keeps served-view and soft-input visibility state. */
class InputMethodManagerTest {

    @Test
    void contextHandsOutOneManager() {
        Context context = new Context();
        Object service = context.getSystemService(Context.INPUT_METHOD_SERVICE);
        assertNotNull(service);
        assertSame(service, context.getSystemService(Context.INPUT_METHOD_SERVICE));
        assertEquals(Context.INPUT_METHOD_SERVICE,
                context.getSystemServiceName(InputMethodManager.class));
    }

    @Test
    void showSoftInputServesTheView() {
        InputMethodManager manager = new InputMethodManager();
        View view = new View(null);
        assertFalse(manager.isActive());
        assertTrue(manager.showSoftInput(view, 0));
        assertTrue(manager.isActive(view));
        assertTrue(manager.isActive());
        assertTrue(manager.isAcceptingText());
        assertFalse(manager.isActive(new View(null)));
    }

    @Test
    void hideAndToggleTrackVisibility() {
        InputMethodManager manager = new InputMethodManager();
        View view = new View(null);
        manager.showSoftInput(view, 0);
        assertTrue(manager.hideSoftInputFromWindow(null, 0));
        manager.toggleSoftInputFromWindow(null, 0, 0);
        assertTrue(manager.isActive(view));
        manager.restartInput(new View(null));
        assertFalse(manager.isActive(view));
    }
}
