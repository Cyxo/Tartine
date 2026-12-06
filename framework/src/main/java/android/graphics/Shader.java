package android.graphics;

/** AOSP Shader base: the optional local matrix every shader carries. */
    public class Shader {

    private Matrix localMatrix;

    public Shader() {
    }

    /** AOSP getLocalMatrix: copies the matrix out, false when unset. */
    public boolean getLocalMatrix(Matrix arg0) {
        if (localMatrix == null) {
            return false;
        }
        arg0.set(localMatrix);
        return true;
    }

    /** AOSP setLocalMatrix: stores a copy; null clears it. */
    public void setLocalMatrix(Matrix arg0) {
        localMatrix = arg0 == null ? null : new Matrix(arg0);
    }
        public static enum TileMode {
            CLAMP, DECAL, MIRROR, REPEAT;
        }
    }
