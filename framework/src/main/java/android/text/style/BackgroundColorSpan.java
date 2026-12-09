package android.text.style;

import android.os.Parcel;
import android.text.ParcelableSpan;
import android.text.TextPaint;

/**
 * AOSP BackgroundColorSpan: replaces the background color of the text paint
 * for the attached range. Ported from frameworks/base
 * core/java/android/text/style/BackgroundColorSpan.java.
 */
public class BackgroundColorSpan extends CharacterStyle
        implements UpdateAppearance, ParcelableSpan {

    /** AOSP TextUtils.BACKGROUND_COLOR_SPAN parcel type id. */
    private static final int SPAN_TYPE_ID = 3;

    private final int color;

    public BackgroundColorSpan(int color) {
        this.color = color;
    }

    /** AOSP parcel constructor: reads the color written by writeToParcel. */
    public BackgroundColorSpan(Parcel src) {
        color = src.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public int getBackgroundColor() {
        return color;
    }

    @Override
    public int getSpanTypeId() {
        return SPAN_TYPE_ID;
    }

    @Override
    public String toString() {
        return "BackgroundColorSpan{color=#"
                + String.format("%08X", color) + '}';
    }

    @Override
    public void updateDrawState(TextPaint textPaint) {
        textPaint.bgColor = color;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(color);
    }
}
