package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.os.Looper;
import android.widget.LinearLayout;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * AOSP View text alignment/direction: raw values, resolved values, and the
 * parent-chain resolution that runs from {@code measure}. A root view's
 * parent is {@link ViewRootImpl}, which cannot resolve text alignment, so
 * inherited alignment stays at the platform default gravity while the text
 * direction resolves to first-strong.
 */
class ViewTextPropertiesTest {

    /** The window root owns a main-thread handler, as on a device. */
    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void freshViewReportsPlatformDefaults() {
        View view = new View(new Context());
        assertEquals(View.TEXT_ALIGNMENT_INHERIT, view.getRawTextAlignment());
        assertEquals(View.TEXT_DIRECTION_INHERIT, view.getRawTextDirection());
        assertEquals(View.TEXT_ALIGNMENT_GRAVITY, view.getTextAlignment());
        assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, view.getTextDirection());
        assertFalse(view.isTextAlignmentResolved());
        assertFalse(view.isTextDirectionResolved());
        assertTrue(view.isTextAlignmentInherited());
        assertTrue(view.isTextDirectionInherited());
    }

    @Test
    void explicitValuesResolveImmediately() {
        View view = new View(new Context());
        view.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        assertEquals(View.TEXT_ALIGNMENT_CENTER, view.getTextAlignment());
        assertEquals(View.TEXT_DIRECTION_RTL, view.getTextDirection());
        assertTrue(view.isTextAlignmentResolved());
        assertTrue(view.isTextDirectionResolved());
        assertFalse(view.isTextAlignmentInherited());
        assertFalse(view.isTextDirectionInherited());
    }

    @Test
    void measurementResolvesInheritedValuesFromTheParentChain() {
        Context context = new Context();
        LinearLayout parent = new LinearLayout(context);
        parent.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        View child = new View(context);
        parent.addView(child, new LinearLayout.LayoutParams(100, 100));
        ViewRootImpl root = new ViewRootImpl(context);
        root.setView(parent);

        parent.measure(exactly(100), exactly(100));

        assertEquals(View.TEXT_ALIGNMENT_VIEW_END, parent.getTextAlignment());
        assertEquals(View.TEXT_ALIGNMENT_VIEW_END, child.getTextAlignment());
        assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, parent.getTextDirection());
        assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, child.getTextDirection());
        assertTrue(child.isTextAlignmentResolved());
        assertTrue(child.isTextDirectionResolved());
    }

    @Test
    void inheritedAlignmentKeepsTheDefaultAtTheWindowRoot() {
        Context context = new Context();
        LinearLayout parent = new LinearLayout(context);
        View child = new View(context);
        parent.addView(child, new LinearLayout.LayoutParams(100, 100));
        ViewRootImpl root = new ViewRootImpl(context);
        root.setView(parent);

        parent.measure(exactly(100), exactly(100));

        assertEquals(View.TEXT_ALIGNMENT_GRAVITY, parent.getTextAlignment());
        assertEquals(View.TEXT_ALIGNMENT_GRAVITY, child.getTextAlignment());
        assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, child.getTextDirection());
        // ViewRootImpl.canResolveTextAlignment is false, so the alignment
        // stays pending while the direction resolves through the root.
        assertFalse(child.isTextAlignmentResolved());
        assertTrue(child.isTextDirectionResolved());
    }

    private static int exactly(int size) {
        return View.MeasureSpec.makeMeasureSpec(size,
                View.MeasureSpec.MODE_EXACTLY);
    }
}
