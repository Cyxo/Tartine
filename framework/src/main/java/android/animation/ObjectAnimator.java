package android.animation;

import android.util.Property;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * AOSP {@code android.animation.ObjectAnimator}: a {@link ValueAnimator} that
 * writes each animated float into a target property. The property is either an
 * explicit {@link Property} or a name resolved against the target's public
 * {@code setName(float)} / {@code getName()} accessors.
 *
 * <p>As on the device, a single supplied value means "animate to this value",
 * so the start value is read from the target when the animation starts; two or
 * more values are animated through as given.
 */
public class ObjectAnimator extends ValueAnimator {

    private Object mTarget;
    private String mPropertyName;
    private Property mProperty;
    private boolean mAutoCancel;
    private float[] mOriginalValues;
    private Method mSetter;
    private Method mGetter;

    /** AOSP ObjectAnimator(): an empty animator, configured piecemeal. */
    public ObjectAnimator() {
    }

    private ObjectAnimator(Object target, String propertyName) {
        setTarget(target);
        setPropertyName(propertyName);
    }

    private ObjectAnimator(Object target, Property property) {
        setTarget(target);
        setProperty(property);
    }

    /** AOSP ObjectAnimator.ofFloat over a named property. */
    public static ObjectAnimator ofFloat(Object target, String propertyName, float... values) {
        ObjectAnimator animator = new ObjectAnimator(target, propertyName);
        animator.setFloatValues(values);
        return animator;
    }

    /** AOSP ObjectAnimator.ofFloat over a {@link Property}. */
    public static <T> ObjectAnimator ofFloat(T target, Property<T, Float> property,
            float... values) {
        ObjectAnimator animator = new ObjectAnimator(target, property);
        animator.setFloatValues(values);
        return animator;
    }

    /** AOSP ObjectAnimator.setAutoCancel: recorded for later global arbitration. */
    public void setAutoCancel(boolean cancel) {
        mAutoCancel = cancel;
    }

    /** Keeps the caller's endpoints so each start re-reads a single end value. */
    @Override
    public void setFloatValues(float[] values) {
        mOriginalValues = values == null ? null : values.clone();
        super.setFloatValues(values);
    }

    /** AOSP ObjectAnimator.setDuration: covariant for call chaining. */
    @Override
    public ObjectAnimator setDuration(long duration) {
        super.setDuration(duration);
        return this;
    }

    public Object getTarget() {
        return mTarget;
    }

    /** AOSP ObjectAnimator.setTarget: a running animator is cancelled first. */
    @Override
    public void setTarget(Object target) {
        if (mTarget != target) {
            if (isStarted()) {
                cancel();
            }
            mTarget = target;
            mSetter = null;
            mGetter = null;
        }
    }

    public void setPropertyName(String propertyName) {
        mPropertyName = propertyName;
        mSetter = null;
        mGetter = null;
    }

    /** AOSP ObjectAnimator.setProperty: a Property wins over a name. */
    public void setProperty(Property property) {
        mProperty = property;
        if (property != null) {
            mPropertyName = property.getName();
        }
        mSetter = null;
        mGetter = null;
    }

    public String getPropertyName() {
        if (mPropertyName != null) {
            return mPropertyName;
        }
        return mProperty == null ? null : mProperty.getName();
    }

    /**
     * AOSP single-value semantics: the start value comes from the target at
     * start time, so a state-list animator pressed twice animates from the
     * value the previous run left behind.
     */
    @Override
    public void start() {
        if (mOriginalValues != null && mOriginalValues.length == 1) {
            Float current = readCurrentValue();
            if (current != null) {
                super.setFloatValues(new float[] {current, mOriginalValues[0]});
            }
        }
        super.start();
    }

    /** AOSP ObjectAnimator.animateValue: push the value into the target. */
    @Override
    protected void onAnimatedValueChanged() {
        Object value = getAnimatedValue();
        if (value instanceof Float && mTarget != null) {
            applyValue((Float) value);
        }
    }

    @Override
    public ObjectAnimator clone() {
        ObjectAnimator clone = (ObjectAnimator) super.clone();
        clone.mOriginalValues = mOriginalValues == null ? null : mOriginalValues.clone();
        return clone;
    }

    private void applyValue(float value) {
        Object target = mTarget;
        if (mProperty != null) {
            mProperty.set(target, value);
            return;
        }
        if (mPropertyName == null) {
            return;
        }
        if (mSetter == null) {
            mSetter = findMethod(target.getClass(),
                    "set" + capitalize(mPropertyName), float.class);
            if (mSetter == null) {
                throw new IllegalArgumentException("No setter for " + mPropertyName
                        + " on class " + target.getClass().getName());
            }
        }
        invoke(mSetter, target, value);
    }

    /** Reads the current property value, or null when there is no getter. */
    private Float readCurrentValue() {
        Object target = mTarget;
        if (target == null) {
            return null;
        }
        if (mProperty != null) {
            Object value = mProperty.get(target);
            return value instanceof Number ? ((Number) value).floatValue() : null;
        }
        if (mPropertyName == null) {
            return null;
        }
        if (mGetter == null) {
            mGetter = findMethod(target.getClass(), "get" + capitalize(mPropertyName));
            if (mGetter == null) {
                mGetter = findMethod(target.getClass(), "is" + capitalize(mPropertyName));
            }
            if (mGetter == null) {
                return null;
            }
        }
        Object value = invoke(mGetter, target);
        return value instanceof Number ? ((Number) value).floatValue() : null;
    }

    private static String capitalize(String name) {
        if (name.isEmpty()) {
            return name;
        }
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static Method findMethod(Class<?> type, String name, Class<?>... params) {
        try {
            return type.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static Object invoke(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException("Cannot access " + method, e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }
}
