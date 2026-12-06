package android.content;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * AOSP ContentValues: an insertion-ordered String -> value map. Values are
 * the scalar types SQLite can bind (String, boxed numbers, byte[], null).
 */
    public class ContentValues implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final String TAG = "ContentValues";

    private final LinkedHashMap<String, Object> values;

    public ContentValues() {
        values = new LinkedHashMap<>();
    }

    /** AOSP copy constructor: copies the source's entries. */
    public ContentValues(ContentValues arg0) {
        values = new LinkedHashMap<>(arg0.values);
    }

    /** AOSP ContentValues(int): pre-sizes the map. */
    public ContentValues(int arg0) {
        values = new LinkedHashMap<>(arg0);
    }

    public void clear() {
        values.clear();
    }

    public boolean containsKey(String arg0) {
        return values.containsKey(arg0);
    }

    public int describeContents() {
        return 0;
    }

    public boolean equals(Object arg0) {
        return arg0 instanceof ContentValues
                && values.equals(((ContentValues) arg0).values);
    }

    public Object get(String arg0) {
        return values.get(arg0);
    }

    public Boolean getAsBoolean(String arg0) {
        Object value = values.get(arg0);
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() != 0;
        }
        return Boolean.valueOf(value.toString());
    }

    public Byte getAsByte(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).byteValue()
                : value == null ? null : Byte.valueOf(value.toString());
    }

    public byte[] getAsByteArray(String arg0) {
        Object value = values.get(arg0);
        return value instanceof byte[] ? (byte[]) value : null;
    }

    public Double getAsDouble(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).doubleValue()
                : value == null ? null : Double.valueOf(value.toString());
    }

    public Float getAsFloat(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).floatValue()
                : value == null ? null : Float.valueOf(value.toString());
    }

    public Integer getAsInteger(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).intValue()
                : value == null ? null : Integer.valueOf(value.toString());
    }

    public Long getAsLong(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).longValue()
                : value == null ? null : Long.valueOf(value.toString());
    }

    public Short getAsShort(String arg0) {
        Object value = values.get(arg0);
        return value instanceof Number ? ((Number) value).shortValue()
                : value == null ? null : Short.valueOf(value.toString());
    }

    public String getAsString(String arg0) {
        Object value = values.get(arg0);
        return value == null ? null : value.toString();
    }

    public int hashCode() {
        return values.hashCode();
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public Set<String> keySet() {
        return values.keySet();
    }

    public void put(String arg0, byte[] arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Boolean arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Byte arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Double arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Float arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Integer arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Long arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, Short arg1) {
        values.put(arg0, arg1);
    }

    public void put(String arg0, String arg1) {
        values.put(arg0, arg1);
    }

    public void putAll(ContentValues arg0) {
        values.putAll(arg0.values);
    }

    public void putNull(String arg0) {
        values.put(arg0, null);
    }

    public void remove(String arg0) {
        values.remove(arg0);
    }

    public int size() {
        return values.size();
    }

    public String toString() {
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return result.toString();
    }

    public Set<Map.Entry<String, Object>> valueSet() {
        return values.entrySet();
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/ContentValues;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    }
