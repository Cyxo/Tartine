package android.view.autofill;

import android.os.Parcel;
import android.os.Parcelable;
import android.view.View;

/**
 * AOSP {@code android.view.autofill.AutofillId}: the stable id of a view (or
 * a virtual child) in an autofill session. The shell has no autofill service,
 * so the id is simply the view id pair and never belongs to a session.
 */
public class AutofillId implements Parcelable {

    public static Parcelable.Creator CREATOR;

    private static final int NO_VIRTUAL_CHILD = 0;

    private final int viewId;
    private final int virtualChildId;

    public AutofillId(int viewId) {
        this(viewId, NO_VIRTUAL_CHILD);
    }

    public AutofillId(int viewId, int virtualChildId) {
        this.viewId = viewId;
        this.virtualChildId = virtualChildId;
    }

    public static AutofillId create(View arg0, int arg1) {
        return new AutofillId(arg0.getId(), arg1);
    }

    public int describeContents() {
        return 0;
    }

    @Override
    public boolean equals(Object arg0) {
        if (this == arg0) {
            return true;
        }
        if (!(arg0 instanceof AutofillId other)) {
            return false;
        }
        return viewId == other.viewId && virtualChildId == other.virtualChildId;
    }

    public int getAutofillVirtualId() {
        return virtualChildId;
    }

    /** The shell has no autofill session, so the session id is always 0. */
    public int getSessionId() {
        return 0;
    }

    public int getViewId() {
        return viewId;
    }

    @Override
    public int hashCode() {
        return 31 * viewId + virtualChildId;
    }

    public boolean isInAutofillSession() {
        return false;
    }

    public boolean isVirtual() {
        return virtualChildId != NO_VIRTUAL_CHILD;
    }

    public String toString() {
        return "AutofillId(viewId=" + viewId + ", virtualChildId="
                + virtualChildId + ")";
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/autofill/AutofillId;->writeToParcel(Landroid/os/Parcel;I)V");
    }
}
