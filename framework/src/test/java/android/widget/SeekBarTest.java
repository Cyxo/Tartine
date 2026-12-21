package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AOSP {@code AbsSeekBar}/{@code SeekBar} thumb, touch, key and tint behavior. */
class SeekBarTest {

    private static final int ATTR_PROGRESS_DRAWABLE = 0x0101013C;
    private static final int ATTR_THUMB = 0x01010142;
    private static final int ATTR_SEEK_BAR_STYLE = 0x0101007B;

    private RecordingBackend backend;
    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installResources() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
        AppResources.install(host);
    }

    @AfterEach
    void clearResources() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    private Canvas canvas() {
        backend.createSurface(200, 40);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    private static void layout(View view, int width, int height) {
        view.measure(
                View.MeasureSpec.makeMeasureSpec(width,
                        View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height,
                        View.MeasureSpec.MODE_EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static SeekBar newSeekBar(ProbeDrawable thumb,
            ProbeDrawable track) {
        SeekBar bar = new SeekBar(new Context());
        bar.setThumb(thumb);
        bar.setProgressDrawable(track);
        return bar;
    }

    @Test
    void thumbAndTrackGeometryFollowLayoutAndProgress() {
        ProbeDrawable thumb = new ProbeDrawable(20, 20);
        ProbeDrawable track = new ProbeDrawable(100, 10);
        SeekBar bar = newSeekBar(thumb, track);

        assertEquals(10, bar.getThumbOffset(),
                "setThumb derives half the intrinsic thumb width");

        layout(bar, 200, 40);

        assertEquals(new Rect(0, 0, 200, 40), track.getBounds());
        assertEquals(new Rect(0, 10, 20, 30), thumb.getBounds());
        assertEquals(0, track.level,
                "a fresh determinate seek bar sits at progress zero");

        bar.setProgress(50);
        assertEquals(new Rect(100, 10, 120, 30), thumb.getBounds());
        assertEquals(5000, track.level);
        bar.setProgress(100);
        assertEquals(new Rect(200, 10, 220, 30), thumb.getBounds());
        assertEquals(10000, track.level);
        bar.setProgress(25);
        assertEquals(new Rect(50, 10, 70, 30), thumb.getBounds());
        assertEquals(2500, track.level);
    }

    @Test
    void touchDragReportsStartProgressAndStopInOrder() {
        SeekBar bar = newSeekBar(new ProbeDrawable(20, 20),
                new ProbeDrawable(100, 10));
        layout(bar, 200, 40);
        List<String> events = new ArrayList<>();
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress,
                    boolean fromUser) {
                events.add("progress:" + progress + ":" + fromUser);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                events.add("start");
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                events.add("stop");
            }
        });

        assertTrue(bar.onTouchEvent(MotionEvent.obtain(
                0, 0, MotionEvent.ACTION_DOWN, 100f, 20f, 0)));
        assertTrue(bar.onTouchEvent(MotionEvent.obtain(
                0, 10, MotionEvent.ACTION_MOVE, 150f, 20f, 0)));
        assertTrue(bar.onTouchEvent(MotionEvent.obtain(
                0, 20, MotionEvent.ACTION_UP, 160f, 20f, 0)));

        assertEquals(List.of("start", "progress:50:true",
                "progress:75:true", "progress:80:true", "stop"), events);
        assertEquals(80, bar.getProgress());
    }

    @Test
    void disabledStateDimsTrackAndRejectsTouch() {
        ProbeDrawable thumb = new ProbeDrawable(20, 20);
        ProbeDrawable track = new ProbeDrawable(100, 10);
        SeekBar bar = newSeekBar(thumb, track);
        layout(bar, 200, 40);

        bar.setEnabled(false);

        assertEquals(127, track.alpha);
        assertEquals(127, track.getAlpha());
        assertFalse(thumb.enabledState);
        assertFalse(bar.onTouchEvent(MotionEvent.obtain(
                0, 0, MotionEvent.ACTION_DOWN, 100f, 20f, 0)));

        bar.setEnabled(true);

        assertEquals(255, track.alpha);
        assertTrue(thumb.enabledState);
        assertTrue(bar.onTouchEvent(MotionEvent.obtain(
                0, 0, MotionEvent.ACTION_DOWN, 100f, 20f, 0)));
    }

    @Test
    void keySeekingUsesDerivedIncrement() {
        SeekBar bar = newSeekBar(new ProbeDrawable(20, 20),
                new ProbeDrawable(100, 10));
        layout(bar, 200, 40);

        bar.setMax(200);
        assertEquals(10, bar.getKeyProgressIncrement());

        assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT,
                new KeyEvent(KeyEvent.ACTION_DOWN,
                        KeyEvent.KEYCODE_DPAD_RIGHT)));
        assertEquals(10, bar.getProgress());
        assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_DPAD_LEFT,
                new KeyEvent(KeyEvent.ACTION_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT)));
        assertEquals(0, bar.getProgress());
        assertFalse(bar.onKeyDown(KeyEvent.KEYCODE_DPAD_LEFT,
                new KeyEvent(KeyEvent.ACTION_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT)));
    }

    @Test
    void thumbAndTickMarkTintsPropagateWithBlendModes() {
        ProbeDrawable thumb = new ProbeDrawable(20, 20);
        ProbeDrawable tickMark = new ProbeDrawable(4, 4);
        SeekBar bar = newSeekBar(thumb, new ProbeDrawable(100, 10));
        bar.setTickMark(tickMark);
        ColorStateList thumbTint = ColorStateList.valueOf(0xFF0000FF);

        bar.setThumbTintList(thumbTint);
        assertSame(thumbTint, bar.getThumbTintList());
        assertSame(thumbTint, thumb.tintList);
        bar.setThumbTintMode(PorterDuff.Mode.SCREEN);
        assertEquals(BlendMode.SCREEN, bar.getThumbTintBlendMode());
        assertEquals(PorterDuff.Mode.SCREEN, bar.getThumbTintMode());
        assertEquals(BlendMode.SCREEN, thumb.tintBlendMode);

        ColorStateList tickTint = ColorStateList.valueOf(0xFF00FF00);
        bar.setTickMarkTintList(tickTint);
        assertSame(tickTint, bar.getTickMarkTintList());
        assertSame(tickTint, tickMark.tintList);
        bar.setTickMarkTintBlendMode(BlendMode.PLUS);
        assertEquals(BlendMode.PLUS, bar.getTickMarkTintBlendMode());
        assertEquals(PorterDuff.Mode.ADD, bar.getTickMarkTintMode());
        assertEquals(BlendMode.PLUS, tickMark.tintBlendMode);
        bar.setTickMarkTintMode(PorterDuff.Mode.SCREEN);
        assertEquals(BlendMode.SCREEN, bar.getTickMarkTintBlendMode());
        assertEquals(PorterDuff.Mode.SCREEN, bar.getTickMarkTintMode());
        assertEquals(BlendMode.SCREEN, tickMark.tintBlendMode);
    }

    @Test
    void splitTrackClipsAroundThumb() {
        SeekBar bar = newSeekBar(new ProbeDrawable(20, 20),
                new ProbeDrawable(100, 10));
        layout(bar, 200, 40);
        bar.setProgress(50);
        bar.setSplitTrack(true);
        assertTrue(bar.getSplitTrack());
        Canvas canvas = canvas();
        backend.clearCalls();

        bar.draw(canvas);

        assertTrue(backend.calls.stream().anyMatch(call -> call.startsWith(
                "clipRect(90.0,10.0,110.0,30.0,DIFFERENCE)")),
                () -> "expected split-track difference clip, got "
                        + backend.calls);
    }

    @Test
    void themedConstructorResolvesStyleDrawables() {
        final int themeStyle = 0x7F020010;
        final int seekBarStyle = 0x7F020011;
        final int progressId = 0x7F070020;
        final int thumbId = 0x7F070021;
        host.putStyleAttribute(themeStyle, ATTR_SEEK_BAR_STYLE,
                FakeAppResourceHost.reference(seekBarStyle));
        host.putStyleAttribute(seekBarStyle, ATTR_PROGRESS_DRAWABLE,
                FakeAppResourceHost.reference(progressId));
        host.putStyleAttribute(seekBarStyle, ATTR_THUMB,
                FakeAppResourceHost.reference(thumbId));
        host.putValue(progressId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF112233));
        host.putValue(thumbId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF445566));
        Context context = new Context();
        context.getTheme().applyStyle(themeStyle, true);

        SeekBar bar = new SeekBar(context);

        ColorDrawable track = assertInstanceOf(ColorDrawable.class,
                bar.getProgressDrawable());
        ColorDrawable thumb = assertInstanceOf(ColorDrawable.class,
                bar.getThumb());
        assertEquals(0xFF112233, track.getColor());
        assertEquals(0xFF445566, thumb.getColor());
    }

    /** Records propagated drawable state, tint and alpha. */
    private static final class ProbeDrawable extends Drawable {

        private final int intrinsicWidth;
        private final int intrinsicHeight;
        private int alpha = 255;
        private int level;
        private ColorStateList tintList;
        private BlendMode tintBlendMode;
        private boolean enabledState;

        ProbeDrawable(int intrinsicWidth, int intrinsicHeight) {
            this.intrinsicWidth = intrinsicWidth;
            this.intrinsicHeight = intrinsicHeight;
        }

        @Override
        public void draw(Canvas canvas) {
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            super.setAlpha(alpha);
        }

        @Override
        public int getAlpha() {
            return alpha;
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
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
            boolean enabled = false;
            for (int item : state) {
                if (item == StateSet.STATE_ENABLED) {
                    enabled = true;
                }
            }
            enabledState = enabled;
            return true;
        }

        @Override
        protected boolean onLevelChange(int newLevel) {
            level = newLevel;
            return true;
        }

        @Override
        public void setTintList(ColorStateList tint) {
            tintList = tint;
            super.setTintList(tint);
        }

        @Override
        public void setTintBlendMode(BlendMode blendMode) {
            tintBlendMode = blendMode;
            super.setTintBlendMode(blendMode);
        }
    }
}
