package android.view.inputmethod;

import android.os.Bundle;
import android.os.LocaleList;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Printer;
import android.view.autofill.AutofillId;
import java.util.List;
import java.util.Objects;
import java.util.Set;

    public class EditorInfo implements InputType, Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int IME_ACTION_DONE = 6;
    public static final int IME_ACTION_GO = 2;
    public static final int IME_ACTION_NEXT = 5;
    public static final int IME_ACTION_NONE = 1;
    public static final int IME_ACTION_PREVIOUS = 7;
    public static final int IME_ACTION_SEARCH = 3;
    public static final int IME_ACTION_SEND = 4;
    public static final int IME_ACTION_UNSPECIFIED = 0;
    public static final int IME_FLAG_FORCE_ASCII = -2147483648;
    public static final int IME_FLAG_NAVIGATE_NEXT = 134217728;
    public static final int IME_FLAG_NAVIGATE_PREVIOUS = 67108864;
    public static final int IME_FLAG_NO_ACCESSORY_ACTION = 536870912;
    public static final int IME_FLAG_NO_ENTER_ACTION = 1073741824;
    public static final int IME_FLAG_NO_EXTRACT_UI = 268435456;
    public static final int IME_FLAG_NO_FULLSCREEN = 33554432;
    public static final int IME_FLAG_NO_PERSONALIZED_LEARNING = 16777216;
    public static final int IME_MASK_ACTION = 255;
    public static final int IME_NULL = 0;
    public int actionId;
    public CharSequence actionLabel;
    public String[] contentMimeTypes;
    public Bundle extras;
    public int fieldId;
    public String fieldName;
    public LocaleList hintLocales;
    public CharSequence hintText;
    public int imeOptions;
    public int initialCapsMode;
    public int initialSelEnd;
    public int initialSelStart;
    public int inputType;
    public CharSequence label;
    public String packageName;
    public String privateImeOptions;

    static final int MEMORY_EFFICIENT_TEXT_LENGTH = 2048;
    static final int MAX_INITIAL_SELECTION_LENGTH =
            MEMORY_EFFICIENT_TEXT_LENGTH / 2;

    private SurroundingText initialSurroundingText;
    private AutofillId autofillId;
    private int initialToolType;
    private boolean stylusHandwritingEnabled;
    private boolean writingToolsEnabled = true;
    private List<Class<? extends HandwritingGesture>> supportedGestures =
            List.of();
    private Set<Class<? extends PreviewableHandwritingGesture>>
            supportedGesturePreviews = Set.of();

    /** AOSP EditorInfo(): the empty editor description views fill in. */
    public EditorInfo() {
    }

    public int describeContents() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/inputmethod/EditorInfo;->describeContents()I");
    }

    public void dump(Printer arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/inputmethod/EditorInfo;->dump(Landroid/util/Printer;Ljava/lang/String;)V");
    }

    public AutofillId getAutofillId() {
        return autofillId;
    }

    /** AOSP EditorInfo.getInitialSelectedText. */
    public CharSequence getInitialSelectedText(int flags) {
        if (initialSurroundingText == null) {
            return null;
        }
        int sourceStart = Math.min(initialSelStart, initialSelEnd);
        int sourceEnd = Math.max(initialSelStart, initialSelEnd);
        int start = initialSurroundingText.getSelectionStart();
        int end = initialSurroundingText.getSelectionEnd();
        int selectionLength = Math.abs(end - start);
        if (initialSelStart < 0 || initialSelEnd < 0
                || selectionLength != sourceEnd - sourceStart) {
            return null;
        }
        start = Math.min(start, end);
        end = start + selectionLength;
        return (flags & InputConnection.GET_TEXT_WITH_STYLES) != 0
                ? initialSurroundingText.getText().subSequence(start, end)
                : TextUtils.substring(initialSurroundingText.getText(), start,
                        end);
    }

    /** AOSP EditorInfo.getInitialSurroundingText, bounded around selection. */
    public SurroundingText getInitialSurroundingText(int beforeLength,
            int afterLength, int flags) {
        if (beforeLength < 0 || afterLength < 0) {
            throw new IllegalArgumentException("lengths must be nonnegative");
        }
        if (initialSurroundingText == null) {
            return null;
        }
        int length = initialSurroundingText.getText().length();
        int start = initialSurroundingText.getSelectionStart();
        int end = initialSurroundingText.getSelectionEnd();
        int selectionStart = Math.min(start, end);
        int selectionEnd = Math.max(start, end);
        int before = Math.min(beforeLength, selectionStart);
        int after = Math.min(selectionEnd + afterLength, length);
        int offset = selectionStart - before;
        CharSequence newText =
                (flags & InputConnection.GET_TEXT_WITH_STYLES) != 0
                ? initialSurroundingText.getText().subSequence(offset, after)
                : TextUtils.substring(initialSurroundingText.getText(), offset,
                        after);
        int newSelectionEnd = Math.min(selectionEnd - offset, length);
        return new SurroundingText(newText, before, newSelectionEnd,
                initialSurroundingText.getOffset() + offset);
    }

    /** AOSP EditorInfo.getInitialTextAfterCursor. */
    public CharSequence getInitialTextAfterCursor(int length, int flags) {
        if (initialSurroundingText == null) {
            return null;
        }
        int textLength = initialSurroundingText.getText().length();
        int selectionEnd = Math.max(initialSurroundingText.getSelectionStart(),
                initialSurroundingText.getSelectionEnd());
        int count = Math.min(length, textLength - selectionEnd);
        return (flags & InputConnection.GET_TEXT_WITH_STYLES) != 0
                ? initialSurroundingText.getText().subSequence(selectionEnd,
                        selectionEnd + count)
                : TextUtils.substring(initialSurroundingText.getText(),
                        selectionEnd, selectionEnd + count);
    }

    /** AOSP EditorInfo.getInitialTextBeforeCursor. */
    public CharSequence getInitialTextBeforeCursor(int length, int flags) {
        if (initialSurroundingText == null) {
            return null;
        }
        int selectionStart = Math.min(
                initialSurroundingText.getSelectionStart(),
                initialSurroundingText.getSelectionEnd());
        int count = Math.min(length, selectionStart);
        return (flags & InputConnection.GET_TEXT_WITH_STYLES) != 0
                ? initialSurroundingText.getText().subSequence(
                        selectionStart - count, selectionStart)
                : TextUtils.substring(initialSurroundingText.getText(),
                        selectionStart - count, selectionStart);
    }

    public int getInitialToolType() {
        return initialToolType;
    }

    public Set<Class<? extends PreviewableHandwritingGesture>>
            getSupportedHandwritingGesturePreviews() {
        return supportedGesturePreviews;
    }

    public List<Class<? extends HandwritingGesture>>
            getSupportedHandwritingGestures() {
        return supportedGestures;
    }

    public boolean isStylusHandwritingEnabled() {
        return stylusHandwritingEnabled;
    }

    public boolean isWritingToolsEnabled() {
        return writingToolsEnabled;
    }

    public final void makeCompatible(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/inputmethod/EditorInfo;->makeCompatible(I)V");
    }

    public void setAutofillId(AutofillId autofillId) {
        this.autofillId = autofillId;
    }

    /**
     * AOSP EditorInfo.setInitialSurroundingSubText: retain a bounded snapshot
     * around the selection, while never exposing password input to an IME.
     */
    public void setInitialSurroundingSubText(CharSequence subText,
            int subTextStart) {
        Objects.requireNonNull(subText);
        if (isPasswordInputType(inputType)) {
            initialSurroundingText = null;
            return;
        }
        int selectionStart = initialSelStart > initialSelEnd
                ? initialSelEnd - subTextStart : initialSelStart - subTextStart;
        int selectionEnd = initialSelStart > initialSelEnd
                ? initialSelStart - subTextStart : initialSelEnd - subTextStart;
        int length = subText.length();
        if (subTextStart < 0 || selectionStart < 0 || selectionEnd > length) {
            initialSurroundingText = null;
            return;
        }
        if (length <= MEMORY_EFFICIENT_TEXT_LENGTH) {
            initialSurroundingText = new SurroundingText(subText,
                    selectionStart, selectionEnd, subTextStart);
            return;
        }
        trimLongSurroundingText(subText, selectionStart, selectionEnd,
                subTextStart);
    }

    /** AOSP EditorInfo.setInitialSurroundingText. */
    public void setInitialSurroundingText(CharSequence sourceText) {
        setInitialSurroundingSubText(sourceText, 0);
    }

    private static boolean isPasswordInputType(int type) {
        int variation = type & (TYPE_MASK_CLASS | TYPE_MASK_VARIATION);
        return variation == (TYPE_CLASS_TEXT | TYPE_TEXT_VARIATION_PASSWORD)
                || variation
                == (TYPE_CLASS_TEXT | TYPE_TEXT_VARIATION_WEB_PASSWORD)
                || variation
                == (TYPE_CLASS_NUMBER | TYPE_NUMBER_VARIATION_PASSWORD);
    }

    /** AOSP's 4:1 before/after quota, preserving selections up to 1024. */
    private void trimLongSurroundingText(CharSequence subText, int start,
            int end, int subTextStart) {
        int sourceSelectionLength = end - start;
        int newSelectionLength =
                sourceSelectionLength > MAX_INITIAL_SELECTION_LENGTH
                ? 0 : sourceSelectionLength;
        int beforeCursorLength = start;
        int afterCursorLength = subText.length() - end;
        int available = MEMORY_EFFICIENT_TEXT_LENGTH - newSelectionLength;
        int possibleBefore = Math.min(beforeCursorLength, (int) (0.8 * available));
        int newAfterLength = Math.min(afterCursorLength, available - possibleBefore);
        int newBeforeLength = Math.min(beforeCursorLength,
                available - newAfterLength);
        int newBeforeHead = beforeCursorLength - newBeforeLength;
        if (isCutOnSurrogate(subText, start - newBeforeLength, true)) {
            newBeforeHead++;
            newBeforeLength--;
        }
        if (isCutOnSurrogate(subText, end + newAfterLength - 1, false)) {
            newAfterLength--;
        }
        CharSequence trimmed;
        if (newSelectionLength != sourceSelectionLength) {
            CharSequence before = subText.subSequence(newBeforeHead,
                    newBeforeHead + newBeforeLength);
            CharSequence after = subText.subSequence(end,
                    end + newAfterLength);
            trimmed = TextUtils.concat(new CharSequence[] {before, after});
        } else {
            int newLength = newBeforeLength + newSelectionLength + newAfterLength;
            trimmed = subText.subSequence(newBeforeHead,
                    newBeforeHead + newLength);
        }
        int newSelectionHead = newBeforeLength;
        int newOffset = subTextStart + start - newSelectionHead;
        initialSurroundingText = new SurroundingText(trimmed,
                newSelectionHead, newSelectionHead + newSelectionLength,
                newOffset);
    }

    private static boolean isCutOnSurrogate(CharSequence text, int position,
            boolean head) {
        return head ? Character.isLowSurrogate(text.charAt(position))
                : Character.isHighSurrogate(text.charAt(position));
    }

    public void setInitialToolType(int toolType) {
        initialToolType = toolType;
    }

    public void setStylusHandwritingEnabled(boolean enabled) {
        stylusHandwritingEnabled = enabled;
    }

    public void setSupportedHandwritingGesturePreviews(
            Set<Class<? extends PreviewableHandwritingGesture>> gestures) {
        supportedGesturePreviews = Set.copyOf(gestures);
    }

    public void setSupportedHandwritingGestures(
            List<Class<? extends HandwritingGesture>> gestures) {
        supportedGestures = List.copyOf(gestures);
    }

    public void setWritingToolsEnabled(boolean enabled) {
        writingToolsEnabled = enabled;
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/inputmethod/EditorInfo;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    }
