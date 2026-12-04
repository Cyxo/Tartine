package android.os;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Tartine: a parcelable bundle of primitive values and nested
 * PersistableBundles. Ported per-method from
 * aosp-frameworks-base/core/java/android/os/PersistableBundle.java (AOSP):
 * the typed put/get surface is inherited from {@link BaseBundle}, which
 * already maps every AOSP put/get onto a host map, so this class only owns
 * the persistence-specific additions.
 *
 * <p>The device stores a real parcel; the shell never crosses a process
 * boundary, so {@code writeToParcel} is inert and {@code readFromStream} /
 * {@code writeToStream} (only used by the system's job persistence) name the
 * gap until a consumer needs them.
 */
public class PersistableBundle extends BaseBundle
        implements Cloneable, Parcelable {

    /** AOSP PersistableBundle.java: CREATOR. */
    public static final Parcelable.Creator<PersistableBundle> CREATOR =
            new Parcelable.Creator<PersistableBundle>() {
                @Override
                public PersistableBundle createFromParcel(Parcel arg0) {
                    return new PersistableBundle();
                }

                @Override
                public PersistableBundle[] newArray(int arg0) {
                    return new PersistableBundle[arg0];
                }
            };

    /** AOSP PersistableBundle.java: EMPTY. */
    public static final PersistableBundle EMPTY = new PersistableBundle();

    public PersistableBundle() {
        super();
    }

    /** AOSP PersistableBundle(PersistableBundle): shallow copy. */
    public PersistableBundle(PersistableBundle arg0) {
        super(arg0);
    }

    /** AOSP PersistableBundle(int capacity): ignores the preallocation. */
    public PersistableBundle(int arg0) {
        super();
    }

    /** AOSP PersistableBundle.clone: shallow copy of the map. */
    @Override
    public Object clone() {
        return new PersistableBundle(this);
    }

    /** AOSP PersistableBundle.deepCopy: nested bundles are copied too. */
    public PersistableBundle deepCopy() {
        PersistableBundle copy = new PersistableBundle();
        for (String key : mMap.keySet()) {
            Object value = mMap.get(key);
            if (value instanceof PersistableBundle nested) {
                copy.mMap.put(key, nested.deepCopy());
            } else {
                copy.mMap.put(key, value);
            }
        }
        return copy;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    /** AOSP PersistableBundle.getPersistableBundle: nested bundle, or null. */
    public PersistableBundle getPersistableBundle(String arg0) {
        return typed(arg0, PersistableBundle.class);
    }

    /** AOSP PersistableBundle.putPersistableBundle: store a nested bundle. */
    public void putPersistableBundle(String arg0, PersistableBundle arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP PersistableBundle.readFromStream: job persistence not modelled. */
    public static PersistableBundle readFromStream(InputStream arg0) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: "
                + "Landroid/os/PersistableBundle;->readFromStream(Ljava/io/InputStream;)"
                + "Landroid/os/PersistableBundle;");
    }

    @Override
    public String toString() {
        return "PersistableBundle" + mMap.toString();
    }

    /** AOSP PersistableBundle.writeToParcel: no Binder driver, inert. */
    @Override
    public void writeToParcel(Parcel arg0, int arg1) {
    }

    /** AOSP PersistableBundle.writeToStream: job persistence not modelled. */
    public void writeToStream(OutputStream arg0) {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: "
                + "Landroid/os/PersistableBundle;->writeToStream(Ljava/io/OutputStream;)V");
    }
}
