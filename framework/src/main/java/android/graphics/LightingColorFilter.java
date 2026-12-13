package android.graphics;

/**
 * Tartine: the RGB lighting color filter tag. The software seam records the
 * multiply/add pair; the paint bridge has no lighting-filter replay yet.
 */
public class LightingColorFilter extends ColorFilter {

    private int mMul;
    private int mAdd;

    public LightingColorFilter(int mul, int add) {
        mMul = mul;
        mAdd = add;
    }

    public int getColorMultiply() {
        return mMul;
    }

    public void setColorMultiply(int mul) {
        mMul = mul;
    }

    public int getColorAdd() {
        return mAdd;
    }

    public void setColorAdd(int add) {
        mAdd = add;
    }
}
