package android.view.inputmethod;

import android.os.Parcel;
import android.os.Parcelable;

    public class SurroundingText implements Parcelable {

    public static Parcelable.Creator CREATOR;

    private final CharSequence text;
    private final int selectionStart;
    private final int selectionEnd;
    private final int offset;

    /** AOSP SurroundingText value object; reversed selections are allowed. */
    public SurroundingText(CharSequence text, int selectionStart,
            int selectionEnd, int offset) {
        this.text = text;
        this.selectionStart = selectionStart;
        this.selectionEnd = selectionEnd;
        this.offset = offset;
    }

    public int describeContents() {
        return 0;
    }

    public int getOffset() {
        return offset;
    }

    public int getSelectionEnd() {
        return selectionEnd;
    }

    public int getSelectionStart() {
        return selectionStart;
    }

    public CharSequence getText() {
        return text;
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/inputmethod/SurroundingText;->writeToParcel(Landroid/os/Parcel;I)V");
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public SurroundingText() {
            this("", 0, 0, 0);
        }
    }
