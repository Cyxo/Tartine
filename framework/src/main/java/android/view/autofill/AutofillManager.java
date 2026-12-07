package android.view.autofill;

import android.content.ComponentName;
import android.graphics.Rect;
import android.view.View;
import java.util.List;

/**
 * Autofill system-service handle (android.jar stub re-embodied as shell
 * Java). The desktop raises no autofill service, so every state query
 * answers the no-feature state - the same "false" a device without the
 * autofill feature produces - and every notification is a silent drop, as
 * AOSP's no-service early returns are.
 */
public final class AutofillManager {

    /** AOSP .../AutofillManager.java#isEnabled: no bound service → false. */
    public boolean isEnabled() {
        return false;
    }

    /** AOSP .../AutofillManager.java#isAutofillSupported: null service. */
    public boolean isAutofillSupported() {
        return false;
    }

    /** AOSP: whether the user enabled autofill services; none here. */
    public boolean hasEnabledAutofillServices() {
        return false;
    }

    /** AOSP: field classification needs a bound service. */
    public boolean isFieldClassificationEnabled() {
        return false;
    }

    /** AOSP: the service's component name; null when unbound. */
    public ComponentName getAutofillServiceComponentName() {
        return null;
    }

    /** AOSP: the service chooses algorithms; null when unbound. */
    public List<String> getAvailableFieldClassificationAlgorithms() {
        return null;
    }

    /** AOSP: the service chooses the default algorithm; null unbound. */
    public String getDefaultFieldClassificationAlgorithm() {
        return null;
    }

    /** AOSP: a fresh virtual id per session; no session exists. */
    public AutofillId getNextAutofillId() {
        return null;
    }

    /** AOSP: user data id lives in the service; none without one. */
    public String getUserDataId() {
        return null;
    }

    /** AOSP: nothing to disable without bound services. */
    public void disableAutofillServices() {
    }

    /** AOSP: save request reaches the service; none is bound. */
    public void commit() {
    }

    /** AOSP: cancel request reaches the service; none is bound. */
    public void cancel() {
    }

    /** AOSP: no service means no UI to show; returns false. */
    public boolean showAutofillDialog(View view) {
        return false;
    }

    /** AOSP: no service means no UI to show; returns false. */
    public boolean showAutofillDialog(View view, int virtualId) {
        return false;
    }

    /** AOSP: fill request reaches the service; none is bound. */
    public void requestAutofill(View view) {
    }

    /** AOSP: fill request reaches the service; none is bound. */
    public void requestAutofill(View view, int virtualId, Rect absBounds) {
    }

    /** AOSP: semantics visibility notifications are dropped unbound. */
    public void notifyViewVisibilityChanged(View view, boolean isVisible) {
    }

    /** AOSP: virtual-child visibility notifications are dropped unbound. */
    public void notifyViewVisibilityChanged(View view, int virtualId,
            boolean isVisible) {
    }

    /** AOSP: view-entered notifications are dropped unbound. */
    public void notifyViewEntered(View view) {
    }

    /** AOSP: virtual-child entered notifications are dropped unbound. */
    public void notifyViewEntered(View view, int virtualId, Rect absBounds) {
    }

    /** AOSP: view-exited notifications are dropped unbound. */
    public void notifyViewExited(View view) {
    }

    /** AOSP: virtual-child exited notifications are dropped unbound. */
    public void notifyViewExited(View view, int virtualId) {
    }

    /** AOSP: click notifications are dropped unbound. */
    public void notifyViewClicked(View view) {
    }

    /** AOSP: virtual-child click notifications are dropped unbound. */
    public void notifyViewClicked(View view, int virtualId) {
    }

    /** AOSP: value-change notifications are dropped unbound. */
    public void notifyValueChanged(View view) {
    }

    /** AOSP: virtual-child value changes are dropped unbound. */
    public void notifyValueChanged(View view, int virtualId,
            AutofillValue value) {
    }

    /**
     * AOSP .../AutofillManager.java#requestShowFillDialog/commit: send-
     * shaped methods early-return with no bound feature; the desktop has
     * none, so registration requests drop silently.
     */
    public void requestShowFillDialog(View view, int virtualId,
            boolean force) {
    }

    /**
     * AOSP .../AutofillManager.java:2956 registerCallback: with no bound
     * service the callback list stays empty; the shell drops the
     * registration (no events can ever fire).
     */
    public void registerCallback(AutofillCallback callback) {
    }

    /**
     * AOSP .../AutofillManager.java:2981 unregisterCallback: no-service
     * early return - nothing was registered, nothing to remove.
     */
    public void unregisterCallback(AutofillCallback callback) {
    }

    /**
     * AOSP .../AutofillManager.java:4711+ public abstract static class
     * AutofillCallback: the client-side event hook. The desktop raises no
     * autofill events, so the event constants keep their device values and
     * the callbacks never fire (registerCallback/unregisterCallback are
     * bookkeeping - AOSP .../AutofillManager.java:2956/2981 no-service
     * early returns).
     */
    public abstract static class AutofillCallback {

        public static final int EVENT_INPUT_SHOWN = 1;
        public static final int EVENT_INPUT_HIDDEN = 2;
        public static final int EVENT_INPUT_UNAVAILABLE = 3;

        /**
         * AOSP .../AutofillManager.java:4754 onAutofillEvent(View, int):
         * the event hook; never invoked with no autofill service bound.
         */
        public void onAutofillEvent(View view, int event) {
        }
    }
}
