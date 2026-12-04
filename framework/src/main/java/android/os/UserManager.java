package android.os;

import android.content.Context;

/**
 * AOSP {@code android.os.UserManager} for the single-user shell.
 *
 * <p>Tartine runs one sandboxed foreground user that is always unlocked, so
 * the user-state queries answer the same way a primary-user device does:
 * {@link #isUserUnlocked()} and {@link #isUserRunning(UserHandle)} are true
 * and the application-restrictions bundle is empty (no device policy
 * restrictions are installed). GMS reads these from its auth, measurement
 * and phenotype components during application startup.
 */
public class UserManager {

    private final Context mContext;

    /** Shell constructor; guests obtain the instance from the Context. */
    public UserManager(Context context) {
        mContext = context;
    }

    /** The context this manager was created for. */
    public Context getContext() {
        return mContext;
    }

    /** The shell's single user is always unlocked. */
    public boolean isUserUnlocked() {
        return true;
    }

    /** The shell's single user is always running. */
    public boolean isUserRunning(UserHandle user) {
        return true;
    }

    /** AOSP application restrictions; none are installed in the shell. */
    public Bundle getApplicationRestrictions(String packageName) {
        return new Bundle();
    }
}
