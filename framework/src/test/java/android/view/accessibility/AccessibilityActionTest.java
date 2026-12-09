package android.view.accessibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;
import org.junit.jupiter.api.Test;

/** Immutable action values used by AndroidX accessibility wrappers. */
class AccessibilityActionTest {

    @Test
    void bottomSheetStandardActionsExposeTheirPlatformIds() {
        assertEquals(AccessibilityNodeInfo.ACTION_COLLAPSE,
                AccessibilityAction.ACTION_COLLAPSE.getId());
        assertEquals(AccessibilityNodeInfo.ACTION_EXPAND,
                AccessibilityAction.ACTION_EXPAND.getId());
        assertEquals(AccessibilityNodeInfo.ACTION_DISMISS,
                AccessibilityAction.ACTION_DISMISS.getId());
    }

    @Test
    void actionRetainsItsIdAndLabelAndComparesById() {
        AccessibilityAction action = new AccessibilityAction(16, "Open");

        assertEquals(16, action.getId());
        assertEquals("Open", action.getLabel());
        assertEquals(0, action.describeContents());
        assertEquals(action, new AccessibilityAction(16, "Another label"));
        assertEquals(16, action.hashCode());
        assertNotEquals(action, new AccessibilityAction(32, "Open"));
    }
}
