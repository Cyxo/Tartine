package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import org.junit.jupiter.api.Test;

/** Popup windows attach as positioned application panels of the owner decor. */
class PopupWindowTest {

    @Test
    void popupAddsPositionedPanelAndRemovesOnDismiss() {
        Activity activity = new Activity();
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        View content = new View(activity);
        PopupWindow popup = new PopupWindow(content, 100, 50);
        popup.setFocusable(true);

        popup.showAtLocation(decor, Gravity.TOP | Gravity.LEFT, 30, 40);

        assertTrue(popup.isShowing());
        assertSame(content, decor.getChildAt(decor.getChildCount() - 1));
        WindowManager.LayoutParams params =
                (WindowManager.LayoutParams) content.getLayoutParams();
        assertEquals(30, params.x);
        assertEquals(40, params.y);
        assertEquals(100, params.width);
        assertEquals(50, params.height);
        assertTrue((params.flags & WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                == 0, "a focusable popup is not marked not-focusable");

        decor.measure(View.MeasureSpec.makeMeasureSpec(200,
                View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200,
                        View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 200, 200);
        assertEquals(30, content.getLeft());
        assertEquals(40, content.getTop());
        assertEquals(100, content.getWidth());
        assertEquals(50, content.getHeight());

        popup.dismiss();

        assertFalse(popup.isShowing());
        assertNull(content.getParent());
    }
}