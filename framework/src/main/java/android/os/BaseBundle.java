package android.os;

import java.util.HashMap;
import java.util.Set;

/**
 * Desktop mapping (Tartine). Ported per-method from
 * aosp-frameworks-base/core/java/android/os/BaseBundle.java (AOSP):
 * <ul>
 *   <li>{@code mMap} (AOSP line 105, {@code ArrayMap<String, Object>}) — a
 *       host {@link HashMap} stand-in until android.util.ArrayMap ports;
 *       put/get/remove semantics match.</li>
 *   <li>AOSP's parcel-backed lazy table is not ported: a desktop Bundle is
 *       always materialized, so {@code unparcel()} is a no-op.</li>
 *   <li>{@code mClassLoader} (AOSP line 140/157): a null construction loader
 *       resolves to the bundle's own classloader, so it is never null.</li>
 *   <li>Typed getters mirror AOSP's {@code (Boolean) o} casts: a null value
 *       yields the documented default and a wrong-typed value logs through
 *       AOSP {@code typeWarning()} then returns the default — mirrored
 *       without a logging backend.</li>
 * </ul>
 * Methods still throwing below are unreferenced gaps, keeping the
 * gap-driven loop.
 */
public class BaseBundle {

    /** AOSP BaseBundle line 105. */
    HashMap<String, Object> mMap = new HashMap<>();

    /** AOSP BaseBundle line 140. */
    private ClassLoader mClassLoader;

    /**
     * AOSP BaseBundle(ClassLoader, capacity): null loader means the app's
     * own loader, which on the shell is the sandboxed guest facade published
     * through {@link tartine.fw.GuestLoaders} (never the host framework's).
     */
    BaseBundle(ClassLoader loader, int capacity) {
        mClassLoader = loader == null ? tartine.fw.GuestLoaders.get() : loader;
        mMap = new HashMap<>();
    }

    BaseBundle() {
        this((ClassLoader) null, 0);
    }

    BaseBundle(BaseBundle from) {
        mClassLoader = from.mClassLoader;
        mMap = new HashMap<>(from.mMap);
    }

    public void clear() {
        mMap.clear();
    }

    public boolean containsKey(String arg0) {
        return mMap.containsKey(arg0);
    }

    public Object get(String arg0) {
        return mMap.get(arg0);
    }

    public boolean getBoolean(String arg0) {
        return getBoolean(arg0, false);
    }

    /** AOSP getBoolean(key, defaultValue): null -> default; cast-miss -> default. */
    public boolean getBoolean(String arg0, boolean arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Boolean) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getBooleanArray: value-or-null typed get. */
    public boolean[] getBooleanArray(String arg0) {
        return typed(arg0, boolean[].class);
    }

    /** Typed Bundle read: cast, or null when absent/wrong-typed. */
    @SuppressWarnings("unchecked")
    <T> T typed(String arg0, Class<T> cls) {
        Object value = mMap.get(arg0);
        if (value == null) {
            return null;
        }
        try {
            return (T) value;
        } catch (ClassCastException e) {
            return null;
        }
    }

    /** AOSP getDouble(key): getDouble(key, 0.0). */
    public double getDouble(String arg0) {
        return getDouble(arg0, 0.0);
    }

    /** AOSP getDouble(key, defaultValue). */
    public double getDouble(String arg0, double arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Double) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getDoubleArray: value-or-null typed get. */
    public double[] getDoubleArray(String arg0) {
        return typed(arg0, double[].class);
    }

    /** AOSP getInt(key): getInt(key, 0). */
    public int getInt(String arg0) {
        return getInt(arg0, 0);
    }

    /** AOSP getInt(key, defaultValue). */
    public int getInt(String arg0, int arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Integer) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getIntArray: value-or-null typed get. */
    public int[] getIntArray(String arg0) {
        return typed(arg0, int[].class);
    }

    public long getLong(String arg0) {
        return getLong(arg0, 0L);
    }

    public long getLong(String arg0, long arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (Long) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getLongArray: value-or-null typed get. */
    public long[] getLongArray(String arg0) {
        return typed(arg0, long[].class);
    }

    public String getString(String arg0) {
        return getString(arg0, null);
    }

    public String getString(String arg0, String arg1) {
        Object o = mMap.get(arg0);
        if (o == null) {
            return arg1;
        }
        try {
            return (String) o;
        } catch (ClassCastException e) {
            return arg1;
        }
    }

    /** AOSP getStringArray: value-or-null typed get. */
    public String[] getStringArray(String arg0) {
        return typed(arg0, String[].class);
    }

    public boolean isEmpty() {
        return mMap.isEmpty();
    }

    public Set<String> keySet() {
        return mMap.keySet();
    }

    /** AOSP BaseBundle(ClassLoader, capacity): host loader pairing. */
    public ClassLoader getClassLoader() {
        return mClassLoader;
    }

    public void putAll(PersistableBundle arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/BaseBundle;->putAll(Landroid/os/PersistableBundle;)V");
    }

    public void putBoolean(String arg0, boolean arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putBooleanArray(key, value). */
    public void putBooleanArray(String arg0, boolean[] arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putDouble(key, value). */
    public void putDouble(String arg0, double arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putDoubleArray(key, value). */
    public void putDoubleArray(String arg0, double[] arg1) {
        mMap.put(arg0, arg1);
    }

    public void putInt(String arg0, int arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putIntArray(key, value). */
    public void putIntArray(String arg0, int[] arg1) {
        mMap.put(arg0, arg1);
    }

    public void putLong(String arg0, long arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putLongArray(key, value). */
    public void putLongArray(String arg0, long[] arg1) {
        mMap.put(arg0, arg1);
    }

    public void putString(String arg0, String arg1) {
        mMap.put(arg0, arg1);
    }

    /** AOSP putStringArray(key, value). */
    public void putStringArray(String arg0, String[] arg1) {
        mMap.put(arg0, arg1);
    }

    public void remove(String arg0) {
        mMap.remove(arg0);
    }

    public int size() {
        return mMap.size();
    }
}
