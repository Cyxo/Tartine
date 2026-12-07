package android.view.autofill;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import android.view.View;
import org.junit.jupiter.api.Test;

/**
 * AutofillManager on a device without the autofill feature: every query
 * answers the no-feature state and view notifications are silent drops.
 */
class AutofillManagerTest {

    @Test
    void reportsTheNoFeatureState() {
        AutofillManager manager = new AutofillManager();
        assertFalse(manager.isEnabled());
        assertFalse(manager.isAutofillSupported());
        assertFalse(manager.hasEnabledAutofillServices());
        assertFalse(manager.isFieldClassificationEnabled());
        assertNull(manager.getAutofillServiceComponentName());
        assertNull(manager.getNextAutofillId());
        assertNull(manager.getUserDataId());
        assertNull(manager.getAvailableFieldClassificationAlgorithms());
        assertNull(manager.getDefaultFieldClassificationAlgorithm());
    }

    @Test
    void visibilityAndFocusNotificationsAreDropped() {
        AutofillManager manager = new AutofillManager();
        View view = new View(null);
        assertDoesNotThrow(() -> {
            manager.notifyViewVisibilityChanged(view, true);
            manager.notifyViewVisibilityChanged(view, 1, false);
            manager.notifyViewEntered(view);
            manager.notifyViewExited(view);
            manager.notifyViewClicked(view);
            manager.notifyValueChanged(view);
            manager.requestAutofill(view);
            manager.cancel();
            manager.commit();
        });
    }

    @Test
    void dialogsAreNotShownWithoutService() {
        AutofillManager manager = new AutofillManager();
        View view = new View(null);
        assertFalse(manager.showAutofillDialog(view));
        assertFalse(manager.showAutofillDialog(view, 3));
    }
}
