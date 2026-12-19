package android.widget;

import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;

/**
 * AOSP {@code android.widget.EditText}: a mutable
 * {@link SpannableStringBuilder} with selection, deletion, navigation and
 * Unicode-commit editing. Text input types and IME options are recorded; the
 * input-connection/selection-action surface waits for the IME bridge.
 */
public class EditText extends TextView {

    private static final int EDIT_TEXT_STYLE = 0x0101006E;
    private static final int ATTR_INPUT_TYPE = 0x01010220;
    private static final int ATTR_IME_OPTIONS = 0x01010264;

    private Editable mEditable = new SpannableStringBuilder();
    private int mInputType = InputType.TYPE_CLASS_TEXT;
    private int mImeOptions;

    public EditText(Context context) {
        this(context, null);
    }

    public EditText(Context context, AttributeSet attrs) {
        this(context, attrs, EDIT_TEXT_STYLE);
    }

    public EditText(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public EditText(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        // TextView's constructor already absorbed android:text (and any style
        // text) into its CharSequence; AOSP backs an EditText with an Editable
        // from the start, so adopt that initial text into the editor buffer
        // instead of starting empty.
        mEditable = new SpannableStringBuilder(super.getText());
        super.setText(mEditable, BufferType.EDITABLE);
        setSelection(mEditable.length());
        if (attrs != null) {
            android.content.res.TypedArray a = context.obtainStyledAttributes(
                    attrs, new int[] {ATTR_INPUT_TYPE, ATTR_IME_OPTIONS},
                    defStyleAttr, defStyleRes);
            try {
                mInputType = a.getInt(0, mInputType);
                mImeOptions = a.getInt(1, mImeOptions);
            } finally {
                a.recycle();
            }
        }
        setClickable(true);
        setFocusable(1);
        setFocusableInTouchMode(true);
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        mEditable = new SpannableStringBuilder(text);
        super.setText(mEditable, type);
        setSelection(mEditable.length());
    }

    @Override
    public Editable getText() {
        return mEditable;
    }

    /** The text as an {@link Editable} buffer (never null here). */
    public Editable getEditableText() {
        return mEditable;
    }

    /** Sets the text input type. */
    public void setInputType(int type) {
        mInputType = type;
    }

    /** Returns the text input type. */
    public int getInputType() {
        return mInputType;
    }

    /** Sets the IME action/options bit field. */
    public void setImeOptions(int imeOptions) {
        mImeOptions = imeOptions;
    }

    /** Returns the IME action/options bit field. */
    public int getImeOptions() {
        return mImeOptions;
    }

    /** Appends text through the editable buffer. */
    public void append(CharSequence text) {
        setText(mEditable.toString() + (text == null ? "" : text));
    }

    /** Selects the whole buffer. */
    public void selectAll() {
        setSelection(0, mEditable.length());
    }

    /** Extends the selection to {@code index}. */
    public void extendSelection(int index) {
        setSelection(Math.min(getSelectionStart(), index),
                Math.max(getSelectionEnd(), index));
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.isCtrlPressed()) {
            // AOSP editor shortcuts: select-all is the one the desktop key
            // bridge maps today (Ctrl+C/X/V wait for the clipboard policy).
            if (keyCode == KeyEvent.KEYCODE_A) {
                selectAll();
                return true;
            }
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_DEL:
                deleteSelectionOrAdjacent(false);
                return true;
            case KeyEvent.KEYCODE_FORWARD_DEL:
                deleteSelectionOrAdjacent(true);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_MOVE_HOME:
            case KeyEvent.KEYCODE_MOVE_END:
                moveCaret(keyCode, event.isShiftPressed());
                return true;
            case KeyEvent.KEYCODE_ENTER:
                if (!isSingleLine()) {
                    replaceSelection("\n");
                }
                return true;
            default:
                // GLFW sends character input on its Unicode channel. Consume
                // printable key-down events so they cannot insert twice.
                return event.isPrintingKey() || super.onKeyDown(keyCode, event);
        }
    }

    @Override
    public boolean onKeyMultiple(int keyCode, int repeatCount, KeyEvent event) {
        String characters = event.getCharacters();
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN && characters != null) {
            replaceSelection(characters);
            return true;
        }
        return super.onKeyMultiple(keyCode, repeatCount, event);
    }

    private void replaceSelection(CharSequence text) {
        replaceRange(getSelectionStart(), getSelectionEnd(), text);
    }

    private void replaceRange(int start, int end, CharSequence text) {
        int from = Math.min(start, end);
        int inserted = replaceText(from, Math.max(start, end), text);
        setSelection(from + inserted);
    }

    private void deleteSelectionOrAdjacent(boolean forward) {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        if (start != end) {
            replaceSelection("");
            return;
        }
        int caret = end;
        int from = caret;
        int to = caret;
        if (forward && caret < mEditable.length()) {
            to = Character.offsetByCodePoints(mEditable, caret, 1);
        } else if (!forward && caret > 0) {
            from = Character.offsetByCodePoints(mEditable, caret, -1);
        }
        if (from != to) {
            replaceRange(from, to, "");
        }
    }

    private void moveCaret(int keyCode, boolean extendSelection) {
        int anchor = getSelectionStart();
        int active = getSelectionEnd();
        boolean collapsed = anchor == active;
        if (!extendSelection && !collapsed
                && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                        || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            setSelection(keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                    ? Math.min(anchor, active) : Math.max(anchor, active));
            return;
        }
        int target = active;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (active > 0) {
                    target = Character.offsetByCodePoints(mEditable, active, -1);
                }
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (active < mEditable.length()) {
                    target = Character.offsetByCodePoints(mEditable, active, 1);
                }
                break;
            case KeyEvent.KEYCODE_MOVE_HOME:
                target = 0;
                break;
            case KeyEvent.KEYCODE_MOVE_END:
                target = mEditable.length();
                break;
            default:
                throw new IllegalArgumentException("Not a caret key: " + keyCode);
        }
        setSelection(extendSelection ? anchor : target, target);
    }

    @Override
    public boolean onCheckIsTextEditor() {
        return true;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.EditText";
    }

    /** Registration is inherited from TextView; kept here for API parity. */
    @Override
    public void addTextChangedListener(TextWatcher watcher) {
        super.addTextChangedListener(watcher);
    }
}
