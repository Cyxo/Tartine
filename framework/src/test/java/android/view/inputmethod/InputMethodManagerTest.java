package android.view.inputmethod;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
    void commitsTextToTheServedConnection() {
        InputMethodManager manager = new InputMethodManager();
        java.util.List<CharSequence> commits = new java.util.ArrayList<>();
        View view = new View(null) {
            @Override
            public InputConnection onCreateInputConnection(EditorInfo info) {
                return (InputConnection) java.lang.reflect.Proxy
                        .newProxyInstance(getClass().getClassLoader(),
                                new Class<?>[] {InputConnection.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("commitText")) {
                                        commits.add((CharSequence) args[0]);
                                        return true;
                                    }
                                    return method.getReturnType() == boolean.class
                                            ? false : null;
                                });
            }
        };
        assertTrue(manager.showSoftInput(view, 0));
        assertTrue(manager.tartineCommitText("a"));
        assertEquals(1, commits.size());
        assertEquals("a", commits.get(0).toString());
    }

    @Test
    void selectionUpdatesOnlyComeFromTheServedView() {
        InputMethodManager manager = new InputMethodManager();
        View view = new View(null);
        manager.showSoftInput(view, 0);

        manager.updateSelection(new View(null), 9, 9, 8, 9);
        assertArrayEquals(new int[] {0, 0, 0, 0}, manager.tartineSelection());
        manager.updateSelection(view, 2, 4, 1, 3);
        assertArrayEquals(new int[] {2, 4, 1, 3}, manager.tartineSelection());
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
