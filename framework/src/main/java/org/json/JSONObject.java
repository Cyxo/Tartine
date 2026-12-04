package org.json;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * AOSP org.json.JSONObject: an unordered name/value map with JSON parsing and
 * serialization. The desktop mapping follows AOSP's value model (Boolean,
 * Number, String, JSONObject, JSONArray and the {@link #NULL} sentinel) and
 * the same coercion rules for the typed getters.
 */
public class JSONObject {

    /**
     * AOSP JSONObject.NULL: the sentinel a parsed {@code null} stores, so a
     * present-null is distinguishable from an absent key.
     */
    public static final Object NULL = new Object() {
        @Override
        public boolean equals(Object object) {
            return object == this || object == null;
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return "null";
        }
    };

    private final Map<String, Object> map;

    /** AOSP JSONObject(): an empty object. */
    public JSONObject() {
        map = new LinkedHashMap<>();
    }

    /** AOSP JSONObject(Map): copy the map's entries. */
    public JSONObject(Map<?, ?> copyFrom) {
        this();
        if (copyFrom != null) {
            for (Map.Entry<?, ?> entry : copyFrom.entrySet()) {
                if (entry.getKey() != null) {
                    map.put(entry.getKey().toString(), entry.getValue());
                }
            }
        }
    }

    /** AOSP JSONObject(String): parse a JSON object text. */
    public JSONObject(String json) throws JSONException {
        this(new JSONTokener(json));
    }

    /** AOSP JSONObject(JSONTokener): parse from "{" through "}". */
    public JSONObject(JSONTokener readFrom) throws JSONException {
        this();
        char c = readFrom.nextClean();
        if (c != '{') {
            throw readFrom.syntaxError(
                    "A JSONObject text must begin with '{'");
        }
        for (;;) {
            c = readFrom.nextClean();
            switch (c) {
                case 0:
                    throw readFrom.syntaxError(
                            "A JSONObject text must end with '}'");
                case '}':
                    return;
                default:
                    readFrom.back();
                    break;
            }
            String key = readFrom.nextValue().toString();
            c = readFrom.nextClean();
            if (c != ':') {
                throw readFrom.syntaxError("Expected a ':' after a key");
            }
            put(key, readFrom.nextValue());
            switch (readFrom.nextClean()) {
                case ',':
                case ';':
                    if (readFrom.nextClean() == '}') {
                        return;
                    }
                    readFrom.back();
                    break;
                case '}':
                    return;
                default:
                    throw readFrom.syntaxError("Expected a ',' or '}'");
            }
        }
    }

    /** AOSP JSONObject.put(String, Object): store a value, overwriting. */
    public JSONObject put(String name, Object value) throws JSONException {
        if (name == null) {
            throw new NullPointerException("name == null");
        }
        map.put(name, value == null ? NULL : value);
        return this;
    }

    /** AOSP JSONObject.putOpt: store only a non-null value. */
    public JSONObject putOpt(String name, Object value) throws JSONException {
        if (name != null && value != null) {
            return put(name, value);
        }
        return this;
    }

    /** AOSP JSONObject.put(String, boolean). */
    public JSONObject put(String name, boolean value) throws JSONException {
        return put(name, Boolean.valueOf(value));
    }

    /** AOSP JSONObject.put(String, double). */
    public JSONObject put(String name, double value) throws JSONException {
        return put(name, Double.valueOf(value));
    }

    /** AOSP JSONObject.put(String, int). */
    public JSONObject put(String name, int value) throws JSONException {
        return put(name, Integer.valueOf(value));
    }

    /** AOSP JSONObject.put(String, long). */
    public JSONObject put(String name, long value) throws JSONException {
        return put(name, Long.valueOf(value));
    }

    /** AOSP JSONObject.remove: drop a key, returning its value. */
    public Object remove(String name) {
        return map.remove(name);
    }

    /** AOSP JSONObject.has: whether the key is present. */
    public boolean has(String name) {
        return map.containsKey(name);
    }

    /** AOSP JSONObject.isNull: present-but-null, or absent. */
    public boolean isNull(String name) {
        Object value = map.get(name);
        return value == null || value == NULL;
    }

    /** AOSP JSONObject.get: the value, or an exception when absent. */
    public Object get(String name) throws JSONException {
        Object value = map.get(name);
        if (value == null) {
            throw new JSONException("No value for " + name);
        }
        return value;
    }

    /** AOSP JSONObject.opt: the value, or null when absent. */
    public Object opt(String name) {
        return map.get(name);
    }

    /** AOSP JSONObject.getBoolean. */
    public boolean getBoolean(String name) throws JSONException {
        Object value = get(name);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        throw typeMismatch(value, "Boolean");
    }

    /** AOSP JSONObject.optBoolean(String): false when absent. */
    public boolean optBoolean(String name) {
        return optBoolean(name, false);
    }

    /** AOSP JSONObject.optBoolean(String, boolean). */
    public boolean optBoolean(String name, boolean fallback) {
        Object value = opt(name);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        return fallback;
    }

    /** AOSP JSONObject.getDouble. */
    public double getDouble(String name) throws JSONException {
        Object value = get(name);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                // fall through to the type-mismatch error
            }
        }
        throw typeMismatch(value, "double");
    }

    /** AOSP JSONObject.optDouble(String): NaN when absent. */
    public double optDouble(String name) {
        return optDouble(name, Double.NaN);
    }

    /** AOSP JSONObject.optDouble(String, double). */
    public double optDouble(String name, double fallback) {
        Object value = opt(name);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    /** AOSP JSONObject.getInt. */
    public int getInt(String name) throws JSONException {
        Object value = get(name);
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
        throw typeMismatch(value, "int");
    }

    /** AOSP JSONObject.optInt(String): 0 when absent. */
    public int optInt(String name) {
        return optInt(name, 0);
    }

    /** AOSP JSONObject.optInt(String, int). */
    public int optInt(String name, int fallback) {
        Object value = opt(name);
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

    /** AOSP JSONObject.getLong. */
    public long getLong(String name) throws JSONException {
        Object value = get(name);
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
        throw typeMismatch(value, "long");
    }

    /** AOSP JSONObject.optLong(String): 0 when absent. */
    public long optLong(String name) {
        return optLong(name, 0L);
    }

    /** AOSP JSONObject.optLong(String, long). */
    public long optLong(String name, long fallback) {
        Object value = opt(name);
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

    /** AOSP JSONObject.getString. */
    public String getString(String name) throws JSONException {
        Object value = get(name);
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        throw typeMismatch(value, "String");
    }

    /** AOSP JSONObject.optString(String): "" when absent. */
    public String optString(String name) {
        return optString(name, "");
    }

    /** AOSP JSONObject.optString(String, String). */
    public String optString(String name, String fallback) {
        Object value = opt(name);
        if (value == null || value == NULL) {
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

    /** AOSP JSONObject.getJSONObject. */
    public JSONObject getJSONObject(String name) throws JSONException {
        Object value = get(name);
        if (value instanceof JSONObject) {
            return (JSONObject) value;
        }
        throw typeMismatch(value, "JSONObject");
    }

    /** AOSP JSONObject.optJSONObject: null unless the value is an object. */
    public JSONObject optJSONObject(String name) {
        Object value = opt(name);
        return value instanceof JSONObject ? (JSONObject) value : null;
    }

    /** AOSP JSONObject.getJSONArray. */
    public JSONArray getJSONArray(String name) throws JSONException {
        Object value = get(name);
        if (value instanceof JSONArray) {
            return (JSONArray) value;
        }
        throw typeMismatch(value, "JSONArray");
    }

    /** AOSP JSONObject.optJSONArray: null unless the value is an array. */
    public JSONArray optJSONArray(String name) {
        Object value = opt(name);
        return value instanceof JSONArray ? (JSONArray) value : null;
    }

    /** AOSP JSONObject.length: the number of keys. */
    public int length() {
        return map.size();
    }

    /** AOSP JSONObject.keys: an iterator over the keys in sorted order. */
    public Iterator<String> keys() {
        return new TreeMap<>(map).keySet().iterator();
    }

    /** AOSP JSONObject.names: the keys as a JSONArray, sorted. */
    public JSONArray names() {
        JSONArray out = new JSONArray();
        for (String key : new TreeMap<>(map).keySet()) {
            out.put(key);
        }
        return out;
    }

    /** AOSP JSONObject.toString: compact serialization. */
    @Override
    public String toString() {
        try {
            return toString(0);
        } catch (JSONException e) {
            return null;
        }
    }

    /** AOSP JSONObject.toString(int): indented serialization. */
    public String toString(int indentSpaces) throws JSONException {
        return write(new StringBuilder(), indentSpaces, 0).toString();
    }

    StringBuilder write(StringBuilder sb, int indent, int depth)
            throws JSONException {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            if (indent > 0) {
                sb.append('\n');
                indent(sb, indent, depth + 1);
                sb.append(quote(entry.getKey())).append(": ");
            } else {
                sb.append(quote(entry.getKey())).append(':');
            }
            writeValue(sb, entry.getValue(), indent, depth + 1);
        }
        if (indent > 0 && !map.isEmpty()) {
            sb.append('\n');
            indent(sb, indent, depth);
        }
        return sb.append('}');
    }

    static void indent(StringBuilder sb, int indent, int depth) {
        for (int i = 0; i < indent * depth; i++) {
            sb.append(' ');
        }
    }

    static void writeValue(StringBuilder sb, Object value, int indent,
            int depth) throws JSONException {
        if (value == null || value == NULL) {
            sb.append("null");
        } else if (value instanceof JSONObject) {
            ((JSONObject) value).write(sb, indent, depth);
        } else if (value instanceof JSONArray) {
            ((JSONArray) value).write(sb, indent, depth);
        } else if (value instanceof String) {
            sb.append(quote((String) value));
        } else if (value instanceof Number) {
            sb.append(numberToString((Number) value));
        } else if (value instanceof Boolean) {
            sb.append(value.toString());
        } else if (value instanceof Map) {
            new JSONObject((Map<?, ?>) value).write(sb, indent, depth);
        } else if (value instanceof Collection) {
            new JSONArray((Collection<?>) value).write(sb, indent, depth);
        } else {
            sb.append(quote(value.toString()));
        }
    }

    /** AOSP JSONObject.stringToValue: literal-to-Java coercion. */
    public static Object stringToValue(String string) {
        if (string.isEmpty()) {
            return string;
        }
        if ("true".equalsIgnoreCase(string)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(string)) {
            return Boolean.FALSE;
        }
        if ("null".equalsIgnoreCase(string)) {
            return NULL;
        }
        char initial = string.charAt(0);
        if ((initial >= '0' && initial <= '9') || initial == '-'
                || initial == '+') {
            try {
                if (string.indexOf('.') != -1 || string.indexOf('e') != -1
                        || string.indexOf('E') != -1 || "-0".equals(string)) {
                    Double result = Double.valueOf(string);
                    if (!result.isInfinite() && !result.isNaN()) {
                        return result;
                    }
                } else {
                    Long result = Long.valueOf(string);
                    if (result.longValue() == result.intValue()) {
                        return result.intValue();
                    }
                    return result;
                }
            } catch (NumberFormatException ignored) {
                // not a number after all
            }
        }
        return string;
    }

    static JSONException typeMismatch(Object value, String expected) {
        return new JSONException("Value " + value + " cannot be converted to "
                + expected);
    }

    /** AOSP JSONObject.numberToString: shortest round-tripping form. */
    public static String numberToString(Number number) throws JSONException {
        if (number == null) {
            throw new JSONException("Null pointer");
        }
        String string = number.toString();
        if (string.indexOf('.') > 0 && string.indexOf('e') < 0
                && string.indexOf('E') < 0) {
            while (string.endsWith("0")) {
                string = string.substring(0, string.length() - 1);
            }
            if (string.endsWith(".")) {
                string = string.substring(0, string.length() - 1);
            }
        }
        return string;
    }

    /** AOSP JSONObject.quote: escape a string into a JSON literal. */
    public static String quote(String data) {
        if (data == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(data.length() + 2);
        sb.append('"');
        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);
            switch (c) {
                case '"':
                case '\\':
                case '/':
                    sb.append('\\').append(c);
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                default:
                    if (c < ' ' || (c >= '\u0080' && c < '\u00a0')
                            || (c >= '\u2000' && c < '\u2100')) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.append('"').toString();
    }
}