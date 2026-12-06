package android.graphics;

import android.os.Parcel;
import android.os.Parcelable;

    public class Insets implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static Insets NONE;
    public final int bottom;
    public final int left;
    public final int right;
    public final int top;

    static {
        NONE = new Insets(0, 0, 0, 0);
    }

    Insets() {
        this(0, 0, 0, 0);
    }

    private Insets(int left, int top, int right, int bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    public static Insets add(Insets a, Insets b) {
        return of(a.left + b.left, a.top + b.top,
                a.right + b.right, a.bottom + b.bottom);
    }

    public int describeContents() {
        return 0;
    }

    public boolean equals(Object other) {
        if (!(other instanceof Insets)) {
            return false;
        }
        Insets insets = (Insets) other;
        return left == insets.left && top == insets.top
                && right == insets.right && bottom == insets.bottom;
    }

    public int hashCode() {
        int result = left;
        result = 31 * result + top;
        result = 31 * result + right;
        result = 31 * result + bottom;
        return result;
    }

    public static Insets max(Insets a, Insets b) {
        return of(Math.max(a.left, b.left), Math.max(a.top, b.top),
                Math.max(a.right, b.right), Math.max(a.bottom, b.bottom));
    }

    public static Insets min(Insets a, Insets b) {
        return of(Math.min(a.left, b.left), Math.min(a.top, b.top),
                Math.min(a.right, b.right), Math.min(a.bottom, b.bottom));
    }

    public static Insets of(Rect rect) {
        return of(rect.left, rect.top, rect.right, rect.bottom);
    }

    public static Insets of(int left, int top, int right, int bottom) {
        if (left == 0 && top == 0 && right == 0 && bottom == 0) {
            return NONE;
        }
        return new Insets(left, top, right, bottom);
    }

    public static Insets subtract(Insets a, Insets b) {
        return of(a.left - b.left, a.top - b.top,
                a.right - b.right, a.bottom - b.bottom);
    }

    public String toString() {
        return "Insets{left=" + left + ", top=" + top
                + ", right=" + right + ", bottom=" + bottom + '}';
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Insets;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    }
