package org.json;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * AOSP org.json.JSONArray: an ordered list with JSON parsing and
 * serialization. The desktop mapping keeps AOSP's value model and coercion
 * rules, backed by an {@link ArrayList}.
 */
public class JSONArray {

    private final List<Object> values;

    /** AOSP JSONArray(): an empty array. */
    public JSONArray() {
        values = new ArrayList<>();
    }

    /** AOSP JSONArray(Collection): copy the collection's elements. */
    public JSONArray(Collection<?> copyFrom) {
        this();
        if (copyFrom != null) {
            values.addAll(copyFrom);
        }
    }

    /** AOSP JSONArray(Object): copy a Java array's elements. */
    public JSONArray(Object array) throws JSONException {
        this();
        if (array == null || !array.getClass().isArray()) {
            throw new JSONException("Not a primitive array: "
                    + (array == null ? "null" : array.getClass()));
        }
        int length = Array.getLength(array);
        for (int i = 0; i < length; i++) {
            put(Array.get(array, i));
        }
    }

    /** AOSP JSONArray(String): parse a JSON array text. */
    public JSONArray(String json) throws JSONException {
        this(new JSONTokener(json));
    }

    /** AOSP JSONArray(JSONTokener): parse from "[" through "]". */
    public JSONArray(JSONTokener readFrom) throws JSONException {
        this();
        if (readFrom.nextClean() != '[') {
            throw readFrom.syntaxError(
                    "A JSONArray text must start with '['");
        }
        if (readFrom.nextClean() == ']') {
            return;
        }
        readFrom.back();
        for (;;) {
            if (readFrom.nextClean() == ',') {
                readFrom.back();
                put(JSONObject.NULL);
            } else {
                readFrom.back();
                put(readFrom.nextValue());
            }
            switch (readFrom.nextClean()) {
                case ';':
                case ',':
                    if (readFrom.nextClean() == ']') {
                        return;
                    }
                    readFrom.back();
                    break;
                case ']':
                    return;
                default:
                    throw readFrom.syntaxError("Expected a ',' or ']'");
            }
        }
    }

    /** AOSP JSONArray.length: the number of elements. */
    public int length() {
        return values.size();
    }

    /** AOSP JSONArray.put(Object): append an element. */
    public JSONArray put(Object value) {
        values.add(value == null ? JSONObject.NULL : value);
        return this;
    }

    /** AOSP JSONArray.put(int): append an int. */
    public JSONArray put(int value) {
        return put(Integer.valueOf(value));
    }

    /** AOSP JSONArray.put(long): append a long. */
    public JSONArray put(long value) {
        return put(Long.valueOf(value));
    }

    /** AOSP JSONArray.put(double): append a double. */
    public JSONArray put(double value) {
        return put(Double.valueOf(value));
    }

    /** AOSP JSONArray.put(int, Object): insert at an index. */
    public JSONArray put(int index, Object value) {
        values.add(index, value == null ? JSONObject.NULL : value);
        return this;
    }

    /** AOSP JSONArray.put(int, int): insert an int at an index. */
    public JSONArray put(int index, int value) {
        return put(index, Integer.valueOf(value));
    }

    /** AOSP JSONArray.put(int, long): insert a long at an index. */
    public JSONArray put(int index, long value) {
        return put(index, Long.valueOf(value));
    }

    /** AOSP JSONArray.get: the element, or an exception when out of range. */
    public Object get(int index) throws JSONException {
        if (index < 0 || index >= values.size()) {
            throw new JSONException("Index " + index + " out of range [0.."
                    + values.size() + ")");
        }
        return values.get(index);
    }

    /** AOSP JSONArray.opt: the element, or null when out of range. */
    public Object opt(int index) {
        return index < 0 || index >= values.size() ? null : values.get(index);
    }

    /** AOSP JSONArray.isNull: absent or the NULL sentinel. */
    public boolean isNull(int index) {
        Object value = opt(index);
        return value == null || value == JSONObject.NULL;
    }

    /** AOSP JSONArray.getBoolean. */
    public boolean getBoolean(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        throw JSONObject.typeMismatch(value, "Boolean");
    }

    /** AOSP JSONArray.getDouble. */
    public double getDouble(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        throw JSONObject.typeMismatch(value, "double");
    }

    /** AOSP JSONArray.getInt. */
    public int getInt(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        throw JSONObject.typeMismatch(value, "int");
    }

    /** AOSP JSONArray.getLong. */
    public long getLong(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        throw JSONObject.typeMismatch(value, "long");
    }

    /** AOSP JSONArray.getString. */
    public String getString(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        throw JSONObject.typeMismatch(value, "String");
    }

    /** AOSP JSONArray.optString(int): "" when absent. */
    public String optString(int index) {
        return optString(index, "");
    }

    /** AOSP JSONArray.optString(int, String). */
    public String optString(int index, String fallback) {
        Object value = opt(index);
        if (value == null || value == JSONObject.NULL) {
            return fallback;
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        return fallback;
    }

    /** AOSP JSONArray.optInt(int): 0 when absent. */
    public int optInt(int index) {
        return optInt(index, 0);
    }

    /** AOSP JSONArray.optInt(int, int). */
    public int optInt(int index, int fallback) {
        Object value = opt(index);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    /** AOSP JSONArray.optLong(int): 0 when absent. */
    public long optLong(int index) {
        return optLong(index, 0L);
    }

    /** AOSP JSONArray.optLong(int, long). */
    public long optLong(int index, long fallback) {
        Object value = opt(index);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    /** AOSP JSONArray.getJSONObject. */
    public JSONObject getJSONObject(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof JSONObject) {
            return (JSONObject) value;
        }
        throw JSONObject.typeMismatch(value, "JSONObject");
    }

    /** AOSP JSONArray.optJSONObject: null unless the element is an object. */
    public JSONObject optJSONObject(int index) {
        Object value = opt(index);
        return value instanceof JSONObject ? (JSONObject) value : null;
    }

    /** AOSP JSONArray.getJSONArray. */
    public JSONArray getJSONArray(int index) throws JSONException {
        Object value = get(index);
        if (value instanceof JSONArray) {
            return (JSONArray) value;
        }
        throw JSONObject.typeMismatch(value, "JSONArray");
    }

    /** AOSP JSONArray.toString: compact serialization. */
    @Override
    public String toString() {
        try {
            return toString(0);
        } catch (JSONException e) {
            return null;
        }
    }

    /** AOSP JSONArray.toString(int): indented serialization. */
    public String toString(int indentSpaces) throws JSONException {
        return write(new StringBuilder(), indentSpaces, 0).toString();
    }

    StringBuilder write(StringBuilder sb, int indent, int depth)
            throws JSONException {
        sb.append('[');
        if (!values.isEmpty()) {
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                if (indent > 0) {
                    sb.append('\n');
                    JSONObject.indent(sb, indent, depth + 1);
                }
                JSONObject.writeValue(sb, values.get(i), indent, depth + 1);
            }
            if (indent > 0) {
                sb.append('\n');
                JSONObject.indent(sb, indent, depth);
            }
        }
        return sb.append(']');
    }
}