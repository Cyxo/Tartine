package android.text.method;

import android.text.Layout;
import android.text.Spannable;
import android.text.style.ClickableSpan;
import android.view.MotionEvent;
import android.widget.TextView;

/** AOSP movement policy that activates {@link ClickableSpan}s under a tap. */
public class LinkMovementMethod extends ScrollingMovementMethod {

    private static LinkMovementMethod sInstance;

    @Override
    public boolean canSelectArbitrarily() {
        return true;
    }

    @Override
    public boolean onTouchEvent(TextView widget, Spannable buffer,
            MotionEvent event) {
        int action = event.getAction();
        if (action != MotionEvent.ACTION_UP
                && action != MotionEvent.ACTION_DOWN) {
            return super.onTouchEvent(widget, buffer, event);
        }
        Layout layout = widget.getLayout();
        if (layout == null) {
            return false;
        }
        int x = (int) event.getX() - widget.getTotalPaddingLeft()
                + widget.getScrollX();
        int y = (int) event.getY() - widget.getTotalPaddingTop()
                + widget.getScrollY();
        if (y < 0 || y > layout.getHeight()) {
            return super.onTouchEvent(widget, buffer, event);
        }
        int line = layout.getLineForVertical(y);
        if (x < layout.getLineLeft(line) || x > layout.getLineRight(line)) {
            return super.onTouchEvent(widget, buffer, event);
        }
        int offset = layout.getOffsetForHorizontal(line, x);
        ClickableSpan[] links = buffer.getSpans(offset, offset,
                ClickableSpan.class);
        if (links.length == 0) {
            return super.onTouchEvent(widget, buffer, event);
        }
        if (action == MotionEvent.ACTION_UP) {
            links[0].onClick(widget);
        }
        return true;
    }

    public static MovementMethod getInstance() {
        if (sInstance == null) {
            sInstance = new LinkMovementMethod();
        }
        return sInstance;
    }
}
