package android.database.sqlite;

import java.io.Closeable;

/**
 * AOSP SQLiteClosable: reference counting with a single terminal callback.
 * The shell keeps the same contract so cursors/statements release their JDBC
 * resources exactly once, on close or when the last reference goes away.
 */
    public class SQLiteClosable implements Closeable {

    private int referenceCount = 1;
    private boolean closed;

    public SQLiteClosable() {
    }

    public void acquireReference() {
        synchronized (this) {
            if (closed) {
                throw new IllegalStateException(
                        "attempt to re-open an already-closed object: " + this);
            }
            referenceCount++;
        }
    }

    public void close() {
        releaseReference();
    }

    /** Called once, when the last reference is released. */
    protected void onAllReferencesReleased() {
    }

    protected void onAllReferencesReleasedFromContainer() {
        onAllReferencesReleased();
    }

    public void releaseReference() {
        boolean release = false;
        synchronized (this) {
            if (closed) {
                return;
            }
            if (--referenceCount == 0) {
                closed = true;
                release = true;
            }
        }
        if (release) {
            onAllReferencesReleased();
        }
    }

    public void releaseReferenceFromContainer() {
        releaseReference();
    }
    }
