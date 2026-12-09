package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/**
 * Material's {@code MaterialCardViewHelper} replaces the content of a
 * foreground {@code InsetDrawable} through {@code setDrawable} (AOSP
 * {@code DrawableWrapper#setDrawable}); the old content must be detached so
 * its callback no longer fires.
 */
class InsetDrawableTest {

    @Test
    void setDrawableSwapsTheContentAndDetachesTheOldOne() {
        Drawable first = new ColorDrawable(0xFFFF0000);
        Drawable second = new ColorDrawable(0xFF00FF00);
        InsetDrawable inset = new InsetDrawable(first, 1);

        assertSame(first, inset.getDrawable());
        assertSame(inset, first.getCallback());

        inset.setDrawable(second);

        assertSame(second, inset.getDrawable());
        assertSame(inset, second.getCallback());
        assertNull(first.getCallback(),
                "the replaced drawable must lose its callback");
    }

    /**
     * Material unwraps a button background as {@code LayerDrawable} ->
     * {@code InsetDrawable} -> {@code DrawableWrapper.getDrawable()} to find
     * the shape it installed; the public type hierarchy is part of the
     * contract, not just the accessor.
     */
    @Test
    void insetIsDrawableWrapperThatUnwrapsTheShape() {
        Drawable shape = new GradientDrawable();
        InsetDrawable inset = new InsetDrawable(shape, 2);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {inset});

        Drawable inner = layers.getDrawable(0);
        assertSame(inset, inner);

        DrawableWrapper wrapper = (DrawableWrapper) inner;
        assertSame(shape, wrapper.getDrawable());
    }
}
