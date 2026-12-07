package android.view.autofill;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * AOSP {@code android.view.autofill.AutofillValue}: the typed value a view
 * would give an autofill service. The desktop shell has no autofill service,
 * but Compose's semantics still snapshots text fields into one of these on
 * every traversal, so the value semantics are real: exactly one of text,
 * date, toggle or list is set, and the other getters reject the mismatch.
 */
public final class AutofillValue implements Parcelable {

    private static final int TYPE_TEXT = 1;
    private static final int TYPE_DATE = 2;
    private static final int TYPE_TOGGLE = 3;
    private static final int TYPE_LIST = 4;

    public static final Parcelable.Creator<AutofillValue> CREATOR =
            new Parcelable.Creator<AutofillValue>() {
                @Override
                public AutofillValue createFromParcel(Parcel source) {
                    int type = source.readInt();
                    switch (type) {
                        case TYPE_TEXT:
                            return forText(source.readString());
                        case TYPE_DATE:
                            return forDate(source.readLong());
                        case TYPE_TOGGLE:
                            return forToggle(source.readInt() != 0);
                        case TYPE_LIST:
                            return forList(source.readInt());
                        default:
                            throw new IllegalArgumentException(
                                    "unknown autofill type: " + type);
                    }
                }

                @Override
                public AutofillValue[] newArray(int size) {
                    return new AutofillValue[size];
                }
            };

    private final int type;
    private final CharSequence textValue;
    private final long dateValue;
    private final boolean toggleValue;
    private final int listValue;

    private AutofillValue(int type, CharSequence textValue, long dateValue,
            boolean toggleValue, int listValue) {
        this.type = type;
        this.textValue = textValue;
        this.dateValue = dateValue;
        this.toggleValue = toggleValue;
        this.listValue = listValue;
    }

    /** AOSP forText: a text field's current contents (may be null). */
    public static AutofillValue forText(CharSequence value) {
        return new AutofillValue(TYPE_TEXT, value, 0L, false, 0);
    }

    /** AOSP forDate: a date picker's value in milliseconds. */
    public static AutofillValue forDate(long value) {
        return new AutofillValue(TYPE_DATE, null, value, false, 0);
    }

    /** AOSP forToggle: a checkbox or switch state. */
    public static AutofillValue forToggle(boolean value) {
        return new AutofillValue(TYPE_TOGGLE, null, 0L, value, 0);
    }

    /** AOSP forList: a spinner's selected index. */
    public static AutofillValue forList(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("value must be non-negative");
        }
        return new AutofillValue(TYPE_LIST, null, 0L, false, value);
    }

    public CharSequence getTextValue() {
        if (type != TYPE_TEXT) {
            throw new IllegalStateException("not a text value: " + this);
        }
        return textValue;
    }

    public long getDateValue() {
        if (type != TYPE_DATE) {
            throw new IllegalStateException("not a date value: " + this);
        }
        return dateValue;
    }

    public boolean getToggleValue() {
        if (type != TYPE_TOGGLE) {
            throw new IllegalStateException("not a toggle value: " + this);
        }
        return toggleValue;
    }

    public int getListValue() {
        if (type != TYPE_LIST) {
            throw new IllegalStateException("not a list value: " + this);
        }
        return listValue;
    }

    public boolean isText() {
        return type == TYPE_TEXT;
    }

    public boolean isDate() {
        return type == TYPE_DATE;
    }

    public boolean isToggle() {
        return type == TYPE_TOGGLE;
    }

    public boolean isList() {
        return type == TYPE_LIST;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel destination, int flags) {
        destination.writeInt(type);
        switch (type) {
            case TYPE_TEXT:
                destination.writeString(textValue == null ? null
                        : textValue.toString());
                break;
            case TYPE_DATE:
                destination.writeLong(dateValue);
                break;
            case TYPE_TOGGLE:
                destination.writeInt(toggleValue ? 1 : 0);
                break;
            case TYPE_LIST:
                destination.writeInt(listValue);
                break;
            default:
                throw new IllegalStateException("unknown type: " + type);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AutofillValue value)) {
            return false;
        }
        if (type != value.type) {
            return false;
        }
        switch (type) {
            case TYPE_TEXT:
                return java.util.Objects.equals(textValue, value.textValue);
            case TYPE_DATE:
                return dateValue == value.dateValue;
            case TYPE_TOGGLE:
                return toggleValue == value.toggleValue;
            case TYPE_LIST:
                return listValue == value.listValue;
            default:
                return false;
        }
    }

    @Override
    public int hashCode() {
        int result = 31 + type;
        switch (type) {
            case TYPE_TEXT:
                return 31 * result + java.util.Objects.hashCode(textValue);
            case TYPE_DATE:
                return 31 * result + (int) (dateValue ^ (dateValue >>> 32));
            case TYPE_TOGGLE:
                return 31 * result + (toggleValue ? 1 : 0);
            case TYPE_LIST:
                return 31 * result + listValue;
            default:
                return result;
        }
    }

    @Override
    public String toString() {
        switch (type) {
            case TYPE_TEXT:
                return "AutofillValue [text=" + textValue + "]";
            case TYPE_DATE:
                return "AutofillValue [date=" + dateValue + "]";
            case TYPE_TOGGLE:
                return "AutofillValue [toggle=" + toggleValue + "]";
            case TYPE_LIST:
                return "AutofillValue [list=" + listValue + "]";
            default:
                return "AutofillValue [unknown]";
        }
    }
}
