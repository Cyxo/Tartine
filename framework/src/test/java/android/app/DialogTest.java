package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewRootImpl;
import android.view.WindowManager;
import android.window.OnBackInvokedDispatcher;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Dialog window wiring and activity-decor presentation. */
class DialogTest {

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void dialogIsItsOwnWindowCallback() {
        Dialog dialog = new Dialog(new Context());

        assertSame(dialog, dialog.getWindow().getCallback());
    }

    @Test
    void dialogDimsBehindItsWindowByDefault() {
        Dialog dialog = new Dialog(new Context());
        WindowManager.LayoutParams attrs = dialog.getWindow().getAttributes();

        assertTrue((attrs.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0);
        assertEquals(0.5f, attrs.dimAmount);
    }

    @Test
    void explicitThemeScopesTheDialogContextAndInflater() {
        Context base = new Context();
        Dialog dialog = new Dialog(base, 123);

        assertNotSame(base, dialog.getContext());
        assertEquals(123, ((android.app.ContextThemeWrapper) dialog.getContext())
                .getThemeResId());
        assertNotSame(base.getSystemService(Context.LAYOUT_INFLATER_SERVICE),
                dialog.getLayoutInflater());
        assertSame(dialog.getContext(), dialog.getLayoutInflater().getContext());
        assertSame(dialog.getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE),
                dialog.getLayoutInflater());
    }

    @Test
    void ownerActivityIsRetained() {
        Dialog dialog = new Dialog(new Context());
        Activity owner = new Activity();

        dialog.setOwnerActivity(owner);

        assertSame(owner, dialog.getOwnerActivity());
    }

    @Test
    void cancelDismissesWithoutCancelListener() {
        Dialog dialog = new Dialog(new Context());
        dialog.show();

        dialog.cancel();

        assertFalse(dialog.isShowing());
    }

    @Test
    void backKeyUsesTheDialogsInvokedCallbackQueue() {
        Dialog dialog = new Dialog(new Context());
        AtomicInteger calls = new AtomicInteger();
        OnBackInvokedDispatcher dispatcher = dialog.getOnBackInvokedDispatcher();
        dispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, calls::incrementAndGet);

        assertTrue(dialog.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)));

        assertEquals(1, calls.get());
        assertSame(dispatcher, dialog.getOnBackInvokedDispatcher());
    }

    @Test
    void presentedDialogReceivesBackBeforeItsOwnerActivity() {
        Activity activity = new Activity();
        ViewGroup activityDecor = (ViewGroup) activity.getWindow().getDecorView();
        ViewRootImpl root = new ViewRootImpl(activity);
        root.setView(activityDecor);
        activity.setContentView(new View(activity));
        Dialog dialog = new Dialog(activity);
        dialog.setContentView(new View(activity));
        dialog.show();

        assertTrue(root.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)));

        assertFalse(dialog.isShowing());
        assertFalse(activity.isFinishing());
    }

    @Test
    void showAttachesAndDismissDetachesTheDialogDecor() {
        Activity activity = new Activity();
        ViewGroup activityDecor = (ViewGroup) activity.getWindow().getDecorView();
        ViewRootImpl root = new ViewRootImpl(activity);
        root.setView(activityDecor);
        activity.setContentView(new View(activity));
        Dialog dialog = new Dialog(activity);
        dialog.setContentView(new View(activity));

        dialog.show();

        View dialogDecor = dialog.getWindow().getDecorView();
        assertTrue(dialog.isShowing());
        assertEquals(2, activityDecor.getChildCount());
        assertSame(dialogDecor, activityDecor.getChildAt(1));

        dialog.hide();
        assertFalse(dialog.isShowing());
        assertEquals(2, activityDecor.getChildCount());

        dialog.show();
        assertTrue(dialog.isShowing());
        assertEquals(2, activityDecor.getChildCount());

        dialog.getWindow().setLayout(320, 240);
        assertEquals(320, dialogDecor.getLayoutParams().width);
        assertEquals(240, dialogDecor.getLayoutParams().height);

        dialog.dismiss();
        assertFalse(dialog.isShowing());
        assertEquals(1, activityDecor.getChildCount());
    }
}
