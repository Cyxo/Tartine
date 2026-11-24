package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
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

/**
 * {@code CompoundButton.onDraw} is AOSP-faithful: it paints only the
 * {@code android:button} drawable, so a guest {@code CompoundButton} subclass
 * (Material's {@code Chip} is an {@code AppCompatCheckBox}) draws no indicator
 * of its own. {@link CheckBox}/{@link RadioButton} keep a drawn stand-in for
 * the platform bitmaps the shell cannot load, and that stand-in is scoped to
 * the platform classes so it cannot leak into a guest subclass.
 */
class CompoundButtonTest {

    private RecordingBackend backend;
    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
        AppResources.install(host);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    private Canvas canvas() {
        backend.createSurface(200, 200);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    private static void layout(CompoundButton button) {
        button.measure(
                View.MeasureSpec.makeMeasureSpec(200,
                        View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(80,
                        View.MeasureSpec.MODE_EXACTLY));
        button.layout(0, 0, 200, 80);
    }

    private boolean drewAnIndicator() {
        return backend.calls.stream()
                .anyMatch(op -> op.startsWith("drawRoundRect"));
    }

    @Test
    void drawsNothingWithoutButtonDrawable() {
        // The Chip case: a bare CompoundButton (not CheckBox/RadioButton) has
        // no framework indicator bitmap and must stay blank.
        CompoundButton button = new CompoundButton(new Context());
        layout(button);

        button.draw(canvas());

        assertFalse(drewAnIndicator(),
                "a CompoundButton with no android:button must not paint one");
    }

    @Test
    void checkBoxPaintsOnlyItsFallbackIndicator() {
        CheckBox box = new CheckBox(new Context());
        layout(box);

        box.draw(canvas());

        assertTrue(drewAnIndicator(),
                "plain CheckBox keeps a stand-in for btn_check_material");
    }

    /**
     * A guest {@code CheckBox} subclass the way Material's {@code Chip} is one:
     * it inherits {@code CheckBox} but renders its own checked state and must
     * not get the stand-in indicator (nor its padding).
     */
    private static final class GuestCheckBox extends CheckBox {
        GuestCheckBox() {
            super(new Context());
        }
    }

    @Test
    void guestCheckBoxSubclassDrawsNoFallbackIndicator() {
        GuestCheckBox box = new GuestCheckBox();
        layout(box);

        box.draw(canvas());

        assertFalse(drewAnIndicator(),
                "a guest CheckBox subclass must stay blank like a Chip");
        assertEquals(new CompoundButton(new Context()).getCompoundPaddingLeft(),
                box.getCompoundPaddingLeft(),
                "the stand-in must not widen a guest subclass's padding");
    }

    @Test
    void buttonDrawableIsPositionedByAospRules() {
        CompoundButton button = new CompoundButton(new Context());
        button.setGravity(Gravity.CENTER_VERTICAL);
        RecordingDrawable drawable = new RecordingDrawable(24, 24);
        button.setButtonDrawable(drawable);
        layout(button);

        button.draw(canvas());

        assertEquals(1, drawable.draws);
        assertEquals(new Rect(0, 28, 24, 52), drawable.getBounds(),
                "24px drawable centered in an 80px-tall row");
    }

    @Test
    void buttonDrawableWidensTheLeftCompoundPadding() {
        CompoundButton plain = new CompoundButton(new Context());
        int base = plain.getCompoundPaddingLeft();

        CompoundButton button = new CompoundButton(new Context());
        button.setButtonDrawable(new RecordingDrawable(24, 24));

        assertEquals(base + 24, button.getCompoundPaddingLeft());
    }

    @Test
    void fallbackIndicatorWidensOnlyTheOwnerCompoundPadding() {
        int base = new CompoundButton(new Context()).getCompoundPaddingLeft();
        CheckBox box = new CheckBox(new Context());
        RadioButton radio = new RadioButton(new Context());

        assertTrue(box.getCompoundPaddingLeft() > base);
        assertTrue(radio.getCompoundPaddingLeft() > base);
    }

    @Test
    void explicitButtonDrawableReplacesTheFallback() {
        CheckBox box = new CheckBox(new Context());
        RecordingDrawable drawable = new RecordingDrawable(24, 24);
        box.setButtonDrawable(drawable);
        layout(box);

        box.draw(canvas());

        assertEquals(1, drawable.draws);
        assertEquals(24, box.getCompoundPaddingLeft(),
                "an explicit drawable replaces the fallback padding too");
    }

    /**
     * AOSP {@code CompoundButton#performClick} toggles the checked state (this
     * is how a Material {@code Chip} reacts to a tap), before the click
     * listener runs.
     */
    @Test
    void clickTogglesTheCheckedState() {
        CompoundButton button = new CompoundButton(new Context());
        assertFalse(button.isChecked());

        assertFalse(button.performClick(), "no listener consumed the click");
        assertTrue(button.isChecked(), "a click checks an unchecked button");

        button.performClick();
        assertFalse(button.isChecked(), "the next click unchecks it");
    }

    /**
     * The {@code android:checked} layout attribute is applied at construction
     * (AOSP {@code CompoundButton(Context, AttributeSet, ...)}), so a chip
     * declared {@code android:checked="true"} starts selected.
     */
    @Test
    void inflatedCheckedAttributeStartsChecked() {
        final int layoutId = 0x7F030000;
        host.putDocument(layoutId, new XmlNode(null, "android.widget.CheckBox",
                List.of(new XmlNode.Attribute(
                        "http://schemas.android.com/apk/res/android", "checked",
                        0x01010106, TypedValue.TYPE_INT_BOOLEAN, 1, null)),
                List.of()));

        CheckBox box = (CheckBox) new LayoutInflater(new Context())
                .inflate(layoutId, null);

        assertTrue(box.isChecked(),
                "android:checked=\"true\" must start the button checked");
    }

    /** A drawable with an intrinsic size that counts its draws. */
    private static final class RecordingDrawable extends Drawable {
        private final int width;
        private final int height;
        private int draws;

        RecordingDrawable(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public int getIntrinsicWidth() {
            return width;
        }

        @Override
        public int getIntrinsicHeight() {
            return height;
        }

        @Override
        public void draw(Canvas canvas) {
            draws++;
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
