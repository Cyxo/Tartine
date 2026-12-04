package android.database;

/**
 * AOSP CursorIndexOutOfBoundsException: a cursor position outside the result
 * window. Raised by cursor implementations when an index is out of range.
 */
public class CursorIndexOutOfBoundsException extends RuntimeException {

    public CursorIndexOutOfBoundsException(int arg0, int arg1) {
        super("Index " + arg0 + " requested, with a size of " + arg1);
    }

    public CursorIndexOutOfBoundsException(String arg0) {
        super(arg0);
    }
}
