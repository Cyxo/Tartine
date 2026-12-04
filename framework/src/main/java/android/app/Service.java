package android.app;

import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.IBinder;

/**
 * Tartine: minimal skeleton for the translation spike. Ported per-method from
 * aosp-frameworks-base/core/java/android/app/Service.java (AOSP):
 * <ul>
 *   <li>The AOSP ctor chains {@code super(null)} — the shell Service has no
 *       attached base context until the (absent) ActivityThread attach
 *       handshake runs.</li>
 *   <li>{@code getApplication} answers the process application; the shell
 *       lazily owns one per service, matching how the shell's
 *       {@link Activity#getApplication} stands in for the process singleton
 *       until the launch pipeline seeds the real instance.</li>
 *   <li>{@code startForeground}/{@code stopForeground} record the foreground
 *       state and notification the same way AOSP's ActiveServices does, but
 *       there is no status-bar presenter: the recorded notification is never
 *       shown.</li>
 *   <li>{@code stopSelf*}/{@code stopSelfResult} model the living-services
 *       registry as absent, so they change no state (AOSP returns early when
 *       the activity manager is null).</li>
 * </ul>
 */
public abstract class Service extends ContextWrapper
        implements ComponentCallbacks2 {

    /** AOSP Service.java: START_CONTINUATION_MASK. */
    public static final int START_CONTINUATION_MASK = 0xf;
    /** AOSP Service.java: START_STICKY_COMPATIBILITY. */
    public static final int START_STICKY_COMPATIBILITY = 0;
    /** AOSP Service.java: START_STICKY. */
    public static final int START_STICKY = 1;
    /** AOSP Service.java: START_NOT_STICKY. */
    public static final int START_NOT_STICKY = 2;
    /** AOSP Service.java: START_REDELIVER_INTENT. */
    public static final int START_REDELIVER_INTENT = 3;
    /** AOSP Service.java: START_FLAG_REDELIVERY. */
    public static final int START_FLAG_REDELIVERY = 0x0001;
    /** AOSP Service.java: START_FLAG_RETRY. */
    public static final int START_FLAG_RETRY = 0x0002;
    /** AOSP Service.java: STOP_FOREGROUND_REMOVE. */
    public static final int STOP_FOREGROUND_REMOVE = 1 << 0;
    /** AOSP Service.java: STOP_FOREGROUND_DETACH. */
    public static final int STOP_FOREGROUND_DETACH = 1 << 1;
    /** AOSP Service.java: STOP_FOREGROUND_LEGACY. */
    public static final int STOP_FOREGROUND_LEGACY = 1 << 2;

    public Service() {
        // AOSP Service(): the shell Service has no attached base context yet.
        super(null);
    }

    /**
     * AOSP Service.attachBaseContext: delegates to ContextWrapper. The host
     * plays the ActivityThread role and opens this package method.
     */
    @Override
    public void attachBaseContext(Context arg0) {
        super.attachBaseContext(arg0);
    }

    /**
     * AOSP ActivityThread attaches the process {@link Application} to the
     * service; the shell has no attach handshake, so it lazily owns one
     * (matching {@link Activity#getApplication}).
     */
    public final Application getApplication() {
        if (mApplication == null) {
            mApplication = new Application();
        }
        return mApplication;
    }

    private Application mApplication;

    /** AOSP Service.onCreate: empty, subclasses override. */
    public void onCreate() {
    }

    /** AOSP Service.onStart: empty, subclasses override. */
    public void onStart(Intent arg0, int arg1) {
    }

    /**
     * AOSP Service.onStartCommand: the default forwards to
     * {@code onStart} and asks the system to restart the service as sticky.
     */
    public int onStartCommand(Intent arg0, int arg1, int arg2) {
        onStart(arg0, arg2);
        return START_STICKY;
    }

    /** AOSP Service.onBind: subclasses return the service's binder. */
    public abstract IBinder onBind(Intent arg0);

    /** AOSP Service.onUnbind default: no rebind desired. */
    public boolean onUnbind(Intent arg0) {
        return false;
    }

    /** AOSP Service.onRebind default: empty. */
    public void onRebind(Intent arg0) {
    }

    /** AOSP Service.onTaskRemoved default: empty. */
    public void onTaskRemoved(Intent arg0) {
    }

    /** AOSP Service.onConfigurationChanged default: empty. */
    @Override
    public void onConfigurationChanged(Configuration arg0) {
    }

    /** AOSP Service.onLowMemory default: empty. */
    @Override
    public void onLowMemory() {
    }

    /** AOSP Service.onTrimMemory default: empty. */
    @Override
    public void onTrimMemory(int arg0) {
    }

    /** AOSP Service.onDestroy: empty, subclasses override. */
    public void onDestroy() {
    }

    /**
     * AOSP Service.startForeground(int, Notification): promote the service to
     * the foreground. There is no status-bar presenter, so the notification
     * is recorded but never shown.
     */
    public final void startForeground(int arg0, Notification arg1) {
        startForeground(arg0, arg1, 0);
    }

    /** AOSP Service.startForeground(int, Notification, int). */
    public final void startForeground(int arg0, Notification arg1, int arg2) {
        mForeground = true;
        mForegroundId = arg0;
        mForegroundNotification = arg1;
        mForegroundServiceType = arg2;
    }

    /**
     * AOSP Service.stopForeground(boolean): remove = STOP_FOREGROUND_REMOVE,
     * otherwise detach the notification.
     */
    public final void stopForeground(boolean arg0) {
        stopForeground(arg0 ? STOP_FOREGROUND_REMOVE
                : STOP_FOREGROUND_DETACH);
    }

    /** AOSP Service.stopForeground(int flags). */
    public final void stopForeground(int arg0) {
        mForeground = false;
        if ((arg0 & STOP_FOREGROUND_REMOVE) != 0) {
            mForegroundNotification = null;
        }
    }

    /**
     * AOSP Service.stopSelf: ask the system to stop this service. The shell
     * runs no living-services registry, so no state changes.
     */
    public final void stopSelf() {
        stopSelf(-1);
    }

    /** AOSP Service.stopSelf(int): id-scoped stop, no registry yet. */
    public final void stopSelf(int arg0) {
    }

    /** AOSP Service.stopSelfResult(int): false without a registry. */
    public final boolean stopSelfResult(int arg0) {
        return false;
    }

    /** AOSP Service.getForegroundServiceType: recorded startForeground type. */
    public final int getForegroundServiceType() {
        return mForegroundServiceType;
    }

    private boolean mForeground;
    private int mForegroundId;
    private int mForegroundServiceType;
    private Notification mForegroundNotification;
}
