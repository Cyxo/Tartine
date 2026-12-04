package org.json;

/**
 * AOSP org.json.JSONException: the checked exception raised by every JSON
 * parse/serialize operation. Dartine/AOSP-compatible: a plain checked
 * exception carrying the failure's character position in its message.
 */
public class JSONException extends Exception {

    public JSONException(String message) {
        super(message);
    }

    public JSONException(String message, Throwable cause) {
        super(message, cause);
    }

    public JSONException(Throwable cause) {
        super(cause);
    }
}