package android.widget;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.Test;

/**
 * The cursor-drawable slot Material's {@code TextInputLayout} tints: unset
 * answers {@code null} (the shell paints no cursor), a set drawable round
 * trips, and clearing it works.
 */
class TextViewCursorDrawableTest {

    @Test
    void cursorDrawableDefaultsToNullAndRoundTrips() {
        TextView view = new TextView(new Context());

        assertNull(view.getTextCursorDrawable());

        Drawable cursor = new ColorDrawable(0xFF112233);
        view.setTextCursorDrawable(cursor);
        assertSame(cursor, view.getTextCursorDrawable());

        view.setTextCursorDrawable((Drawable) null);
        assertNull(view.getTextCursorDrawable());
    }
}