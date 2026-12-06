package android.util;

/** AOSP Size: an immutable width x height pair. */
    public class Size {

    private final int mWidth;
    private final int mHeight;

    public Size(int arg0, int arg1) {
        mWidth = arg0;
        mHeight = arg1;
    }

    public boolean equals(Object arg0) {
        if (this == arg0) {
            return true;
        }
        if (!(arg0 instanceof Size)) {
            return false;
        }
        Size other = (Size) arg0;
        return mWidth == other.mWidth && mHeight == other.mHeight;
    }

    public int getHeight() {
        return mHeight;
    }

    public int getWidth() {
        return mWidth;
    }

    public int hashCode() {
        return 31 * mWidth + mHeight;
    }

    /** AOSP Size.parseSize: parses the {@code "WxH"} form. */
    public static Size parseSize(String arg0) {
        if (arg0 == null) {
            throw new IllegalArgumentException("string must not be null");
        }
        int split = arg0.indexOf('x');
        if (split < 0) {
            split = arg0.indexOf('*');
            if (split < 0) {
                throw new NumberFormatException(
                        "Invalid Size: \"" + arg0 + "\"");
            }
        }
        try {
            int width = Integer.parseInt(arg0.substring(0, split));
            int height = Integer.parseInt(arg0.substring(split + 1));
            return new Size(width, height);
        } catch (NumberFormatException e) {
            throw new NumberFormatException(
                    "Invalid Size: \"" + arg0 + "\"");
        }
    }

    public String toString() {
        return mWidth + "x" + mHeight;
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public Size() {
            this(0, 0);
        }
    }
