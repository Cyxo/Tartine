package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Context;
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

/** A layout's android:text seeds the EditText's editable buffer and layout. */
class EditTextInitialTextTest {

    private static final String NS =
            "http://schemas.android.com/apk/res/android";
    private static final int LAYOUT = 0x7f030001;
    private static final int ATTR_TEXT = 0x0101014f;

    private FakeAppResourceHost host;

    @BeforeEach
    void installResources() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
        host = new FakeAppResourceHost();
        AppResources.install(host);
    }

    @AfterEach
    void clearResources() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    @Test
    void layoutTextSeedsEditableBuffer() {
        host.putDocument(LAYOUT, new XmlNode(null, "android.widget.EditText",
                List.of(new XmlNode.Attribute(NS, "text", ATTR_TEXT,
                        TypedValue.TYPE_STRING, 0, "0")), List.of()));

        EditText editor = (EditText) new LayoutInflater(new Context())
                .inflate(LAYOUT, null);

        assertEquals("0", editor.getText().toString());
        assertSame(editor.getText(), editor.getEditableText());
        assertEquals(1, editor.getSelectionEnd(),
                "the caret starts after the initial text");
        int width = View.MeasureSpec.makeMeasureSpec(120,
                View.MeasureSpec.MODE_EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(80,
                View.MeasureSpec.MODE_AT_MOST);
        editor.measure(width, height);
        assertEquals("0", editor.getLayout().getText().toString(),
                "the measured layout draws the initial text");
    }
}
