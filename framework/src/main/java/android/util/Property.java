package android.util;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * AOSP {@code android.util.Property}: a named, typed mutable value on a host
 * object. {@link #of} resolves the conventional {@code getName()}/{@code
 * isName()}/{@code setName(value)} accessors (or a public field) reflectively,
 * exactly like AOSP's package-private {@code ReflectiveProperty}; subclasses
 * such as {@code View.TRANSLATION_Z} may instead override {@link #get} and
 * {@link #set} directly.
 */
public class Property<T, V> {

    private final String mName;
    private final Class<V> mType;

    /** AOSP Property(Class, String): name and type identify the property. */
    public Property(Class<V> type, String name) {
        mType = type;
        mName = name;
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public Property() {
        this(null, null);
    }

    /**
     * AOSP declares this abstract; the skeleton surface is concrete, so an
     * un-overridden base getter reports the gap instead of silently returning
     * a default value.
     */
    public V get(T object) {
        throw new UnsupportedOperationException(
                "Property " + mName + " does not implement get()");
    }

    /** AOSP Property.set: a read-only property refuses the write. */
    public void set(T object, V value) {
        throw new UnsupportedOperationException("Property " + getName() + " is read-only");
    }

    /** AOSP Property.isReadOnly: writable unless a subclass says otherwise. */
    public boolean isReadOnly() {
        return false;
    }

    /** AOSP Property.of: reflective accessor lookup on the host class. */
    public static <T, V> Property<T, V> of(Class<T> hostType, Class<V> valueType, String name) {
        return new ReflectiveProperty<>(hostType, valueType, name);
    }

    public String getName() {
        return mName;
    }

    public Class<V> getType() {
        return mType;
    }

    /** Port of AOSP's package-private {@code android.util.ReflectiveProperty}. */
    private static final class ReflectiveProperty<T, V> extends Property<T, V> {

        private final Method mGetter;
        private final Method mSetter;
        private final Field mField;

        ReflectiveProperty(Class<T> hostType, Class<V> valueType, String name) {
            super(valueType, name);
            char firstLetter = Character.toUpperCase(name.charAt(0));
            String capitalizedName = firstLetter + name.substring(1);
            Method getter = null;
            Method setter = null;
            Field field = null;
            try {
                getter = hostType.getMethod("get" + capitalizedName);
            } catch (NoSuchMethodException e) {
                try {
                    getter = hostType.getMethod("is" + capitalizedName);
                } catch (NoSuchMethodException e2) {
                    try {
                        field = hostType.getField(name);
                        if (!typesMatch(valueType, field.getType())) {
                            throw new NoSuchPropertyException("Underlying type ("
                                    + field.getType() + ") does not match Property type ("
                                    + valueType + ")");
                        }
                    } catch (NoSuchFieldException e3) {
                        throw new NoSuchPropertyException("No accessor method or field called "
                                + name + " found on class " + hostType.getName());
                    }
                }
            }
            if (field == null) {
                Class<?> getterType = getter.getReturnType();
                if (!typesMatch(valueType, getterType)) {
                    throw new NoSuchPropertyException("Underlying type (" + getterType
                            + ") does not match Property type (" + valueType + ")");
                }
                try {
                    setter = hostType.getMethod("set" + capitalizedName, getterType);
                } catch (NoSuchMethodException ignored) {
                    // AOSP: no setter simply makes the property read-only.
                }
            }
            mGetter = getter;
            mSetter = setter;
            mField = field;
        }

        @Override
        public boolean isReadOnly() {
            return mSetter == null && mField == null;
        }

        @Override
        public void set(T object, V value) {
            try {
                if (mSetter != null) {
                    mSetter.invoke(object, value);
                } else if (mField != null) {
                    mField.set(object, value);
                } else {
                    throw new UnsupportedOperationException(
                            "Property " + getName() + " is read-only");
                }
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            } catch (InvocationTargetException e) {
                throw rethrow(e.getCause());
            }
        }

        @Override
        public V get(T object) {
            try {
                if (mGetter != null) {
                    @SuppressWarnings("unchecked")
                    V value = (V) mGetter.invoke(object);
                    return value;
                }
                if (mField != null) {
                    @SuppressWarnings("unchecked")
                    V value = (V) mField.get(object);
                    return value;
                }
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            } catch (InvocationTargetException e) {
                throw rethrow(e.getCause());
            }
            throw new AssertionError("no accessor for " + getName());
        }

        /** AOSP ReflectiveProperty.typesMatch: wrappers match their primitive. */
        private static boolean typesMatch(Class<?> valueType, Class<?> propertyType) {
            if (propertyType == valueType) {
                return true;
            }
            if (propertyType.isPrimitive()) {
                return (propertyType == float.class && valueType == Float.class)
                        || (propertyType == int.class && valueType == Integer.class)
                        || (propertyType == boolean.class && valueType == Boolean.class)
                        || (propertyType == long.class && valueType == Long.class)
                        || (propertyType == double.class && valueType == Double.class)
                        || (propertyType == short.class && valueType == Short.class)
                        || (propertyType == byte.class && valueType == Byte.class)
                        || (propertyType == char.class && valueType == Character.class);
            }
            return false;
        }
    }

    /** Reflection propagates the guest's own failure, not a wrapper. */
    private static RuntimeException rethrow(Throwable cause) {
        if (cause instanceof RuntimeException runtime) {
            return runtime;
        }
        if (cause instanceof Error error) {
            throw error;
        }
        return new RuntimeException(cause);
    }
}
