package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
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
 * setContentView(int) must keep the inflated root's android:layout_width and
 * android:layout_height (AOSP PhoneWindow inflates into the content parent).
 * A floating dialog layout with a fixed 150dp root relies on that width to
 * size its wrap_content window.
 */
class SetContentViewLayoutTest {

    private static final String NS =
            "http://schemas.android.com/apk/res/android";
    private static final int LAYOUT = 0x7f030001;
    private static final int ATTR_LAYOUT_WIDTH = 0x010100f4;
    private static final int ATTR_LAYOUT_HEIGHT = 0x010100f5;
    private static final int ATTR_TEXT = 0x0101014f;
    /** 150dp as a Res_value complex dimension (radix 23, unit dip). */
    private static final int WIDTH_150DP = (150 << 8) | 1;

    @BeforeEach
    void installResources() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(LAYOUT, new XmlNode(null, "LinearLayout",
                List.of(
                        new XmlNode.Attribute(NS, "layout_width",
                                ATTR_LAYOUT_WIDTH, TypedValue.TYPE_DIMENSION,
                                WIDTH_150DP, null),
                        new XmlNode.Attribute(NS, "layout_height",
                                ATTR_LAYOUT_HEIGHT, TypedValue.TYPE_INT_DEC,
                                ViewGroup.LayoutParams.MATCH_PARENT, "-1")),
                List.of(new XmlNode(null, "TextView",
                        List.of(new XmlNode.Attribute(NS, "text", ATTR_TEXT,
                                TypedValue.TYPE_STRING, 0, "0")),
                        List.of()))));
        AppResources.install(host);
    }

    @AfterEach
    void clearResources() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    private static int expectedWidth(Context context) {
        return TypedValue.complexToDimensionPixelSize(WIDTH_150DP,
                context.getResources().getDisplayMetrics());
    }

    @Test
    void activitySetContentViewKeepsRootLayoutParams() {
        Activity activity = new Activity();
        activity.setContentView(LAYOUT);

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        View content = decor.getChildAt(0);
        ViewGroup.LayoutParams params = content.getLayoutParams();
        int expected = expectedWidth(activity);

        assertEquals(expected, params.width);
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, params.height);
        decor.measure(
                View.MeasureSpec.makeMeasureSpec(480,
                        View.MeasureSpec.MODE_AT_MOST),
                View.MeasureSpec.makeMeasureSpec(800,
                        View.MeasureSpec.MODE_AT_MOST));
        assertEquals(expected, content.getMeasuredWidth(),
                "the fixed root width sizes a wrap_content window");
    }

    @Test
    void dialogSetContentViewKeepsRootLayoutParams() {
        Context context = new Context();
        Dialog dialog = new Dialog(context);
        dialog.setContentView(LAYOUT);

        ViewGroup decor = (ViewGroup) dialog.getWindow().getDecorView();
        View content = decor.getChildAt(0);
        int expected = expectedWidth(context);

        assertEquals(expected, content.getLayoutParams().width);
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,
                content.getLayoutParams().height);
    }
}
