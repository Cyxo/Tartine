package android.app;

import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;
import android.os.UserHandle;
import android.util.AndroidException;
import java.util.HashMap;
import java.util.Map;

    public class PendingIntent implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int FLAG_ALLOW_UNSAFE_IMPLICIT_INTENT = 16777216;
    public static final int FLAG_CANCEL_CURRENT = 268435456;
    public static final int FLAG_IMMUTABLE = 67108864;
    public static final int FLAG_MUTABLE = 33554432;
    public static final int FLAG_NO_CREATE = 536870912;
    public static final int FLAG_ONE_SHOT = 1073741824;
    public static final int FLAG_UPDATE_CURRENT = 134217728;

    // AOSP's INTENT_SENDER_* operation tags.
    private static final int TYPE_ACTIVITY = 1;
    private static final int TYPE_BROADCAST = 2;
    private static final int TYPE_SERVICE = 3;
    private static final int TYPE_FOREGROUND_SERVICE = 4;

    /**
     * AOSP keeps PendingIntent records in the system server, keyed by creator
     * package, operation type, request code and the intent's filter fields.
     * The shell keeps them per process so repeated get* calls return the same
     * operation and the FLAG_* creation contract still holds.
     */
    private static final Map<Key, PendingIntent> RECORDS = new HashMap<>();
    private static long nextRegistrationId;

    private final Context creatorContext;
    private final int type;
    private final int requestCode;
    private final int creatorUid;
    private final String creatorPackage;
    private final long registrationId;
    private volatile Intent[] intents;
    private volatile int flags;
    private volatile boolean canceled;

    private PendingIntent(Context context, int type, int requestCode,
            Intent[] intents, int flags) {
        this.creatorContext = context;
        this.type = type;
        this.requestCode = requestCode;
        this.creatorUid = Process.myUid();
        this.creatorPackage = context.getPackageName();
        this.registrationId = ++nextRegistrationId;
        this.intents = copy(intents);
        this.flags = flags;
    }

    public void cancel() {
        synchronized (RECORDS) {
            canceled = true;
            RECORDS.entrySet().removeIf(entry -> entry.getValue() == this);
        }
    }

    public int describeContents() {
        return 0;
    }

    public boolean equals(Object other) {
        return other instanceof PendingIntent
                && ((PendingIntent) other).registrationId == registrationId;
    }

    public static PendingIntent getActivities(Context arg0, int arg1,
            Intent[] arg2, int arg3) {
        return getActivities(arg0, arg1, arg2, arg3, null);
    }

    public static PendingIntent getActivities(Context arg0, int arg1,
            Intent[] arg2, int arg3, Bundle arg4) {
        return obtain(arg0, TYPE_ACTIVITY, arg1, arg2, arg3);
    }

    public static PendingIntent getActivity(Context arg0, int arg1,
            Intent arg2, int arg3) {
        return getActivity(arg0, arg1, arg2, arg3, null);
    }

    public static PendingIntent getActivity(Context arg0, int arg1,
            Intent arg2, int arg3, Bundle arg4) {
        return obtain(arg0, TYPE_ACTIVITY, arg1, new Intent[] {arg2}, arg3);
    }

    public static PendingIntent getBroadcast(Context arg0, int arg1,
            Intent arg2, int arg3) {
        return obtain(arg0, TYPE_BROADCAST, arg1, new Intent[] {arg2}, arg3);
    }

    public String getCreatorPackage() {
        return creatorPackage;
    }

    public int getCreatorUid() {
        return creatorUid;
    }

    public UserHandle getCreatorUserHandle() {
        return Process.myUserHandle();
    }

    public static PendingIntent getForegroundService(Context arg0, int arg1,
            Intent arg2, int arg3) {
        return obtain(arg0, TYPE_FOREGROUND_SERVICE, arg1,
                new Intent[] {arg2}, arg3);
    }

    public IntentSender getIntentSender() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/app/PendingIntent;->getIntentSender()Landroid/content/IntentSender;");
    }

    public static PendingIntent getService(Context arg0, int arg1,
            Intent arg2, int arg3) {
        return obtain(arg0, TYPE_SERVICE, arg1, new Intent[] {arg2}, arg3);
    }

    public String getTargetPackage() {
        return creatorPackage;
    }

    public int hashCode() {
        return Long.hashCode(registrationId);
    }

    public boolean isActivity() {
        return type == TYPE_ACTIVITY;
    }

    public boolean isBroadcast() {
        return type == TYPE_BROADCAST;
    }

    public boolean isForegroundService() {
        return type == TYPE_FOREGROUND_SERVICE;
    }

    public boolean isImmutable() {
        return (flags & FLAG_IMMUTABLE) != 0;
    }

    public boolean isService() {
        return type == TYPE_SERVICE;
    }

    public static PendingIntent readPendingIntentOrNullFromParcel(Parcel arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/app/PendingIntent;->readPendingIntentOrNullFromParcel(Landroid/os/Parcel;)Landroid/app/PendingIntent;");
    }

    public void send() throws CanceledException {
        send(creatorContext, 0, null);
    }

    public void send(Context arg0, int arg1, Intent arg2) throws CanceledException {
        send(arg0, arg1, arg2, null, null, null);
    }

    public void send(Context arg0, int arg1, Intent arg2,
            PendingIntent.OnFinished arg3, Handler arg4) throws CanceledException {
        send(arg0, arg1, arg2, arg3, arg4, null);
    }

    public void send(Context arg0, int arg1, Intent arg2,
            PendingIntent.OnFinished arg3, Handler arg4, String arg5)
            throws CanceledException {
        send(arg0, arg1, arg2, arg3, arg4, arg5, null);
    }

    /**
     * AOSP send: copies the stored intent, fills it in from the sender's
     * intent, dispatches it as the recorded operation, and reports the
     * result to an optional OnFinished callback. A one-shot record is
     * canceled afterwards.
     */
    public void send(Context arg0, int arg1, Intent arg2,
            PendingIntent.OnFinished arg3, Handler arg4, String arg5,
            Bundle arg6) throws CanceledException {
        if (canceled) {
            throw new CanceledException();
        }
        Context context = arg0 != null ? arg0 : creatorContext;
        Intent[] operations = intents;
        Intent last = null;
        for (Intent stored : operations) {
            last = new Intent(stored);
            if (arg2 != null) {
                last.fillIn(arg2, flags);
            }
            switch (type) {
                case TYPE_ACTIVITY:
                    context.startActivity(last);
                    break;
                case TYPE_BROADCAST:
                    context.sendBroadcast(last, arg5);
                    break;
                case TYPE_SERVICE:
                    context.startService(last);
                    break;
                case TYPE_FOREGROUND_SERVICE:
                    context.startForegroundService(last);
                    break;
                default:
                    throw new IllegalStateException(
                            "Unknown PendingIntent type " + type);
            }
        }
        if ((flags & FLAG_ONE_SHOT) != 0) {
            cancel();
        }
        if (arg3 != null) {
            Intent finished = last;
            Runnable delivery = () -> arg3.onSendFinished(
                    this, finished, arg1, null, null);
            if (arg4 != null) {
                arg4.post(delivery);
            } else {
                delivery.run();
            }
        }
    }

    public void send(Bundle arg0) throws CanceledException {
        send(creatorContext, 0, null, null, null, null, arg0);
    }

    public void send(int arg0) throws CanceledException {
        send(creatorContext, arg0, null);
    }

    public void send(int arg0, PendingIntent.OnFinished arg1,
            Handler arg2) throws CanceledException {
        send(creatorContext, arg0, null, arg1, arg2, null);
    }

    public String toString() {
        return "PendingIntent{type=" + type + " requestCode=" + requestCode
                + " package=" + creatorPackage + "}";
    }

    public static void writePendingIntentOrNullToParcel(PendingIntent arg0,
            Parcel arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/app/PendingIntent;->writePendingIntentOrNullToParcel(Landroid/app/PendingIntent;Landroid/os/Parcel;)V");
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/app/PendingIntent;->writeToParcel(Landroid/os/Parcel;I)V");
    }

    /** Test seam: forget every record without changing their objects. */
    static void resetForTests() {
        synchronized (RECORDS) {
            RECORDS.clear();
        }
    }

    private static PendingIntent obtain(Context context, int type,
            int requestCode, Intent[] intents, int flags) {
        if (context == null) {
            throw new NullPointerException("context");
        }
        if (intents == null || intents.length == 0 || intents[0] == null) {
            throw new NullPointerException("intent");
        }
        Key key = new Key(type, context.getPackageName(), requestCode,
                intents[intents.length - 1]);
        synchronized (RECORDS) {
            PendingIntent existing = RECORDS.get(key);
            if (existing != null) {
                if ((flags & FLAG_CANCEL_CURRENT) != 0) {
                    existing.cancel();
                } else if ((flags & FLAG_UPDATE_CURRENT) != 0) {
                    existing.intents = copy(intents);
                    return existing;
                } else {
                    return existing;
                }
            } else if ((flags & FLAG_NO_CREATE) != 0) {
                return null;
            }
            PendingIntent created = new PendingIntent(context, type,
                    requestCode, intents, flags);
            RECORDS.put(key, created);
            return created;
        }
    }

    private static Intent[] copy(Intent[] intents) {
        Intent[] copies = new Intent[intents.length];
        for (int i = 0; i < intents.length; i++) {
            if (intents[i] == null) {
                throw new NullPointerException("intent");
            }
            copies[i] = new Intent(intents[i]);
        }
        return copies;
    }

    /** AOSP PendingIntentRecord.Key: operation identity without extras. */
    private static final class Key {
        private final int type;
        private final String packageName;
        private final int requestCode;
        private final Intent intent;

        Key(int type, String packageName, int requestCode, Intent intent) {
            this.type = type;
            this.packageName = packageName;
            this.requestCode = requestCode;
            this.intent = new Intent(intent);
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key)) {
                return false;
            }
            Key key = (Key) other;
            return type == key.type
                    && requestCode == key.requestCode
                    && packageName.equals(key.packageName)
                    && intent.filterEquals(key.intent);
        }

        @Override
        public int hashCode() {
            return ((type * 31 + requestCode) * 31
                    + packageName.hashCode()) * 31
                    + intent.filterHashCode();
        }
    }

    /**
     * AOSP PendingIntent.CanceledException: thrown when send() is called on a
     * canceled or one-shot PendingIntent.
     */
    public static class CanceledException extends AndroidException {
        public CanceledException() {
        }

        public CanceledException(String name) {
            super(name);
        }

        public CanceledException(Exception cause) {
            super(cause);
        }
    }

        public static interface OnFinished {

        public abstract void onSendFinished(PendingIntent arg0, Intent arg1, int arg2, String arg3, Bundle arg4);
        }
    }
