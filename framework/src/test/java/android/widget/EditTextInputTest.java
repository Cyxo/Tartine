package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.graphics.Canvas;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Layout;
import android.text.Spanned;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Keyboard and Unicode editing against a real {@link EditText} buffer. */
class EditTextInputTest {

    private final Context context = new Context();
    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void unicodeCommitsInsertAtTheCaretAndKeepTheEditableIdentity() {
        EditText editor = editor("ac");
        final Editable buffer = editor.getText();
        editor.setSelection(1);

        commit(editor, "b");
        commit(editor, "😀");

        assertEquals("ab😀c", editor.getText().toString());
        assertSame(buffer, editor.getText());
        assertSame(buffer, editor.getEditableText());
        assertEquals(4, editor.getSelectionStart());
        assertEquals(4, editor.getSelectionEnd());
    }

    @Test
    void unicodeCommitReplacesTheSelectedRange() {
        EditText editor = editor("abcd");
        editor.setSelection(3, 1);

        commit(editor, "X");

        assertEquals("aXd", editor.getText().toString());
        assertEquals(2, editor.getSelectionStart());
        assertEquals(2, editor.getSelectionEnd());
    }

    @Test
    void replacementNotifiesWatchersWithTheEditedRange() {
        EditText editor = editor("ac");
        editor.setSelection(1);
        RecordingWatcher watcher = new RecordingWatcher();
        editor.addTextChangedListener(watcher);

        commit(editor, "b");

        assertEquals(List.of(
                "before:ac:1:0:1",
                "on:abc:1:0:1",
                "after:abc"), watcher.events);
    }

    @Test
    void backspaceAndForwardDeleteEditSelectionOrAdjacentText() {
        EditText editor = editor("abcd");
        editor.setSelection(2);

        down(editor, KeyEvent.KEYCODE_DEL);
        assertEquals("acd", editor.getText().toString());
        assertEquals(1, editor.getSelectionStart());

        down(editor, KeyEvent.KEYCODE_FORWARD_DEL);
        assertEquals("ad", editor.getText().toString());
        assertEquals(1, editor.getSelectionStart());

        editor.setSelection(1, 0);
        down(editor, KeyEvent.KEYCODE_DEL);
        assertEquals("d", editor.getText().toString());
        assertEquals(0, editor.getSelectionStart());

        down(editor, KeyEvent.KEYCODE_FORWARD_DEL);
        assertEquals("", editor.getText().toString());
        assertEquals(0, editor.getSelectionStart());
    }

    @Test
    void navigationCollapsesOrExtendsSelectionAndHonorsHomeAndEnd() {
        EditText editor = editor("abcd");
        editor.setSelection(1, 3);

        down(editor, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertSelection(editor, 3, 3);

        down(editor, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.META_SHIFT_ON);
        assertSelection(editor, 3, 2);

        down(editor, KeyEvent.KEYCODE_MOVE_HOME);
        assertSelection(editor, 0, 0);

        down(editor, KeyEvent.KEYCODE_MOVE_END, KeyEvent.META_SHIFT_ON);
        assertSelection(editor, 0, 4);

        down(editor, KeyEvent.KEYCODE_DPAD_LEFT);
        assertSelection(editor, 0, 0);

        down(editor, KeyEvent.KEYCODE_MOVE_END);
        assertSelection(editor, 4, 4);
    }

    @Test
    void inputFiltersRunForEachCommittedReplacement() {
        EditText editor = editor("ab");
        editor.setSelection(1);
        editor.setFilters(new InputFilter[] {EditTextInputTest::uppercase});

        commit(editor, "x");
        assertEquals("aXb", editor.getText().toString());
        assertEquals(2, editor.getSelectionStart());

        editor.setFilters(new InputFilter[] {(source, start, end, dest,
                dstart, dend) -> ""});
        commit(editor, "rejected");
        assertEquals("aXb", editor.getText().toString());
        assertEquals(2, editor.getSelectionStart());
    }

    @Test
    void editingRebuildsTheLayoutAndSchedulesDrawing() {
        EditText editor = editor("");
        editor.setHint("Search");
        int width = View.MeasureSpec.makeMeasureSpec(240,
                View.MeasureSpec.MODE_EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_AT_MOST);
        editor.measure(width, height);
        Layout oldLayout = editor.getLayout();
        editor.tartineConsumeDirty();

        commit(editor, "q");

        assertNotSame(oldLayout, editor.getLayout());
        assertEquals("q", editor.getLayout().getText().toString());
        assertTrue(editor.isLayoutRequested());
        assertTrue(editor.isDirty());
    }

    @Test
    void printingKeyDownDoesNotDuplicateTheUnicodeCommit() {
        EditText editor = editor("");

        down(editor, KeyEvent.KEYCODE_A);
        assertEquals("", editor.getText().toString());

        commit(editor, "a");
        assertEquals("a", editor.getText().toString());
    }

    @Test
    void enterInsertsNewlineOnlyInMultilineEditor() {
        EditText editor = editor("a");
        editor.setSingleLine();

        down(editor, KeyEvent.KEYCODE_ENTER);
        assertEquals("a", editor.getText().toString());

        editor.setSingleLine(false);
        down(editor, KeyEvent.KEYCODE_ENTER);
        assertEquals("a\n", editor.getText().toString());
    }

    @Test
    void setTextLeavesTheEditorCaretAtTheEnd() {
        EditText editor = editor("abc");

        assertSelection(editor, 3, 3);
    }

    @Test
    void selectAllShortcutSelectsTheWholeBuffer() {
        EditText editor = editor("abcd");
        editor.setSelection(1);

        down(editor, KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON);

        assertSelection(editor, 0, 4);
    }

    @Test
    void selectAllShortcutLeavesTheBufferIntact() {
        EditText editor = editor("abc");

        down(editor, KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON);

        assertEquals("abc", editor.getText().toString());
    }

    @Test
    void pressDragExtendsSelectionFromThePressOffset() {
        EditText editor = measuredEditor("abcd");
        Layout layout = editor.getLayout();
        int left = editor.getCompoundPaddingLeft();
        float y = editor.getExtendedPaddingTop() + layout.getLineBottom(0) / 2.0f;
        float from = left + layout.getPrimaryHorizontal(1);
        float to = left + layout.getPrimaryHorizontal(3);
        long t = 1000L;

        assertTrue(editor.dispatchTouchEvent(MotionEvent.obtain(t, t,
                MotionEvent.ACTION_DOWN, from, y, 0)));
        assertSelection(editor, 1, 1);

        assertTrue(editor.dispatchTouchEvent(MotionEvent.obtain(t, t + 40,
                MotionEvent.ACTION_MOVE, to, y, 0)));
        assertSelection(editor, 1, 3);

        assertTrue(editor.dispatchTouchEvent(MotionEvent.obtain(t, t + 60,
                MotionEvent.ACTION_UP, to, y, 0)));
    }

    @Test
    void doubleTapSelectsTheWordUnderThePointer() {
        EditText editor = measuredEditor("one two");
        Layout layout = editor.getLayout();
        int left = editor.getCompoundPaddingLeft();
        float y = editor.getExtendedPaddingTop() + layout.getLineBottom(0) / 2.0f;
        float x = left + layout.getPrimaryHorizontal(5);
        long t = 2000L;

        editor.dispatchTouchEvent(MotionEvent.obtain(t, t,
                MotionEvent.ACTION_DOWN, x, y, 0));
        editor.dispatchTouchEvent(MotionEvent.obtain(t, t + 20,
                MotionEvent.ACTION_UP, x, y, 0));
        assertTrue(editor.dispatchTouchEvent(MotionEvent.obtain(t, t + 100,
                MotionEvent.ACTION_DOWN, x, y, 0)));

        assertSelection(editor, 4, 7);
    }

    @Test
    void focusedEditorPaintsItsSelectionHighlight() {
        EditText editor = measuredEditor("abcd");
        editor.setSelection(1, 3);
        assertTrue(editor.requestFocus());

        List<String> ops = draw(editor);

        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0x6633b5e5")
                && op.contains("style=FILL")), ops::toString);
    }

    @Test
    void unfocusedTextDoesNotPaintItsStoredSelection() {
        TextView label = new TextView(context);
        label.setText("abcd");
        label.setSelection(0, 4);
        int width = View.MeasureSpec.makeMeasureSpec(200,
                View.MeasureSpec.MODE_EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_AT_MOST);
        label.measure(width, height);

        List<String> ops = draw(label);

        assertFalse(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0x6633b5e5")), ops::toString);
    }

    private List<String> draw(TextView view) {
        backend.createSurface(200, 100);
        Canvas canvas = Canvas.tartineCreate(backend.lastSurface.getCanvas());
        view.draw(canvas);
        return ((RecordingBackend.FakeCanvas) backend.lastSurface.getCanvas())
                .ops();
    }

    private EditText measuredEditor(String text) {
        EditText editor = editor(text);
        int width = View.MeasureSpec.makeMeasureSpec(200,
                View.MeasureSpec.MODE_EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_AT_MOST);
        editor.measure(width, height);
        return editor;
    }

    private EditText editor(String text) {
        EditText editor = new EditText(context);
        editor.setText(text);
        return editor;
    }

    private static void commit(EditText editor, String text) {
        assertTrue(editor.dispatchKeyEvent(new KeyEvent(0L, text, 0, 0)));
    }

    private static void down(EditText editor, int keyCode) {
        down(editor, keyCode, 0);
    }

    private static void down(EditText editor, int keyCode, int metaState) {
        assertTrue(editor.dispatchKeyEvent(new KeyEvent(0L, 0L,
                KeyEvent.ACTION_DOWN, keyCode, 0, metaState)));
    }

    private static void assertSelection(EditText editor, int start, int end) {
        assertEquals(start, editor.getSelectionStart());
        assertEquals(end, editor.getSelectionEnd());
    }

    private static CharSequence uppercase(CharSequence source, int start,
            int end, Spanned dest, int dstart, int dend) {
        return source.subSequence(start, end).toString()
                .toUpperCase(Locale.ROOT);
    }

    private static final class RecordingWatcher implements TextWatcher {
        private final List<String> events = new ArrayList<>();

        @Override
        public void beforeTextChanged(CharSequence text, int start, int count,
                int after) {
            events.add("before:" + text + ":" + start + ":" + count + ":"
                    + after);
        }

        @Override
        public void onTextChanged(CharSequence text, int start, int before,
                int count) {
            events.add("on:" + text + ":" + start + ":" + before + ":"
                    + count);
        }

        @Override
        public void afterTextChanged(Editable text) {
            events.add("after:" + text);
        }
    }
}
