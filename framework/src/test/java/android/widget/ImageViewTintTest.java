package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.Test;

/** ImageView's AOSP tint forwarding, including replacement drawables. */
class ImageViewTintTest {

    private static final int TINT = 0xFF21005D;

    @Test
    void tintIsAppliedToCurrentAndFutureDrawables() {
        ImageView view = new ImageView(null);
        RecordingDrawable first = new RecordingDrawable();
        view.setImageDrawable(first);
        ColorStateList tint = ColorStateList.valueOf(TINT);

        view.setImageTintList(tint);
        view.setImageTintMode(PorterDuff.Mode.MULTIPLY);

        assertEquals(Integer.valueOf(TINT), first.tintColor);
        assertEquals(PorterDuff.Mode.MULTIPLY, first.tintMode);
        assertSame(tint, view.getImageTintList());
        assertEquals(PorterDuff.Mode.MULTIPLY, view.getImageTintMode());

        RecordingDrawable second = new RecordingDrawable();
        view.setImageDrawable(second);
        assertEquals(Integer.valueOf(TINT), second.tintColor);
        assertEquals(PorterDuff.Mode.MULTIPLY, second.tintMode);
    }

    @Test
    void clearingImageTintClearsTheDrawableTint() {
        ImageView view = new ImageView(null);
        RecordingDrawable drawable = new RecordingDrawable();
        view.setImageDrawable(drawable);
        view.setImageTintList(ColorStateList.valueOf(TINT));

        view.setImageTintList(null);

        assertNull(drawable.tintColor);
    }

    @Test
    void viewWithoutTintLeavesTheDrawablesOwnTintAlone() {
        ImageView view = new ImageView(null);
        RecordingDrawable drawable = new RecordingDrawable();
        ColorStateList ownTint = ColorStateList.valueOf(TINT);
        drawable.setTintList(ownTint);

        view.setImageDrawable(drawable);

        assertEquals(Integer.valueOf(TINT), drawable.tintColor);
        assertNull(drawable.tintMode);
    }

    private static final class RecordingDrawable extends Drawable {
        private Integer tintColor;
        private PorterDuff.Mode tintMode;

        @Override
        public void setTintList(ColorStateList tint) {
            super.setTintList(tint);
            tintColor = tint == null ? null : tint.getDefaultColor();
        }

        @Override
        public void setTintMode(PorterDuff.Mode mode) {
            super.setTintMode(mode);
            tintMode = mode;
        }
    }
}
