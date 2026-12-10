package android.text.style;

import android.text.TextPaint;
import android.view.View;

/**
 * AOSP ClickableSpan: a character style whose attached range reacts to taps.
 * Ported from frameworks/base core/java/android/text/style/ClickableSpan.java.
 */
public abstract class ClickableSpan extends CharacterStyle
        implements UpdateAppearance {

    public ClickableSpan() {
    }

    /** AOSP: a widget's movement method calls this for the tapped range. */
    public abstract void onClick(View widget);

    @Override
    public String toString() {
        return "ClickableSpan";
    }

    /** AOSP: links are underlined and use the paint's link color when set. */
    @Override
    public void updateDrawState(TextPaint textPaint) {
        textPaint.setUnderlineText(true);
        if (textPaint.linkColor != 0) {
            textPaint.setColor(textPaint.linkColor);
        }
    }
}
