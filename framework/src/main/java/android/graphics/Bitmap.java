package android.graphics;

import android.hardware.HardwareBuffer;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.DisplayMetrics;
import java.io.OutputStream;
import java.nio.Buffer;
import java.util.Arrays;
import tartine.gfx.GfxImage;

    public class Bitmap implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int DENSITY_NONE = 0;

    /** Decoded renderer image; the Bitmap owns it until recycle(). */
    private final GfxImage mImage;
    private int[] mPixels;
    private int mDensity;
    private boolean mHasAlpha = true;
    private boolean mRecycled;

    Bitmap(GfxImage image) {
        if (image == null) {
            throw new NullPointerException("image");
        }
        mImage = image;
    }

    /** Renderer transport used by Canvas; never exposed to guest code. */
    GfxImage tartineImage() {
        checkRecycled();
        return mImage;
    }

    private void checkRecycled() {
        if (mRecycled) {
            throw new IllegalStateException("Can't use a recycled bitmap");
        }
    }

    private int[] pixels() {
        checkRecycled();
        if (mPixels == null) {
            mPixels = mImage.readPixels();
        }
        return mPixels;
    }

    public Bitmap asShared() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->asShared()Landroid/graphics/Bitmap;");
    }

    public boolean compress(Bitmap.CompressFormat arg0, int arg1, OutputStream arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->compress(Landroid/graphics/Bitmap$CompressFormat;ILjava/io/OutputStream;)Z");
    }

    public Bitmap copy(Bitmap.Config arg0, boolean arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->copy(Landroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;");
    }

    public void copyPixelsFromBuffer(Buffer arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->copyPixelsFromBuffer(Ljava/nio/Buffer;)V");
    }

    public void copyPixelsToBuffer(Buffer arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->copyPixelsToBuffer(Ljava/nio/Buffer;)V");
    }

    public static Bitmap createBitmap(Bitmap arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Bitmap;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(Bitmap arg0, int arg1, int arg2, int arg3, int arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Bitmap;IIII)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(Bitmap arg0, int arg1, int arg2, int arg3, int arg4, Matrix arg5, boolean arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Bitmap;IIIILandroid/graphics/Matrix;Z)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(Picture arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Picture;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(Picture arg0, int arg1, int arg2, Bitmap.Config arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Picture;IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics arg0, int arg1, int arg2, Bitmap.Config arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/util/DisplayMetrics;IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics arg0, int arg1, int arg2, Bitmap.Config arg3, boolean arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/util/DisplayMetrics;IILandroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics arg0, int arg1, int arg2, Bitmap.Config arg3, boolean arg4, ColorSpace arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/util/DisplayMetrics;IILandroid/graphics/Bitmap$Config;ZLandroid/graphics/ColorSpace;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics arg0, int[] arg1, int arg2, int arg3, Bitmap.Config arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/util/DisplayMetrics;[IIILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics arg0, int[] arg1, int arg2, int arg3, int arg4, int arg5, Bitmap.Config arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/util/DisplayMetrics;[IIIIILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(int arg0, int arg1, Bitmap.Config arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(int arg0, int arg1, Bitmap.Config arg2, boolean arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(IILandroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(int arg0, int arg1, Bitmap.Config arg2, boolean arg3, ColorSpace arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(IILandroid/graphics/Bitmap$Config;ZLandroid/graphics/ColorSpace;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(int[] arg0, int arg1, int arg2, Bitmap.Config arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap([IIILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(int[] arg0, int arg1, int arg2, int arg3, int arg4, Bitmap.Config arg5) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap([IIIIILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createScaledBitmap(Bitmap arg0, int arg1, int arg2, boolean arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createScaledBitmap(Landroid/graphics/Bitmap;IIZ)Landroid/graphics/Bitmap;");
    }

    public int describeContents() {
        return 0;
    }

    public void eraseColor(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->eraseColor(I)V");
    }

    public void eraseColor(long arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->eraseColor(J)V");
    }

    public Bitmap extractAlpha() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->extractAlpha()Landroid/graphics/Bitmap;");
    }

    public Bitmap extractAlpha(Paint arg0, int[] arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->extractAlpha(Landroid/graphics/Paint;[I)Landroid/graphics/Bitmap;");
    }

    public int getAllocationByteCount() {
        return getByteCount();
    }

    public int getByteCount() {
        return getRowBytes() * getHeight();
    }

    public Color getColor(int arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getColor(II)Landroid/graphics/Color;");
    }

    public ColorSpace getColorSpace() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getColorSpace()Landroid/graphics/ColorSpace;");
    }

    public Bitmap.Config getConfig() {
        checkRecycled();
        return Bitmap.Config.ARGB_8888;
    }

    public int getDensity() {
        return mDensity;
    }

    public Gainmap getGainmap() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getGainmap()Landroid/graphics/Gainmap;");
    }

    public int getGenerationId() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getGenerationId()I");
    }

    public HardwareBuffer getHardwareBuffer() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;");
    }

    public int getHeight() {
        checkRecycled();
        return mImage.getHeight();
    }

    public byte[] getNinePatchChunk() {
        return null;
    }

    /** AOSP Bitmap.getPixel: straight-alpha packed ARGB. */
    public int getPixel(int x, int y) {
        checkRecycled();
        if (x < 0 || y < 0 || x >= getWidth() || y >= getHeight()) {
            throw new IllegalArgumentException("x and y must be within the bitmap");
        }
        return pixels()[y * getWidth() + x];
    }

    /** AOSP Bitmap.getPixels range checks and row-strided copy. */
    public void getPixels(int[] destination, int offset, int stride,
            int x, int y, int width, int height) {
        checkRecycled();
        if (x < 0 || y < 0 || width < 0 || height < 0
                || x + width > getWidth() || y + height > getHeight()) {
            throw new IllegalArgumentException("rectangle is outside the bitmap");
        }
        if (destination == null) {
            throw new NullPointerException("pixels");
        }
        if (offset < 0 || stride < width || (height > 0
                && offset + stride * (height - 1) + width > destination.length)) {
            throw new ArrayIndexOutOfBoundsException();
        }
        int[] source = pixels();
        for (int row = 0; row < height; row++) {
            System.arraycopy(source, (y + row) * getWidth() + x,
                    destination, offset + row * stride, width);
        }
    }

    public int getRowBytes() {
        checkRecycled();
        return getWidth() * 4;
    }

    public int getScaledHeight(Canvas arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getScaledHeight(Landroid/graphics/Canvas;)I");
    }

    public int getScaledHeight(DisplayMetrics arg0) {
        return scaleFromDensity(getHeight(), mDensity,
                arg0 == null ? DENSITY_NONE : arg0.densityDpi);
    }

    public int getScaledHeight(int arg0) {
        return scaleFromDensity(getHeight(), mDensity, arg0);
    }

    public int getScaledWidth(Canvas arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getScaledWidth(Landroid/graphics/Canvas;)I");
    }

    public int getScaledWidth(DisplayMetrics arg0) {
        return scaleFromDensity(getWidth(), mDensity,
                arg0 == null ? DENSITY_NONE : arg0.densityDpi);
    }

    public int getScaledWidth(int arg0) {
        return scaleFromDensity(getWidth(), mDensity, arg0);
    }

    /** AOSP Bitmap.scaleFromDensity, including its nearest-integer rounding. */
    private static int scaleFromDensity(int size, int sourceDensity,
            int targetDensity) {
        if (sourceDensity == DENSITY_NONE || sourceDensity == targetDensity
                || targetDensity == DENSITY_NONE) {
            return size;
        }
        return (size * targetDensity + sourceDensity / 2) / sourceDensity;
    }

    public int getWidth() {
        checkRecycled();
        return mImage.getWidth();
    }

    public boolean hasAlpha() {
        checkRecycled();
        return mHasAlpha;
    }

    public boolean hasGainmap() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->hasGainmap()Z");
    }

    public boolean hasMipMap() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->hasMipMap()Z");
    }

    public boolean isMutable() {
        return false;
    }

    public boolean isPremultiplied() {
        return true;
    }

    public boolean isRecycled() {
        return mRecycled;
    }

    public void prepareToDraw() {
        checkRecycled();
    }

    public void reconfigure(int arg0, int arg1, Bitmap.Config arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->reconfigure(IILandroid/graphics/Bitmap$Config;)V");
    }

    /** Releases the native image; subsequent pixel/draw access is rejected. */
    public void recycle() {
        if (!mRecycled) {
            mRecycled = true;
            mPixels = null;
            mImage.close();
        }
    }

    public boolean sameAs(Bitmap other) {
        checkRecycled();
        if (other == null || other.isRecycled()) {
            return false;
        }
        return this == other || (getWidth() == other.getWidth()
                && getHeight() == other.getHeight()
                && getConfig() == other.getConfig()
                && Arrays.equals(pixels(), other.pixels()));
    }

    public void setColorSpace(ColorSpace arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setColorSpace(Landroid/graphics/ColorSpace;)V");
    }

    public void setConfig(Bitmap.Config arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setConfig(Landroid/graphics/Bitmap$Config;)V");
    }

    public void setDensity(int density) {
        mDensity = density;
    }

    public void setGainmap(Gainmap arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setGainmap(Landroid/graphics/Gainmap;)V");
    }

    public void setHasAlpha(boolean hasAlpha) {
        checkRecycled();
        mHasAlpha = hasAlpha;
    }

    public void setHasMipMap(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setHasMipMap(Z)V");
    }

    public void setHeight(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setHeight(I)V");
    }

    public void setPixel(int arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setPixel(III)V");
    }

    public void setPixels(int[] arg0, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setPixels([IIIIIII)V");
    }

    public void setPremultiplied(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setPremultiplied(Z)V");
    }

    public void setWidth(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->setWidth(I)V");
    }

    public static Bitmap wrapHardwareBuffer(HardwareBuffer arg0, ColorSpace arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->wrapHardwareBuffer(Landroid/hardware/HardwareBuffer;Landroid/graphics/ColorSpace;)Landroid/graphics/Bitmap;");
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->writeToParcel(Landroid/os/Parcel;I)V");
    }
        public static enum CompressFormat {
            JPEG, PNG, WEBP, WEBP_LOSSLESS, WEBP_LOSSY;
        }
        public static enum Config {
            ALPHA_8, ARGB_4444, ARGB_8888, HARDWARE, RGBA_1010102, RGBA_F16, RGB_565;
        }
    }
