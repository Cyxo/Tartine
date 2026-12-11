package android.widget;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.util.StateSet;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.DisplayConfig;
import tartine.fw.SystemDrawables;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AOSP compound drawables: cached bounds, drawing, state and callbacks. */
class TextViewCompoundDrawableTest {

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        DisplayConfig.reset();
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
        DisplayConfig.reset();
    }

    @Test
    void startDrawableUsesRawPaddingAndTextAreaVerticalCentering() {
        RecordingDrawable icon = new RecordingDrawable(24, 24);
        icon.setBounds(0, 0, 18, 12);
        TextView view = new TextView(new Context());
        view.setPadding(7, 3, 11, 5);
        view.setCompoundDrawables(icon, null, null, null);
        view.layout(0, 0, 100, 60);

        List<String> ops = draw(view, 100, 60);

        assertTrue(ops.contains("translate(7.0,23.0)"), ops::toString);
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawRect(")),
                ops::toString);
    }

    @Test
    void compoundPaddingUsesBoundsRatherThanIntrinsicSize() {
        RecordingDrawable icon = new RecordingDrawable(24, 24);
        icon.setBounds(0, 0, 18, 18);
        TextView view = new TextView(new Context());
        view.setCompoundDrawablePadding(8);

        view.setCompoundDrawables(icon, null, null, null);

        assertEquals(26, view.getCompoundPaddingLeft());
        assertEquals(0, view.getCompoundPaddingRight());

        view.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
        assertEquals(new Rect(0, 0, 24, 24), icon.getBounds());
        assertEquals(32, view.getCompoundPaddingLeft());
    }

    @Test
    void compoundsReceiveStateAndReplacementDropsTheOldCallback() {
        InspectableTextView view = new InspectableTextView(new Context());
        RecordingDrawable oldIcon = new RecordingDrawable(24, 24);
        oldIcon.setBounds(0, 0, 24, 24);
        RecordingDrawable newIcon = new RecordingDrawable(24, 24);
        newIcon.setBounds(0, 0, 24, 24);
        view.setCompoundDrawables(oldIcon, null, null, null);
        view.invalidated.clear();

        view.setPressed(true);
        assertArrayEquals(view.getDrawableState(), oldIcon.lastState);
        view.invalidated.clear();
        oldIcon.invalidateSelf();
        assertEquals(List.of(oldIcon), view.invalidated);

        view.setCompoundDrawables(newIcon, null, null, null);
        view.invalidated.clear();
        oldIcon.invalidateSelf();
        assertTrue(view.invalidated.isEmpty());
        newIcon.invalidateSelf();
        assertEquals(List.of(newIcon), view.invalidated);
    }

    @Test
    void platformButtonVectorRasterizesThroughTextView() {
        VectorDrawable icon = (VectorDrawable) SystemDrawables.get(
                new Context().getResources(), 0x0108003C);
        icon.setBounds(0, 0, 18, 18);
        icon.setTintList(ColorStateList.valueOf(0xFF1D1B20));
        TextView view = new TextView(new Context());
        view.setCompoundDrawables(icon, null, null, null);
        view.layout(0, 0, 40, 40);

        List<String> ops = draw(view, 40, 40);

        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0x99ffffff")
                && op.contains("colorFilter=GfxColorFilter[color=0xff1d1b20, "
                        + "mode=SRC_IN]")), ops::toString);
    }

    @Test
    void statefulVectorUsesTheViewStateFromAttachmentOnward() {
        VectorDrawable icon = (VectorDrawable) SystemDrawables.get(
                new Context().getResources(), 0x0108003C);
        icon.setBounds(0, 0, 18, 18);
        icon.setTintList(new ColorStateList(
                new int[][] {new int[] {StateSet.STATE_ENABLED}, new int[0]},
                new int[] {0xFFFFFFFF, 0x611D1B20}));
        TextView view = new TextView(new Context());
        view.setCompoundDrawables(icon, null, null, null);
        view.layout(0, 0, 40, 40);

        assertArrayEquals(view.getDrawableState(), icon.getState());
        assertTint(view, 0xFFFFFFFF);
        view.setPressed(true);
        assertTint(view, 0xFFFFFFFF);
        view.setEnabled(false);
        assertTint(view, 0x611D1B20);
    }

    private void assertTint(TextView view, int color) {
        String expected = String.format(
                "colorFilter=GfxColorFilter[color=0x%08x, mode=SRC_IN]", color);
        List<String> ops = draw(view, 40, 40);
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0x99ffffff")
                && op.contains(expected)), ops::toString);
    }

    private List<String> draw(TextView view, int width, int height) {
        backend.createSurface(width, height);
        Canvas canvas = Canvas.tartineCreate(backend.lastSurface.getCanvas());
        view.draw(canvas);
        return ((RecordingBackend.FakeCanvas) backend.lastSurface.getCanvas())
                .ops();
    }

    /** Records invalidations delivered through Drawable.Callback. */
    private static final class InspectableTextView extends TextView {
        private final List<Drawable> invalidated = new ArrayList<>();

        InspectableTextView(Context context) {
            super(context);
        }

        @Override
        public void invalidateDrawable(Drawable drawable) {
            invalidated.add(drawable);
            super.invalidateDrawable(drawable);
        }
    }

    /** An intrinsic-sized drawable whose draw call is visible to the backend. */
    private static final class RecordingDrawable extends Drawable {
        private final int intrinsicWidth;
        private final int intrinsicHeight;
        private int[] lastState;

        RecordingDrawable(int width, int height) {
            intrinsicWidth = width;
            intrinsicHeight = height;
        }

        @Override
        public int getIntrinsicWidth() {
            return intrinsicWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return intrinsicHeight;
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            lastState = state.clone();
            return true;
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRect(0, 0, 1, 1, new Paint());
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
