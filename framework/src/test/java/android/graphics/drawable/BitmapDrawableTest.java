package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Density-aware intrinsic sizing of renderer-backed bitmap drawables. */
class BitmapDrawableTest {

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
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
}
