package android.view.animation;

import android.graphics.Matrix;

/** Mutable matrix/alpha result of one legacy animation frame. */
public class Transformation {

    public static final int TYPE_ALPHA = 1;
    public static final int TYPE_BOTH = 3;
    public static final int TYPE_IDENTITY = 0;
    public static final int TYPE_MATRIX = 2;
    protected float mAlpha;
    protected Matrix mMatrix;
    protected int mTransformationType;

    public Transformation() {
        mMatrix = new Matrix();
        clear();
    }

    public void clear() {
        mMatrix.reset();
        mAlpha = 1.0f;
        mTransformationType = TYPE_BOTH;
    }

    /** AOSP compose: append the other matrix and multiply alpha. */
    public void compose(Transformation arg0) {
        mMatrix.preConcat(arg0.mMatrix);
        mAlpha *= arg0.mAlpha;
        mTransformationType |= arg0.mTransformationType;
    }

    public float getAlpha() {
        return mAlpha;
    }

    public Matrix getMatrix() {
        return mMatrix;
    }

    public int getTransformationType() {
        return mTransformationType;
    }

    public void set(Transformation arg0) {
        mMatrix.set(arg0.mMatrix);
        mAlpha = arg0.mAlpha;
        mTransformationType = arg0.mTransformationType;
    }

    public void setAlpha(float arg0) {
        mAlpha = arg0;
    }

    public void setTransformationType(int arg0) {
        mTransformationType = arg0;
    }

    public String toShortString() {
        return "{alpha=" + mAlpha + ", matrix=" + mMatrix + "}";
    }

    @Override
    public String toString() {
        return "Transformation" + toShortString();
    }
}
