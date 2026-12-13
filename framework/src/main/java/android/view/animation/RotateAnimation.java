package android.view.animation;

/** Tartine: rotation animation descriptor; the staging renderer applies the
 * final transform immediately and ignores the timing. */
public class RotateAnimation extends Animation {

    private final float mFromDegrees;
    private final float mToDegrees;
    private final int mPivotXType;
    private final float mPivotXValue;
    private final int mPivotYType;
    private final float mPivotYValue;

    public RotateAnimation(float fromDegrees, float toDegrees) {
        this(fromDegrees, toDegrees, ABSOLUTE, 0.0f, ABSOLUTE, 0.0f);
    }

    public RotateAnimation(float fromDegrees, float toDegrees, float pivotX,
            float pivotY) {
        this(fromDegrees, toDegrees, ABSOLUTE, pivotX, ABSOLUTE, pivotY);
    }

    public RotateAnimation(float fromDegrees, float toDegrees, int pivotXType,
            float pivotXValue, int pivotYType, float pivotYValue) {
        mFromDegrees = fromDegrees;
        mToDegrees = toDegrees;
        mPivotXType = pivotXType;
        mPivotXValue = pivotXValue;
        mPivotYType = pivotYType;
        mPivotYValue = pivotYValue;
    }

    public float getFromDegrees() {
        return mFromDegrees;
    }

    public float getToDegrees() {
        return mToDegrees;
    }

    public int getPivotXType() {
        return mPivotXType;
    }

    public float getPivotXValue() {
        return mPivotXValue;
    }

    public int getPivotYType() {
        return mPivotYType;
    }

    public float getPivotYValue() {
        return mPivotYValue;
    }
}
