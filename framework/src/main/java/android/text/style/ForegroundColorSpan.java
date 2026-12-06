package android.text.style;

import android.os.Parcel;
import android.text.ParcelableSpan;
import android.text.TextPaint;

/**
 * AOSP ForegroundColorSpan: replaces the text paint color for the attached
 * range. Ported from frameworks/base
 * core/java/android/text/style/ForegroundColorSpan.java.
 */
public class ForegroundColorSpan extends CharacterStyle
        implements UpdateAppearance, ParcelableSpan {

    /** AOSP TextUtils.FOREGROUND_COLOR_SPAN parcel type id. */
    private static final int SPAN_TYPE_ID = 2;

    private final int color;

    public ForegroundColorSpan(int color) {
        this.color = color;
    }

    /** AOSP parcel constructor: reads the color written by writeToParcel. */
    public ForegroundColorSpan(Parcel src) {
        color = src.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public int getForegroundColor() {
        return color;
    }

    @Override
    public int getSpanTypeId() {
        return SPAN_TYPE_ID;
    }

    @Override
    public String toString() {
        return "ForegroundColorSpan{color=#"
                + String.format("%08X", color) + '}';
    }

    @Override
    public void updateDrawState(TextPaint textPaint) {
        textPaint.setColor(color);
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(color);
    }
}
