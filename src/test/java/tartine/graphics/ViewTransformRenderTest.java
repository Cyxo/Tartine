package tartine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.FrameLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxSurface;
import tartine.gfx.skija.SkijaBackend;

/** Native raster pins for the software child-view transform and alpha path. */
class ViewTransformRenderTest {

    private static final int SIZE = 60;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;

    private GfxSurface surface;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend.install(new SkijaBackend());
        surface = GfxBackend.get().createSurface(SIZE, SIZE);
    }

    @AfterEach
    void removeBackend() {
        surface.close();
        GfxBackend.uninstall();
    }

    @Test
    void translationMovesTheChildPixels() {
        View child = solidView();
        child.setTranslationX(12f);
        child.setTranslationY(9f);

        int[] pixels = render(child, 2, 3, 8, 8);

        assertEquals(WHITE, pixel(pixels, 16, 14));
        assertEquals(BLACK, pixel(pixels, 4, 5));
    }

    @Test
    void scaleUsesTheDefaultCenterPivot() {
        View child = solidView();
        child.setScaleX(2f);
        child.setScaleY(2f);

        int[] pixels = render(child, 10, 10, 10, 10);

        assertEquals(WHITE, pixel(pixels, 6, 15));
        assertEquals(BLACK, pixel(pixels, 27, 15));
    }

    @Test
    void rotationUsesTheDefaultCenterPivot() {
        View child = solidView();
        child.setRotation(90f);

        int[] pixels = render(child, 10, 10, 10, 20);

        assertEquals(WHITE, pixel(pixels, 7, 20));
        assertEquals(BLACK, pixel(pixels, 12, 12));
    }

    @Test
    void alphaCompositesTheWholeChildLayer() {
        View child = solidView();
        child.setAlpha(0.5f);

        int[] pixels = render(child, 0, 0, 10, 10);

        int actual = pixel(pixels, 5, 5);
        assertEquals(0xFF, actual >>> 24);
        assertEquals(127, actual & 0xFF, 1);
        assertEquals(actual & 0xFF, (actual >>> 8) & 0xFF);
        assertEquals(actual & 0xFF, (actual >>> 16) & 0xFF);
        assertEquals(BLACK, pixel(pixels, 20, 20));
    }

    @Test
    void translationAndAlphaCompositeAtTheTransformedPosition() {
        View child = solidView();
        child.setTranslationX(12f);
        child.setTranslationY(9f);
        child.setAlpha(0.5f);

        int[] pixels = render(child, 2, 3, 8, 8);

        int actual = pixel(pixels, 16, 14);
        assertEquals(127, actual & 0xFF, 1);
        assertEquals(BLACK, pixel(pixels, 4, 5));
    }

    private static View solidView() {
        return new View(null) {
            private final Paint paint = new Paint();

            {
                paint.setColor(WHITE);
            }

            @Override
            protected void onDraw(Canvas canvas) {
                canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            }
        };
    }

    private int[] render(View child, int left, int top, int width, int height) {
        FrameLayout parent = new FrameLayout(null);
        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(width, height);
        params.leftMargin = left;
        params.topMargin = top;
        parent.addView(child, params);
        int widthSpec = View.MeasureSpec.makeMeasureSpec(
                SIZE, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(
                SIZE, View.MeasureSpec.EXACTLY);
        parent.measure(widthSpec, heightSpec);
        parent.layout(0, 0, SIZE, SIZE);
        surface.getCanvas().drawColor(BLACK);

        parent.draw(Canvas.tartineCreate(surface.getCanvas()));

        return surface.readPixels();
    }

    private static int pixel(int[] pixels, int x, int y) {
        return pixels[y * SIZE + x];
    }
}
