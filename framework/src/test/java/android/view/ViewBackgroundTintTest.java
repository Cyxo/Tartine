package android.view;

import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.Test;

/**
 * AOSP {@code View} background-tint pipeline. Material's
 * {@code MaterialButtonHelper} installs a layer background while the layout's
 * {@code android:backgroundTint} is still pending in the view; the tint must
 * be applied to the incoming drawable and to later programmatic changes, or
 * a style's default fill wins over the element's tint.
 */
class ViewBackgroundTintTest {

    private static final class RecordingDrawable extends Drawable {
        ColorStateList tintList;
        PorterDuff.Mode tintMode;

        @Override
        public void draw(Canvas canvas) {
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }

        @Override
        public void setTintList(ColorStateList tint) {
            tintList = tint;
        }

        @Override
        public void setTintMode(PorterDuff.Mode mode) {
            tintMode = mode;
        }
    }

    @Test
    void tintSetBeforeTheBackgroundIsAppliedInOrder() {
        View view = new View(new android.content.Context());
        ColorStateList tint = ColorStateList.valueOf(0xFF123456);
        RecordingDrawable background = new RecordingDrawable();

        view.setBackgroundTintList(tint);
        view.setBackgroundTintMode(PorterDuff.Mode.SRC_IN);
        view.setBackgroundDrawable(background);

        assertSame(tint, background.tintList,
                "android:backgroundTint must reach the incoming background");
        assertSame(PorterDuff.Mode.SRC_IN, background.tintMode);
        assertSame(tint, view.getBackgroundTintList());
    }

    @Test
    void tintSetAfterTheBackgroundIsAppliedReachesTheLiveDrawable() {
        View view = new View(new android.content.Context());
        RecordingDrawable background = new RecordingDrawable();
        view.setBackgroundDrawable(background);

        ColorStateList tint = ColorStateList.valueOf(0xFF00FF00);
        view.setBackgroundTintList(tint);

        assertSame(tint, background.tintList);
    }
}
