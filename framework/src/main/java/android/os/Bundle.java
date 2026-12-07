package android.os;

import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Desktop mapping (Tartine). Ported per-method from
 * aosp-frameworks-base/core/java/android/os/Bundle.java (AOSP): the
 * table lives in BaseBundle (mMap); the reference-type putters/getters
 * below are plain value stores (AOSP putBundle/putParcelable family:
 * {@code mMap.put(key, value)}) and typed getters with the documented
 * default on absence or wrong-typed value. Parcel game (CREATOR,
 * writeToParcel) stays a named gap until the Parcel seam lands.
 */
    public class Bundle extends BaseBundle implements Cloneable, Parcelable {

    public static Parcelable.Creator CREATOR;
    public static Bundle EMPTY;

    public Bundle() {
        super(null, 0);
    }

    /** AOSP Bundle(Bundle): super copy + mFlags; flags are host-irrelevant. */
    public Bundle(Bundle arg0) {
        super(arg0);
    }

    public Bundle(PersistableBundle arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;-><init>(Landroid/os/PersistableBundle;)V");
    }

    public Bundle(int arg0) {
        super(null, arg0);
    }

    public Bundle(ClassLoader arg0) {
        super(arg0, 0);
    }

    public void clear() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->clear()V");
    }

    public Object clone() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->clone()Ljava/lang/Object;");
    }

    public Bundle deepCopy() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->deepCopy()Landroid/os/Bundle;");
    }

    /** AOSP Bundle.describeContents: no special parcelable contents. */
    public int describeContents() {
        return 0;
    }

    public IBinder getBinder(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->getBinder(Ljava/lang/String;)Landroid/os/IBinder;");
    }

    /** AOSP getBundle(key). */
    public Bundle getBundle(String arg0) {
        Object o = mMap.get(arg0);
        try {
            return (Bundle) o;
        } catch (ClassCastException e) {
            return null;
        }
    }

    /** AOSP getByte(key): getByte(key, (byte) 0). */
    public byte getByte(String arg0) {
        Byte value = getByte(arg0, (byte) 0);
        return value == null ? 0 : value;
    }

    /** AOSP getByte(key, defaultValue), boxed like the device. */
    public Byte getByte(String arg0, byte arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Byte) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getByteArray: value-or-null typed get. */
    public byte[] getByteArray(String arg0) {
        return typed(arg0, byte[].class);
    }

    /** AOSP getChar(key): getChar(key, (char) 0). */
    public char getChar(String arg0) {
        return getChar(arg0, (char) 0);
    }

    /** AOSP getChar(key, defaultValue). */
    public char getChar(String arg0, char arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Character) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getCharArray: value-or-null typed get. */
    public char[] getCharArray(String arg0) {
        return typed(arg0, char[].class);
    }

    /** AOSP getCharSequence(key): null -> null; cast-miss -> null. */
    public CharSequence getCharSequence(String arg0) {
        return getCharSequence(arg0, null);
    }

    public CharSequence getCharSequence(String arg0, CharSequence arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (CharSequence) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getCharSequenceArray: value-or-null typed get. */
    public CharSequence[] getCharSequenceArray(String arg0) {
        return typed(arg0, CharSequence[].class);
    }

    /** AOSP getCharSequenceArrayList: value-or-null typed get. */
    public ArrayList<CharSequence> getCharSequenceArrayList(String arg0) {
        return typedList(arg0, ArrayList.class);
    }

    /** AOSP getClassLoader(): super (BaseBundle never leaves it null). */
    public ClassLoader getClassLoader() {
        return super.getClassLoader();
    }

    public float getFloat(String arg0) {
        return getFloat(arg0, 0.0f);
    }

    /** AOSP getFloat(key, defaultValue). */
    public float getFloat(String arg0, float arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Float) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getFloatArray: value-or-null typed get. */
    public float[] getFloatArray(String arg0) {
        return typed(arg0, float[].class);
    }

    /** AOSP getIntegerArrayList(key): value-or-null typed get. */
    public ArrayList<Integer> getIntegerArrayList(String arg0) {
        return typedList(arg0, ArrayList.class);
    }

    private <T extends List<?>> T typedList(String arg0, Class<T> cls) {
        Object o = mMap.get(arg0);
        try {
            return cls.cast(o);
        } catch (ClassCastException e) {
            return null;
        }
    }

    /**
     * AOSP Bundle.getParcelable(key): the type variable is Parcelable-bounded,
     * so the erased descriptor returns {@code Landroid/os/Parcelable;}. Guest
     * call sites compiled against the SDK link that exact signature.
     */
    @SuppressWarnings("unchecked")
    public <T extends Parcelable> T getParcelable(String arg0) {
        Object value = mMap.get(arg0);
        try {
            return (T) value;
        } catch (ClassCastException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T getParcelable(String arg0, Class<T> arg1) {
        Object value = mMap.get(arg0);
        if (value == null || (arg1 != null && !arg1.isInstance(value))) {
            return null;
        }
        return (T) value;
    }

    /** AOSP getParcelableArray: value-or-null typed get. */
    public Parcelable[] getParcelableArray(String arg0) {
        return typed(arg0, Parcelable[].class);
    }

    /** AOSP getParcelableArray(key, clazz): typed array or null. */
    @SuppressWarnings("unchecked")
    public <T> T[] getParcelableArray(String arg0, Class<T> arg1) {
        Object value = mMap.get(arg0);
        if (!(value instanceof Object[])) {
            return null;
        }
        Object[] values = (Object[]) value;
        if (arg1 != null) {
            for (Object item : values) {
                if (item != null && !arg1.isInstance(item)) {
                    return null;
                }
            }
        }
        return (T[]) values;
    }

    public <T> ArrayList<T> getParcelableArrayList(String arg0) {
        // Erased AOSP contract: (ArrayList<T>) mMap.get(key) or null.
        Object o = mMap.get(arg0);
        try {
            return (ArrayList<T>) o;
        } catch (ClassCastException e) {
            return null;
        }
    }

    /** AOSP getParcelableArrayList(key, clazz): typed list or null. */
    @SuppressWarnings("unchecked")
    public <T> ArrayList<T> getParcelableArrayList(String arg0,
            Class<? extends T> arg1) {
        Object value = mMap.get(arg0);
        if (!(value instanceof ArrayList)) {
            return null;
        }
        ArrayList<?> values = (ArrayList<?>) value;
        if (arg1 != null) {
            for (Object item : values) {
                if (item != null && !arg1.isInstance(item)) {
                    return null;
                }
            }
        }
        return (ArrayList<T>) values;
    }

    /** AOSP getSerializable(key). */
    public Serializable getSerializable(String arg0) {
        Object o = mMap.get(arg0);
        try {
            return (Serializable) o;
        } catch (ClassCastException e) {
            return null;
        }
    }

    /** AOSP getSerializable(key, clazz): Serializable-bounded type variable. */
    @SuppressWarnings("unchecked")
    public <T extends Serializable> T getSerializable(String arg0, Class<T> arg1) {
        Object value = mMap.get(arg0);
        if (value == null || (arg1 != null && !arg1.isInstance(value))) {
            return null;
        }
        try {
            return (T) value;
        } catch (ClassCastException e) {
            return null;
        }
    }

    /** AOSP getShort(key): getShort(key, (short) 0). */
    public short getShort(String arg0) {
        return getShort(arg0, (short) 0);
    }

    /** AOSP getShort(key, defaultValue). */
    public short getShort(String arg0, short arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Short) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getShortArray: value-or-null typed get. */
    public short[] getShortArray(String arg0) {
        return typed(arg0, short[].class);
    }

    public Size getSize(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->getSize(Ljava/lang/String;)Landroid/util/Size;");
    }

    public SizeF getSizeF(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->getSizeF(Ljava/lang/String;)Landroid/util/SizeF;");
    }

    public <T> SparseArray<T> getSparseParcelableArray(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->getSparseParcelableArray(Ljava/lang/String;)Landroid/util/SparseArray;");
    }

    public <T> SparseArray<T> getSparseParcelableArray(String arg0, Class<? extends T> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->getSparseParcelableArray(Ljava/lang/String;Ljava/lang/Class;)Landroid/util/SparseArray;");
    }

    /** AOSP getStringArrayList(key): value-or-null typed get. */
    public ArrayList<String> getStringArrayList(String arg0) {
        return typedList(arg0, ArrayList.class);
    }

    public boolean hasFileDescriptors() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->hasFileDescriptors()Z");
    }

    /** AOSP Bundle.putAll(bundle): unparcel() is a no-op; table copy. */
    public void putAll(Bundle arg0) {
        mMap.putAll(arg0.mMap);
    }

    public void putBinder(String arg0, IBinder arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->putBinder(Ljava/lang/String;Landroid/os/IBinder;)V");
    }

    /** AOSP putBundle(key, value). */
    public void putBundle(String arg0, Bundle arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putByte(key, value). */
    public void putByte(String arg0, byte arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putByteArray(key, value). */
    public void putByteArray(String arg0, byte[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putChar(key, value). */
    public void putChar(String arg0, char arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putCharArray(key, value). */
    public void putCharArray(String arg0, char[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putCharSequence(key, value). */
    public void putCharSequence(String arg0, CharSequence arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putCharSequenceArray(key, value). */
    public void putCharSequenceArray(String arg0, CharSequence[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putCharSequenceArrayList(key, value). */
    public void putCharSequenceArrayList(String arg0,
            ArrayList<CharSequence> arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putFloat(key, value). */
    public void putFloat(String arg0, float arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putFloatArray(key, value). */
    public void putFloatArray(String arg0, float[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putIntegerArrayList(key, value). */
    public void putIntegerArrayList(String arg0, ArrayList<Integer> arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putParcelable(key, value): the Parcelable is stored as-is. */
    public void putParcelable(String arg0, Parcelable arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putParcelableArray(key, value). */
    public void putParcelableArray(String arg0, Parcelable[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putParcelableArrayList(key, value). */
    public void putParcelableArrayList(String arg0, ArrayList<? extends Parcelable> arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putSerializable(key, value). */
    public void putSerializable(String arg0, Serializable arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putShort(key, value). */
    public void putShort(String arg0, short arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putShortArray(key, value). */
    public void putShortArray(String arg0, short[] arg1) {
        mMap.put(arg0, arg1);
    }

    public void putSize(String arg0, Size arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->putSize(Ljava/lang/String;Landroid/util/Size;)V");
    }

    public void putSizeF(String arg0, SizeF arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->putSizeF(Ljava/lang/String;Landroid/util/SizeF;)V");
    }

    public void putSparseParcelableArray(String arg0, SparseArray<? extends Parcelable> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->putSparseParcelableArray(Ljava/lang/String;Landroid/util/SparseArray;)V");
    }

    /** AOSP putStringArrayList(key, value). */
    public void putStringArrayList(String arg0, ArrayList<String> arg1) {
        mMap.put(arg0, arg1);
    }

    public void readFromParcel(Parcel arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->readFromParcel(Landroid/os/Parcel;)V");
    }

    /** AOSP remove(key): drop the value (no-op when absent). */
    public void remove(String arg0) {
        mMap.remove(arg0);
    }

    public void setClassLoader(ClassLoader arg0) {
        // AOSP: the loader used to unmarshal Parcelables in this bundle.
        // The shell keeps live objects, so the value is metadata only; null
        // is legal and means "no loader".
        mClassLoader = arg0;
    }

    public String toString() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->toString()Ljava/lang/String;");
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Bundle;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    }
