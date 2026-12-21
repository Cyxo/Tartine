package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.View;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxPaint;
import tartine.gfx.testing.RecordingBackend;

/**
 * AOSP selectors can inline each item's drawable as a child element instead of
 * using {@code android:drawable}; the platform's shape selectors (the checked
 * ring on a radio button, for instance) are written that way.
 */
class StateListDrawableTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int SELECTOR_ID = 0x7F070200;
    private static final int ATTR_SOLID_COLOR = 0x010101A5;

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        AppResources.install(null);
        GfxBackend.uninstall();
    }

    @Test
    void inlineShapeItemsAreAddedToTheSelector() {
        StateListDrawable drawable = inflate(selector(
                item(state("state_checked", StateSet.STATE_CHECKED, true),
                        solidShape(0xFFFF0000)),
                item(null, solidShape(0xFF0000FF))));

        assertEquals(2, drawable.getStateCount(),
                "both inline <shape> children become selector entries");
        assertInstanceOf(GradientDrawable.class,
                drawable.getStateDrawable(0));
    }

    @Test
    void theMatchingInlineItemIsDrawn() {
        StateListDrawable drawable = inflate(selector(
                item(state("state_checked", StateSet.STATE_CHECKED, true),
                        solidShape(0xFFFF0000)),
                item(null, solidShape(0xFF0000FF))));

        drawable.setState(new int[] {StateSet.STATE_CHECKED});
        assertEquals(0xFFFF0000, draw(drawable));

        drawable.setState(StateSet.WILD_CARD);
        assertEquals(0xFF0000FF, draw(drawable));
    }

    @Test
    void noMatchingItemDrawsNothing() {
        // The radio-button ring selector only lists state_checked and
        // state_focused: an unchecked, unfocused button must render nothing
        // rather than keeping the first (checked) item selected.
        StateListDrawable drawable = inflate(selector(
                item(state("state_checked", StateSet.STATE_CHECKED, true),
                        solidShape(0xFFFF0000))));

        backend.createSurface(10, 10);
        Canvas canvas = Canvas.tartineCreate(
                backend.lastSurface.getCanvas());
        drawable.setBounds(0, 0, 10, 10);
        int before = backend.calls.size();
        drawable.draw(canvas);

        assertEquals(before, backend.calls.size(),
                "no state matches and there is no fallback item");
    }

    @Test
    void paddingComesFromTheCurrentItemAndMirrorsWhenAutoMirrored() {
        Drawable item = new Drawable() {
            @Override
            public void draw(Canvas canvas) {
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

            @Override
            public boolean getPadding(Rect padding) {
                padding.set(1, 2, 3, 4);
                return true;
            }
        };
        StateListDrawable selector = new StateListDrawable();
        selector.addState(StateSet.WILD_CARD, item);
        selector.setAutoMirrored(true);
        Rect padding = new Rect();

        assertTrue(selector.getPadding(padding));
        assertEquals(1, padding.left);
        assertEquals(2, padding.top);
        assertEquals(3, padding.right);
        assertEquals(4, padding.bottom);

        selector.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        assertTrue(selector.getPadding(padding));
        assertEquals(3, padding.left,
                "DrawableContainer mirrors auto-mirrored padding in RTL");
        assertEquals(1, padding.right);
    }

    @Test
    void itemDrawableAttributeResolvesThroughTheCallersTheme() {
        final int shapeId = 0x7F070220;
        final int themeStyle = 0x7F020030;
        final int themeAttr = 0x7F010030;
        final int attrDrawable = 0x01010199;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(shapeId, FakeAppResourceHost.text(
                "res/drawable/ring.xml"));
        host.putDocument(shapeId, solidShape(0xFF00AA00));
        host.putStyleAttribute(themeStyle, themeAttr,
                FakeAppResourceHost.reference(shapeId));
        host.putDocument(SELECTOR_ID, selector(new XmlNode(null, "item",
                List.of(state("state_checked", StateSet.STATE_CHECKED, true),
                        new XmlNode.Attribute(ANDROID_NS, "drawable",
                                attrDrawable, TypedValue.TYPE_ATTRIBUTE,
                                themeAttr, null)),
                List.of())));
        AppResources.install(host);
        Context context = new Context();
        context.getTheme().applyStyle(themeStyle, true);
        Resources resources = context.getResources();
        StateListDrawable drawable;
        try (XmlResourceParser parser = resources.getXml(SELECTOR_ID)) {
            drawable = assertInstanceOf(StateListDrawable.class,
                    Drawable.createFromXml(resources, parser,
                            context.getTheme()));
        } catch (Exception e) {
            throw new AssertionError(e);
        }

        assertInstanceOf(GradientDrawable.class, drawable.getStateDrawable(0));
        drawable.setState(new int[] {StateSet.STATE_CHECKED});
        assertEquals(0xFF00AA00, draw(drawable));
    }

    private int draw(StateListDrawable drawable) {
        backend.createSurface(10, 10);
        Canvas canvas = Canvas.tartineCreate(
                backend.lastSurface.getCanvas());
        drawable.setBounds(0, 0, 10, 10);
        drawable.draw(canvas);
        GfxPaint paint = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).lastPaint;
        return paint.color;
    }

    private static StateListDrawable inflate(XmlNode root) {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(SELECTOR_ID, root);
        AppResources.install(host);
        Resources resources = new Resources();
        try (XmlResourceParser parser = resources.getXml(SELECTOR_ID)) {
            return assertInstanceOf(StateListDrawable.class,
                    Drawable.createFromXml(resources, parser));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static XmlNode selector(XmlNode... items) {
        return new XmlNode(null, "selector", List.of(), List.of(items));
    }

    private static XmlNode item(XmlNode.Attribute state, XmlNode drawable) {
        return new XmlNode(null, "item",
                state == null ? List.of() : List.of(state),
                List.of(drawable));
    }

    private static XmlNode solidShape(int color) {
        return new XmlNode(null, "shape", List.of(), List.of(
                new XmlNode(null, "solid",
                        List.of(color("color", ATTR_SOLID_COLOR, color)),
                        List.of())));
    }

    private static XmlNode.Attribute state(String name, int id,
            boolean value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_BOOLEAN, value ? 1 : 0, null);
    }

    private static XmlNode.Attribute color(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_COLOR_ARGB8, value, null);
    }
}