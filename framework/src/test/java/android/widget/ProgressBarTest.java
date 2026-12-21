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
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AOSP {@code ProgressBar} drawable, range and measurement behavior. */
class ProgressBarTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";

    private static final int ATTR_PROGRESS_DRAWABLE = 0x0101013C;
    private static final int ATTR_MAX = 0x01010136;
    private static final int ATTR_PROGRESS = 0x01010137;
    private static final int ATTR_SECONDARY_PROGRESS = 0x01010138;
    private static final int ATTR_MIRROR_FOR_RTL = 0x010103CE;
    private static final int ATTR_ID = 0x010100D0;
    private static final int ATTR_DRAWABLE = 0x01010199;

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installResources() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
        AppResources.install(host);
    }

    @AfterEach
    void clearResources() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    @Test
    void progressClampsAndUpdatesLayerLevels() {
        ProbeDrawable background = new ProbeDrawable(40, 10);
        ProbeDrawable primary = new ProbeDrawable(40, 10);
        ProbeDrawable secondary = new ProbeDrawable(40, 10);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                background, primary, secondary });
        layers.setId(0, ProgressBar.ID_BACKGROUND);
        layers.setId(1, ProgressBar.ID_PROGRESS);
        layers.setId(2, ProgressBar.ID_SECONDARY_PROGRESS);
        ProgressBar bar = new ProgressBar(new Context());

        bar.setProgressDrawable(layers);

        assertSame(layers, bar.getProgressDrawable());
        assertSame(layers, bar.getCurrentDrawable());
        assertSame(bar, layers.getCallback());
        assertEquals(0, primary.level);

        bar.setProgress(50);
        assertEquals(50, bar.getProgress());
        assertEquals(5000, primary.level);

        bar.setProgress(200);
        assertEquals(100, bar.getProgress());
        assertEquals(10000, primary.level);

        bar.setProgress(-10);
        assertEquals(0, bar.getProgress());
        assertEquals(0, primary.level);

        bar.setSecondaryProgress(25);
        assertEquals(25, bar.getSecondaryProgress());
        assertEquals(2500, secondary.level);

        bar.setSecondaryProgress(500);
        assertEquals(100, bar.getSecondaryProgress());
        assertEquals(10000, secondary.level);

        bar.setSecondaryProgress(-5);
        assertEquals(0, bar.getSecondaryProgress());
        assertEquals(0, secondary.level);

        bar.setProgress(70);
        ProbeDrawable replacementPrimary = new ProbeDrawable(40, 10);
        LayerDrawable replacement = new LayerDrawable(new Drawable[] {
                new ProbeDrawable(40, 10), replacementPrimary });
        replacement.setId(1, ProgressBar.ID_PROGRESS);
        bar.setProgressDrawable(replacement);
        assertEquals(7000, replacementPrimary.level,
                "a new progress drawable receives the current progress");
    }

    @Test
    void rangeClampsMinMaxAndTranslatesProgressToLevel() {
        ProbeDrawable primary = new ProbeDrawable(40, 10);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {primary});
        layers.setId(0, ProgressBar.ID_PROGRESS);
        ProgressBar bar = new ProgressBar(new Context());
        bar.setProgressDrawable(layers);

        bar.setMin(20);
        bar.setMax(120);
        bar.setProgress(70);

        assertEquals(20, bar.getMin());
        assertEquals(120, bar.getMax());
        assertEquals(70, bar.getProgress());
        assertEquals(5000, primary.level);

        bar.setMax(10);
        assertEquals(20, bar.getMax(), "setMax clamps below the current min");
        bar.setMin(200);
        assertEquals(20, bar.getMin(), "setMin clamps above the current max");
    }

    @Test
    void tintsAndBlendModesReachEachLayer() {
        ProbeDrawable background = new ProbeDrawable(40, 10);
        ProbeDrawable primary = new ProbeDrawable(40, 10);
        ProbeDrawable secondary = new ProbeDrawable(40, 10);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                background, primary, secondary });
        layers.setId(0, ProgressBar.ID_BACKGROUND);
        layers.setId(1, ProgressBar.ID_PROGRESS);
        layers.setId(2, ProgressBar.ID_SECONDARY_PROGRESS);
        ProgressBar bar = new ProgressBar(new Context());
        bar.setProgressDrawable(layers);
        ColorStateList tint = ColorStateList.valueOf(0xFF00FF00);

        bar.setProgressTintList(tint);
        assertSame(tint, bar.getProgressTintList());
        assertSame(tint, primary.tintList);
        bar.setProgressTintBlendMode(BlendMode.SCREEN);
        assertEquals(BlendMode.SCREEN, bar.getProgressTintBlendMode());
        assertEquals(PorterDuff.Mode.SCREEN, bar.getProgressTintMode());
        assertEquals(BlendMode.SCREEN, primary.tintBlendMode);
        bar.setProgressTintMode(PorterDuff.Mode.ADD);
        assertEquals(BlendMode.PLUS, bar.getProgressTintBlendMode());
        assertEquals(PorterDuff.Mode.ADD, bar.getProgressTintMode());
        assertEquals(BlendMode.PLUS, primary.tintBlendMode);

        bar.setProgressBackgroundTintList(tint);
        assertSame(tint, bar.getProgressBackgroundTintList());
        assertSame(tint, background.tintList);
        bar.setProgressBackgroundTintMode(PorterDuff.Mode.MULTIPLY);
        assertEquals(BlendMode.MULTIPLY,
                bar.getProgressBackgroundTintBlendMode());
        assertEquals(PorterDuff.Mode.MULTIPLY,
                bar.getProgressBackgroundTintMode());
        assertEquals(BlendMode.MULTIPLY, background.tintBlendMode);

        bar.setSecondaryProgressTintList(tint);
        assertSame(tint, bar.getSecondaryProgressTintList());
        assertSame(tint, secondary.tintList);
        bar.setSecondaryProgressTintBlendMode(BlendMode.LIGHTEN);
        assertEquals(BlendMode.LIGHTEN,
                bar.getSecondaryProgressTintBlendMode());
        assertEquals(PorterDuff.Mode.LIGHTEN,
                bar.getSecondaryProgressTintMode());
        assertEquals(BlendMode.LIGHTEN, secondary.tintBlendMode);

        ProbeDrawable indeterminate = new ProbeDrawable(30, 10);
        bar.setIndeterminateDrawable(indeterminate);
        assertSame(indeterminate, bar.getIndeterminateDrawable());
        bar.setIndeterminateTintList(tint);
        assertSame(tint, bar.getIndeterminateTintList());
        assertSame(tint, indeterminate.tintList);
        bar.setIndeterminateTintMode(PorterDuff.Mode.SCREEN);
        assertEquals(BlendMode.SCREEN, bar.getIndeterminateTintBlendMode());
        assertEquals(PorterDuff.Mode.SCREEN, bar.getIndeterminateTintMode());
        assertEquals(BlendMode.SCREEN, indeterminate.tintBlendMode);
    }

    @Test
    void indeterminateSwapsDrawableAndIgnoresProgressUpdates() {
        ProbeDrawable progress = new ProbeDrawable(40, 20);
        ProbeDrawable indeterminate = new ProbeDrawable(30, 10);
        ProgressBar bar = new ProgressBar(new Context());
        bar.setProgressDrawable(progress);
        bar.setIndeterminateDrawable(indeterminate);
        bar.setProgress(40);
        assertEquals(4000, progress.level);

        bar.setIndeterminate(true);

        assertTrue(bar.isIndeterminate());
        assertSame(indeterminate, bar.getCurrentDrawable());
        assertEquals(0, bar.getProgress());
        assertEquals(0, bar.getSecondaryProgress());

        bar.setProgress(80);
        bar.setSecondaryProgress(30);
        assertEquals(0, bar.getProgress(),
                "getProgress reports 0 while indeterminate and updates wait");
        assertEquals(0, bar.getSecondaryProgress());

        bar.setIndeterminate(false);

        assertFalse(bar.isIndeterminate());
        assertSame(progress, bar.getCurrentDrawable());
        assertEquals(40, bar.getProgress());
        assertEquals(4000, progress.level);
    }

    @Test
    void measureClampsIntrinsicSizeToMinAndMax() {
        int unspecified = View.MeasureSpec.makeMeasureSpec(
                0, View.MeasureSpec.MODE_UNSPECIFIED);
        ProgressBar bar = new ProgressBar(new Context());
        bar.setProgressDrawable(new ProbeDrawable(50, 10));

        bar.measure(unspecified, unspecified);

        assertEquals(48, bar.getMeasuredWidth());
        assertEquals(24, bar.getMeasuredHeight());

        ProgressBar constrained = new ProgressBar(new Context());
        constrained.setProgressDrawable(new ProbeDrawable(100, 100));
        constrained.setMinWidth(30);
        constrained.setMaxWidth(40);
        constrained.setMinHeight(10);
        constrained.setMaxHeight(20);

        constrained.measure(unspecified, unspecified);

        assertEquals(30, constrained.getMinWidth());
        assertEquals(40, constrained.getMaxWidth());
        assertEquals(10, constrained.getMinHeight());
        assertEquals(20, constrained.getMaxHeight());
        assertEquals(40, constrained.getMeasuredWidth());
        assertEquals(20, constrained.getMeasuredHeight());
    }

    @Test
    void layoutBoundsStateAndHotspotReachDrawables() {
        ProbeDrawable background = new ProbeDrawable(40, 10);
        ProbeDrawable primary = new ProbeDrawable(40, 10);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                background, primary });
        layers.setId(0, ProgressBar.ID_BACKGROUND);
        layers.setId(1, ProgressBar.ID_PROGRESS);
        ProgressBar bar = new ProgressBar(new Context());
        bar.setProgressDrawable(layers);

        bar.measure(
                View.MeasureSpec.makeMeasureSpec(200,
                        View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(40,
                        View.MeasureSpec.MODE_EXACTLY));
        bar.layout(0, 0, 200, 40);

        assertEquals(new Rect(0, 0, 200, 40), background.bounds);
        assertEquals(new Rect(0, 0, 200, 40), primary.bounds);
        assertTrue(background.enabledState);
        assertTrue(primary.enabledState);

        bar.setEnabled(false);

        assertFalse(background.enabledState);
        assertFalse(primary.enabledState);

        bar.drawableHotspotChanged(12f, 34f);

        assertEquals(12f, background.hotspotX);
        assertEquals(34f, background.hotspotY);
        assertEquals(12f, primary.hotspotX);
        assertEquals(34f, primary.hotspotY);
    }

    @Test
    void xmlAttributesConfigureDrawableRangeAndMirroring() {
        final int layoutId = 0x7F030020;
        final int layerListId = 0x7F070020;
        final int backgroundId = 0x7F060020;
        final int primaryId = 0x7F060021;
        final int secondaryId = 0x7F060022;
        host.putValue(layerListId, FakeAppResourceHost.text(
                "res/drawable/progress.xml"));
        host.putValue(backgroundId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF101010));
        host.putValue(primaryId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF2020FF));
        host.putValue(secondaryId, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF20FF20));
        host.putDocument(layerListId, new XmlNode(null, "layer-list",
                List.of(), List.of(
                        layerItem(ProgressBar.ID_BACKGROUND, backgroundId),
                        layerItem(ProgressBar.ID_PROGRESS, primaryId),
                        layerItem(ProgressBar.ID_SECONDARY_PROGRESS,
                                secondaryId))));
        host.putDocument(layoutId, new XmlNode(null, "ProgressBar", List.of(
                reference("progressDrawable", ATTR_PROGRESS_DRAWABLE,
                        layerListId),
                integer("max", ATTR_MAX, 200),
                integer("progress", ATTR_PROGRESS, 50),
                integer("secondaryProgress", ATTR_SECONDARY_PROGRESS, 75),
                bool("mirrorForRtl", ATTR_MIRROR_FOR_RTL, true)), List.of()));

        ProgressBar bar = (ProgressBar) new LayoutInflater(new Context())
                .inflate(layoutId, null);

        assertEquals(200, bar.getMax());
        assertEquals(50, bar.getProgress());
        assertEquals(75, bar.getSecondaryProgress());
        assertTrue(bar.getMirrorForRtl());
        LayerDrawable layers = assertInstanceOf(LayerDrawable.class,
                bar.getProgressDrawable());
        assertEquals(2500, layers.findDrawableByLayerId(
                ProgressBar.ID_PROGRESS).getLevel());
        assertEquals(3750, layers.findDrawableByLayerId(
                ProgressBar.ID_SECONDARY_PROGRESS).getLevel());
    }

    private static XmlNode layerItem(int id, int drawableId) {
        return new XmlNode(null, "item", List.of(
                reference("id", ATTR_ID, id),
                reference("drawable", ATTR_DRAWABLE, drawableId)),
                List.of());
    }

    private static XmlNode.Attribute reference(String name, int attrId,
            int resId) {
        return new XmlNode.Attribute(ANDROID_NS, name, attrId,
                TypedValue.TYPE_REFERENCE, resId, null);
    }

    private static XmlNode.Attribute integer(String name, int attrId,
            int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, attrId,
                TypedValue.TYPE_INT_DEC, value, null);
    }

    private static XmlNode.Attribute bool(String name, int attrId,
            boolean value) {
        return new XmlNode.Attribute(ANDROID_NS, name, attrId,
                TypedValue.TYPE_INT_BOOLEAN, value ? -1 : 0, null);
    }

    /** Records propagated drawable levels, state, tints and hotspots. */
    private static final class ProbeDrawable extends Drawable {

        private final int intrinsicWidth;
        private final int intrinsicHeight;
        private int level;
        private int alpha = 255;
        private ColorStateList tintList;
        private BlendMode tintBlendMode;
        private float hotspotX;
        private float hotspotY;
        private boolean enabledState;
        private final Rect bounds = new Rect();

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
        protected void onBoundsChange(Rect rect) {
            bounds.set(rect);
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

        @Override
        public void setHotspot(float x, float y) {
            hotspotX = x;
            hotspotY = y;
        }
    }
}
