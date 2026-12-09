package android.text.method;

import android.text.Layout;
import android.text.Spannable;
import android.view.View;
import android.widget.TextView;

/** Movement policy that scrolls text into view as focus changes. */
public class ScrollingMovementMethod extends BaseMovementMethod {

    private static ScrollingMovementMethod sInstance;

    @Override
    public void onTakeFocus(TextView widget, Spannable text, int direction) {
        Layout layout = widget.getLayout();
        if (layout == null) {
            return;
        }
        if ((direction & View.FOCUS_FORWARD) != 0) {
            widget.scrollTo(widget.getScrollX(), layout.getLineTop(0));
        }
        if ((direction & View.FOCUS_BACKWARD) != 0) {
            int height = widget.getHeight() - widget.getTotalPaddingTop()
                    - widget.getTotalPaddingBottom();
            widget.scrollTo(widget.getScrollX(),
                    layout.getLineTop(layout.getLineCount()) - height);
        }
    }

    public static MovementMethod getInstance() {
        if (sInstance == null) {
            sInstance = new ScrollingMovementMethod();
        }
        return sInstance;
    }
}
