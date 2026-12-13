package android.os;

/**
 * Tartine: the wake-lock facade. The desktop never suspends while the app is
 * open, so wake locks are reference-counted bookkeeping only.
 */
public class PowerManager {

    public static final int PARTIAL_WAKE_LOCK = 1;
    public static final int SCREEN_DIM_WAKE_LOCK = 6;
    public static final int SCREEN_BRIGHT_WAKE_LOCK = 10;
    public static final int FULL_WAKE_LOCK = 26;
    public static final int PROXIMITY_SCREEN_OFF_WAKE_LOCK = 32;

    public PowerManager() {
    }

    public WakeLock newWakeLock(int levelAndFlags, String tag) {
        return new WakeLock(levelAndFlags, tag);
    }

    public boolean isInteractive() {
        return true;
    }

    public boolean isScreenOn() {
        return true;
    }

    public void goToSleep(long time) {
    }

    public void wakeUp(long time) {
    }

    public final class WakeLock {
        private final int mFlags;
        private final String mTag;
        private int mCount;
        private boolean mReferenceCounted = true;

        WakeLock(int flags, String tag) {
            mFlags = flags;
            mTag = tag;
        }

        public void acquire() {
            mCount++;
        }

        public void acquire(long timeout) {
            acquire();
        }

        public void release() {
            if (mCount > 0) {
                mCount--;
            }
        }

        public boolean isHeld() {
            return mCount > 0;
        }

        public void setReferenceCounted(boolean value) {
            mReferenceCounted = value;
        }

        public boolean isReferenceCounted() {
            return mReferenceCounted;
        }

        public String getTag() {
            return mTag;
        }

        public int getFlags() {
            return mFlags;
        }
    }
}
