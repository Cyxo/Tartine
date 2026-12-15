package android.content;

import android.os.IBinder;

    public interface ServiceConnection {

    /** AOSP default: binding-death notifications are opt-in. */
    public default void onBindingDied(ComponentName arg0) {
    }

    /** AOSP default: a null binding needs no callback from older clients. */
    public default void onNullBinding(ComponentName arg0) {
    }

    public abstract void onServiceConnected(ComponentName arg0, IBinder arg1);

    public abstract void onServiceDisconnected(ComponentName arg0);
    }
