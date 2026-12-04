package android.os;

/**
 * AOSP {@code android.os.Message}: the payload a {@link Handler} delivers.
 *
 * <p>The desktop Handler dispatches inline, so the message carries the same
 * fields the platform does (what/arg1/arg2/obj, an optional data Bundle, a
 * Runnable callback and the target Handler) and {@link #sendToTarget()}
 * hands it straight to that Handler. There is no recycled pool: allocation
 * goes through {@code new}, which is indistinguishable to callers.
 */
public class Message implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public int arg1;
    public int arg2;
    public Object obj;
    public Messenger replyTo;
    public int sendingUid;
    public int what;

    Handler target;
    Runnable callback;
    private Bundle data;
    long when;
    private boolean asynchronous;

    public Message() {
    }

    public void copyFrom(Message arg0) {
        what = arg0.what;
        arg1 = arg0.arg1;
        arg2 = arg0.arg2;
        obj = arg0.obj;
        replyTo = arg0.replyTo;
        sendingUid = arg0.sendingUid;
        target = arg0.target;
        callback = arg0.callback;
        data = arg0.data == null ? null : new Bundle(arg0.data);
        when = arg0.when;
        asynchronous = arg0.asynchronous;
    }

    public int describeContents() {
        return 0;
    }

    public Runnable getCallback() {
        return callback;
    }

    public Bundle getData() {
        if (data == null) {
            data = new Bundle();
        }
        return data;
    }

    public Handler getTarget() {
        return target;
    }

    public long getWhen() {
        return when;
    }

    public boolean isAsynchronous() {
        return asynchronous;
    }

    public static Message obtain() {
        return new Message();
    }

    public static Message obtain(Handler arg0) {
        Message message = new Message();
        message.target = arg0;
        return message;
    }

    public static Message obtain(Handler arg0, int arg1) {
        Message message = obtain(arg0);
        message.what = arg1;
        return message;
    }

    public static Message obtain(Handler arg0, int arg1, int arg2, int arg3) {
        Message message = obtain(arg0, arg1);
        message.arg1 = arg2;
        message.arg2 = arg3;
        return message;
    }

    public static Message obtain(Handler arg0, int arg1, int arg2, int arg3,
            Object arg4) {
        Message message = obtain(arg0, arg1, arg2, arg3);
        message.obj = arg4;
        return message;
    }

    public static Message obtain(Handler arg0, int arg1, Object arg2) {
        Message message = obtain(arg0, arg1);
        message.obj = arg2;
        return message;
    }

    public static Message obtain(Handler arg0, Runnable arg1) {
        Message message = obtain(arg0);
        message.callback = arg1;
        return message;
    }

    public static Message obtain(Message arg0) {
        Message message = new Message();
        message.copyFrom(arg0);
        return message;
    }

    public Bundle peekData() {
        return data;
    }

    /** AOSP recycle: clear the payload for reuse. */
    public void recycle() {
        what = 0;
        arg1 = 0;
        arg2 = 0;
        obj = null;
        replyTo = null;
        sendingUid = 0;
        data = null;
        callback = null;
        target = null;
        when = 0;
        asynchronous = false;
    }

    public void sendToTarget() {
        target.sendMessage(this);
    }

    public void setAsynchronous(boolean arg0) {
        asynchronous = arg0;
    }

    public void setData(Bundle arg0) {
        data = arg0;
    }

    public void setTarget(Handler arg0) {
        target = arg0;
    }

    public String toString() {
        return "{ when=" + when + " what=" + what + " arg1=" + arg1
                + " arg2=" + arg2 + " obj=" + obj + " target=" + target + " }";
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Message;->writeToParcel(Landroid/os/Parcel;I)V");
    }
}
