package android.text.style;

import android.os.Parcel;
import android.text.ParcelableSpan;
import android.text.TextPaint;

/**
 * AOSP RelativeSizeSpan: scales the text paint's size by a proportion, for
 * both drawing and measurement. Ported from frameworks/base
 * core/java/android/text/style/RelativeSizeSpan.java.
 */
public class RelativeSizeSpan extends MetricAffectingSpan
        implements ParcelableSpan, UpdateAppearance {

    /** AOSP TextUtils.RELATIVE_SIZE_SPAN parcel type id. */
    private static final int SPAN_TYPE_ID = 3;

    private final float proportion;

    public RelativeSizeSpan(float proportion) {
        this.proportion = proportion;
    }

    /** AOSP parcel constructor: reads the proportion float. */
    public RelativeSizeSpan(Parcel src) {
        proportion = src.readFloat();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    /** AOSP getSizeChange: the multiplier applied to the text size. */
    public float getSizeChange() {
        return proportion;
    }

    @Override
    public int getSpanTypeId() {
        return SPAN_TYPE_ID;
    }

    @Override
    public void updateDrawState(TextPaint textPaint) {
        textPaint.setTextSize(textPaint.getTextSize() * proportion);
    }

    @Override
    public void updateMeasureState(TextPaint textPaint) {
        textPaint.setTextSize(textPaint.getTextSize() * proportion);
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeFloat(proportion);
    }
}
