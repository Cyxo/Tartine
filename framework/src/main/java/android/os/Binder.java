package android.os;

import java.io.FileDescriptor;

/**
 * Binder IPC core — the desktop shell runs no Binder driver. A Tartine
 * {@link Binder} is a live, local-only {@link IBinder}: it reports itself
 * alive and local, but every transaction is inert because nothing crosses a
 * process boundary. Guests may reference/catch it and framework types can
 * return one from {@code onBind}.
 */
public class Binder implements IBinder {

    public Binder() {
    }

    @Override
    public void dump(FileDescriptor arg0, String[] arg1) {
    }

    @Override
    public void dumpAsync(FileDescriptor arg0, String[] arg1) {
    }

    /** A local binder has no interface descriptor. */
    @Override
    public String getInterfaceDescriptor() {
        return null;
    }

    /** A local binder is always alive. */
    @Override
    public boolean isBinderAlive() {
        return true;
    }

    /** Death notifications never fire without a driver. */
    @Override
    public void linkToDeath(IBinder.DeathRecipient arg0, int arg1) {
    }

    /** A local binder always answers a ping. */
    @Override
    public boolean pingBinder() {
        return true;
    }

    /** No local interface: the caller keeps using the proxy. */
    @Override
    public IInterface queryLocalInterface(String arg0) {
        return null;
    }

    /** No driver, so no transaction is ever delivered. */
    @Override
    public boolean transact(int arg0, Parcel arg1, Parcel arg2, int arg3) {
        return false;
    }

    /** Nothing was linked, so the unlink trivially succeeds. */
    @Override
    public boolean unlinkToDeath(IBinder.DeathRecipient arg0, int arg1) {
        return true;
    }
}
