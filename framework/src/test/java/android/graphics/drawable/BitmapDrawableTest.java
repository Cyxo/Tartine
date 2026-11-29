package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxBlendMode;
import tartine.gfx.GfxColorFilter;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxSurface;
import tartine.gfx.testing.RecordingBackend;

/** Density sizing and AOSP tint/filter behavior of bitmap drawables. */
class BitmapDrawableTest {

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };
    private static final int TINT = 0xFF21005D;
    private static final int EXPLICIT = 0xFF00FF00;
    private static final int PRESSED = 0xFFFF0000;
    private static final int STATE_PRESSED = 0x010100A7;

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void intrinsicSizeUsesSourceAndTargetDensity() {
        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length);
        bitmap.setDensity(160);
        BitmapDrawable drawable = new BitmapDrawable(bitmap);

        drawable.setTargetDensity(320);

        assertEquals(4, drawable.getIntrinsicWidth());
        assertEquals(4, drawable.getIntrinsicHeight());
        assertEquals(2, bitmap.getWidth());
        assertEquals(2, bitmap.getHeight());
        bitmap.recycle();
    }

    @Test
    void tintListUsesSrcInAndLeavesExplicitFilterClear() {
        BitmapDrawable drawable = newDrawable();
        drawable.setTintList(ColorStateList.valueOf(TINT));

        GfxPaint paint = draw(drawable);

        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.SRC_IN),
                paint.colorFilter);
        assertNull(drawable.getColorFilter());
        drawable.getBitmap().recycle();
    }

    @Test
    void explicitColorFilterOverridesTintUntilCleared() {
        BitmapDrawable drawable = newDrawable();
        drawable.setTintList(ColorStateList.valueOf(TINT));
        PorterDuffColorFilter explicit =
                new PorterDuffColorFilter(EXPLICIT, PorterDuff.Mode.SRC_IN);
        drawable.setColorFilter(explicit);

        assertEquals(new GfxColorFilter(EXPLICIT, GfxBlendMode.SRC_IN),
                draw(drawable).colorFilter);
        assertSame(explicit, drawable.getColorFilter());

        drawable.setColorFilter(null);
        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.SRC_IN),
                draw(drawable).colorFilter);
        drawable.getBitmap().recycle();
    }

    @Test
    void deprecatedColorFilterOverloadBuildsFilter() {
        BitmapDrawable drawable = newDrawable();
        drawable.setColorFilter(TINT, PorterDuff.Mode.SRC_IN);

        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.SRC_IN),
                draw(drawable).colorFilter);
        drawable.getBitmap().recycle();
    }

    @Test
    void tintModeAndBlendModeBothUpdateTheFilter() {
        BitmapDrawable drawable = newDrawable();
        drawable.setTintList(ColorStateList.valueOf(TINT));
        drawable.setTintMode(PorterDuff.Mode.MULTIPLY);

        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.MULTIPLY),
                draw(drawable).colorFilter);

        drawable.setTintBlendMode(BlendMode.SCREEN);
        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.SCREEN),
                draw(drawable).colorFilter);
        drawable.getBitmap().recycle();
    }

    @Test
    void clearingTintRemovesTheFilter() {
        BitmapDrawable drawable = newDrawable();
        drawable.setTint(TINT);
        drawable.setTintList(null);

        assertNull(draw(drawable).colorFilter);
        drawable.getBitmap().recycle();
    }

    @Test
    void statefulTintFollowsDrawableState() {
        BitmapDrawable drawable = newDrawable();
        ColorStateList tint = new ColorStateList(
                new int[][] {{STATE_PRESSED}, {}},
                new int[] {PRESSED, TINT});
        drawable.setTintList(tint);

        assertTrue(drawable.isStateful());
        drawable.setState(new int[] {STATE_PRESSED});
        assertEquals(new GfxColorFilter(PRESSED, GfxBlendMode.SRC_IN),
                draw(drawable).colorFilter);

        drawable.setState(new int[0]);
        assertEquals(new GfxColorFilter(TINT, GfxBlendMode.SRC_IN),
                draw(drawable).colorFilter);
        drawable.getBitmap().recycle();
    }

    private BitmapDrawable newDrawable() {
        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length);
        return new BitmapDrawable(bitmap);
    }

    private GfxPaint draw(BitmapDrawable drawable) {
        try (GfxSurface surface = backend.createSurface(2, 2)) {
            Canvas canvas = Canvas.tartineCreate(surface.getCanvas());
            drawable.setBounds(0, 0, 2, 2);
            drawable.draw(canvas);
            return ((RecordingBackend.FakeCanvas) surface.getCanvas()).lastPaint;
        }
    }
}
