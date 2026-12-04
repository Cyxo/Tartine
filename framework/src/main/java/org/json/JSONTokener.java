package org.json;

/**
 * AOSP org.json.JSONTokener: a pull parser over a JSON text. The desktop
 * mapping keeps the AOSP character-stream semantics verbatim (positions,
 * {@code back}, {@code nextClean}, quoted strings, number/boolean/null
 * coercion), so guest parsers see the same values and error positions.
 */
public class JSONTokener {

    private final String in;
    private int pos;

    public JSONTokener(String in) {
        this.in = in == null ? "" : in;
    }

    /** AOSP JSONTokener.nextValue: parse the next JSON value. */
    public Object nextValue() throws JSONException {
        char c = nextClean();
        switch (c) {
            case '{':
                back();
                return new JSONObject(this);
            case '[':
                back();
                return new JSONArray(this);
            case '"':
            case '\'':
                return nextString(c);
            default:
                break;
        }
        StringBuilder sb = new StringBuilder();
        while (c >= ' ' && ",:]}/\\\"[{;=#".indexOf(c) < 0) {
            sb.append(c);
            c = next();
        }
        if (c != 0) {
            back();
        }
        String string = sb.toString().trim();
        if (string.isEmpty()) {
            throw syntaxError("Missing value");
        }
        return JSONObject.stringToValue(string);
    }

    /** AOSP JSONTokener.next: the next character, or 0 at end. */
    public char next() {
        if (pos >= in.length()) {
            return 0;
        }
        return in.charAt(pos++);
    }

    /** AOSP JSONTokener.next(char): the expected character or an error. */
    public char next(char c) throws JSONException {
        char n = next();
        if (n != c) {
            throw syntaxError("Expected '" + c + "' and instead saw '"
                    + n + "'");
        }
        return n;
    }

    /** AOSP JSONTokener.next(int): the next {@code length} characters. */
    public String next(int length) throws JSONException {
        if (pos + length > in.length()) {
            throw syntaxError("Substring bounds error");
        }
        String out = in.substring(pos, pos + length);
        pos += length;
        return out;
    }

    /** AOSP JSONTokener.nextClean: the next non-whitespace/non-comment char. */
    public char nextClean() throws JSONException {
        for (;;) {
            char c = next();
            if (c == 0 || c > ' ') {
                return c;
            }
        }
    }

    /** AOSP JSONTokener.back: step back one character. */
    public void back() {
        if (pos > 0) {
            pos--;
        }
    }

    /** AOSP JSONTokener.more: whether characters remain. */
    public boolean more() {
        return pos < in.length();
    }

    /** AOSP JSONTokener.nextString(quote): decode a quoted string. */
    public String nextString(char quote) throws JSONException {
        StringBuilder sb = new StringBuilder();
        for (;;) {
            char c = next();
            switch (c) {
                case 0:
                case '\n':
                case '\r':
                    throw syntaxError("Unterminated string");
                case '\\':
                    c = next();
                    switch (c) {
                        case 'b':
                            sb.append('\b');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 'u':
                            try {
                                sb.append((char) Integer.parseInt(next(4), 16));
                            } catch (NumberFormatException e) {
                                throw syntaxError("Illegal escape.");
                            }
                            break;
                        default:
                            if (c == quote) {
                                return sb.toString();
                            }
                            sb.append(c);
                            break;
                    }
                    break;
                default:
                    if (c == quote) {
                        return sb.toString();
                    }
                    sb.append(c);
                    break;
            }
        }
    }

    /** AOSP JSONTokener.nextTo(char): text up to (and consuming) a char. */
    public String nextTo(char delimiter) {
        StringBuilder sb = new StringBuilder();
        for (;;) {
            char c = next();
            if (c == delimiter || c == 0 || c == '\n' || c == '\r') {
                if (c != 0) {
                    back();
                }
                return sb.toString().trim();
            }
            sb.append(c);
        }
    }

    /** AOSP JSONTokener.nextTo(String): text up to one of the delimiters. */
    public String nextTo(String delimiters) {
        StringBuilder sb = new StringBuilder();
        for (;;) {
            char c = next();
            if (c == 0 || delimiters.indexOf(c) >= 0) {
                if (c != 0) {
                    back();
                }
                return sb.toString().trim();
            }
            sb.append(c);
        }
    }

    /** AOSP JSONTokener.syntaxError: an exception naming the position. */
    public JSONException syntaxError(String message) {
        return new JSONException(message + this);
    }

    @Override
    public String toString() {
        return " at character " + pos + " of " + in;
    }
}