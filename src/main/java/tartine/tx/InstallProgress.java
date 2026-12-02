package tartine.tx;

/**
 * Progress sink for a whole-app installation translation.
 *
 * <p>The installer reports the class total up front, then a monotonically
 * increasing completed count, and always ends with exactly one
 * {@link #finish} call. Parallel installs may report from a worker thread,
 * but calls for one install are serialized; {@link #start} and
 * {@link #finish} run on the caller thread. Implementations are free to
 * throttle updates; {@link #NONE} is the headless/test default.
 */
public interface InstallProgress {

    /** Silent progress for automated runs and tests. */
    InstallProgress NONE = new InstallProgress() {
    };

    /** Installation is starting; {@code total} may be zero for an empty app. */
    default void start(String packageName, int total) {
    }

    /** One or more classes were processed; never above {@code total}. */
    default void update(int completed, int total) {
    }

    /** Installation stopped; {@code success} is false after any failure. */
    default void finish(boolean success) {
    }
}
