package tartine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.BitmapDrawable;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxSurface;
import tartine.gfx.skija.SkijaBackend;

/** Real-renderer pixel checks for the AOSP drawable tint contract. */
class DrawableTintRenderTest {

    private static final int SIZE = 2;
    private static final int BACKGROUND = 0xFF202020;
    private static final int TINT = 0xFF21005D;
    private static final int EXPLICIT = 0xFF00FF00;

    @BeforeAll
    static void installRenderer() {
        GfxBackend.uninstall();
        GfxBackend.install(new SkijaBackend());
    }

    @AfterAll
    static void uninstallRenderer() {
        GfxBackend.uninstall();
    }

    @Test
    void tintListRecolorsEveryOpaqueSourcePixel() throws IOException {
        BitmapDrawable drawable = newDrawable();
        drawable.setTintList(ColorStateList.valueOf(TINT));

        int[] pixels = render(drawable);

        assertEquals(TINT, pixel(pixels, 0, 0));
        assertEquals(TINT, pixel(pixels, 1, 0));
        assertEquals(TINT, pixel(pixels, 0, 1));
        assertEquals(BACKGROUND, pixel(pixels, 1, 1));
        drawable.getBitmap().recycle();
    }

    @Test
    void explicitColorFilterWinsOverTintList() throws IOException {
        BitmapDrawable drawable = newDrawable();
        drawable.setTintList(ColorStateList.valueOf(TINT));
        drawable.setColorFilter(new PorterDuffColorFilter(EXPLICIT,
                PorterDuff.Mode.SRC_IN));

        int[] pixels = render(drawable);

        assertEquals(EXPLICIT, pixel(pixels, 0, 0));
        assertEquals(EXPLICIT, pixel(pixels, 1, 0));
        assertEquals(EXPLICIT, pixel(pixels, 0, 1));
        assertEquals(BACKGROUND, pixel(pixels, 1, 1));
        drawable.getBitmap().recycle();
    }

    @Test
    void clearingTintRestoresTheSourcePixels() throws IOException {
        BitmapDrawable drawable = newDrawable();
        drawable.setTint(TINT);
        drawable.setTintList(null);

        int[] pixels = render(drawable);

        assertEquals(0xFFFFFFFF, pixel(pixels, 0, 0));
        assertEquals(0xFF000000, pixel(pixels, 1, 0));
        assertEquals(0xFFFF0000, pixel(pixels, 0, 1));
        assertEquals(BACKGROUND, pixel(pixels, 1, 1));
        drawable.getBitmap().recycle();
    }

    private static BitmapDrawable newDrawable() throws IOException {
        BufferedImage image = new BufferedImage(SIZE, SIZE,
                BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFFFFFFFF);
        image.setRGB(1, 0, 0xFF000000);
        image.setRGB(0, 1, 0xFFFF0000);
        image.setRGB(1, 1, 0x00000000);
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        ImageIO.write(image, "png", encoded);
        byte[] png = encoded.toByteArray();
        Bitmap bitmap = BitmapFactory.decodeByteArray(png, 0, png.length);
        return new BitmapDrawable(bitmap);
    }

    private static int[] render(BitmapDrawable drawable) {
        try (GfxSurface surface = GfxBackend.get().createSurface(SIZE, SIZE)) {
            Canvas canvas = Canvas.tartineCreate(surface.getCanvas());
            canvas.drawColor(BACKGROUND);
            drawable.setBounds(0, 0, SIZE, SIZE);
            drawable.draw(canvas);
            return surface.readPixels();
        }
    }

    private static int pixel(int[] pixels, int x, int y) {
        return pixels[y * SIZE + x];
    }
}
