package android.text.method;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.text.Spannable;
import android.widget.TextView;
import org.junit.jupiter.api.Test;

/** Link movement policy installation used by message bottom sheets. */
class LinkMovementMethodTest {

    @Test
    void instanceIsSharedAndSupportsArbitrarySelection() {
        MovementMethod movement = LinkMovementMethod.getInstance();

        assertSame(movement, LinkMovementMethod.getInstance());
        assertTrue(movement.canSelectArbitrarily());
    }

    @Test
    void textViewInitializesAndRetainsTheMovementPolicy() {
        TextView text = new TextView(new Context());
        text.setText("Confirmation");
        MovementMethod movement = LinkMovementMethod.getInstance();

        text.setMovementMethod(movement);

        assertSame(movement, text.getMovementMethod());
        assertInstanceOf(Spannable.class, text.getText());
        assertTrue(text.isClickable());

        text.setText("Updated");
        assertInstanceOf(Spannable.class, text.getText());

        text.setMovementMethod(null);
        assertNull(text.getMovementMethod());
    }
}
