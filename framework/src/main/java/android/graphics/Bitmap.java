package android.graphics;

import android.hardware.HardwareBuffer;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.DisplayMetrics;
import java.io.OutputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxImage;

    public class Bitmap implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int DENSITY_NONE = 0;

    private static final AtomicInteger GENERATION =
            new AtomicInteger(1);

    /** Renderer image; the Bitmap owns it until recycle(). */
    private GfxImage mImage;
    /** Cached pixels for an immutable image; mutable images read fresh. */
    private int[] mPixels;
    private int mDensity;
    private int mGenerationId = GENERATION.getAndIncrement();
    private boolean mHasAlpha = true;
    private boolean mImmutable;
    private boolean mPremultiplied = true;
    private boolean mHasMipMap;
    private boolean mRecycled;
    private Bitmap.Config mConfig = Bitmap.Config.ARGB_8888;
    private ColorSpace mColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
    private byte[] mNinePatchChunk;

    /** Wraps a decoded renderer image; BitmapFactory owns the transfer. */
    Bitmap(GfxImage image) {
        this(image, Bitmap.Config.ARGB_8888,
                ColorSpace.get(ColorSpace.Named.SRGB), DENSITY_NONE, true);
    }

    private Bitmap(GfxImage image, Bitmap.Config config,
            ColorSpace colorSpace, int density, boolean hasAlpha) {
        if (image == null) {
            throw new NullPointerException("image");
        }
        mImage = image;
        mConfig = config;
        mColorSpace = colorSpace;
        mDensity = density;
        mHasAlpha = hasAlpha;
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

    private void checkRecycled(String message) {
        if (mRecycled) {
            throw new IllegalStateException(message);
        }
    }

    private int[] pixels() {
        checkRecycled();
        if (mImage.isMutable()) {
            return mImage.readPixels();
        }
        if (mPixels == null) {
            mPixels = mImage.readPixels();
        }
        return mPixels;
    }

    private void invalidatePixels() {
        mPixels = null;
        mGenerationId = GENERATION.getAndIncrement();
    }

    private static void checkWidthHeight(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "width and height must be > 0");
        }
    }

    private static void checkXYSign(int x, int y) {
        if (x < 0) {
            throw new IllegalArgumentException("x must be >= 0");
        }
        if (y < 0) {
            throw new IllegalArgumentException("y must be >= 0");
        }
    }

    private void checkPixelAccess(int x, int y) {
        checkXYSign(x, y);
        if (x >= getWidth()) {
            throw new IllegalArgumentException(
                    "x must be < bitmap.width()");
        }
        if (y >= getHeight()) {
            throw new IllegalArgumentException(
                    "y must be < bitmap.height()");
        }
    }

    private void checkPixelsAccess(int x, int y, int width, int height,
            int offset, int stride, int[] pixels) {
        checkXYSign(x, y);
        if (width < 0) {
            throw new IllegalArgumentException("width must be >= 0");
        }
        if (height < 0) {
            throw new IllegalArgumentException("height must be >= 0");
        }
        if (x + width > getWidth()) {
            throw new IllegalArgumentException(
                    "x + width must be <= bitmap.width()");
        }
        if (y + height > getHeight()) {
            throw new IllegalArgumentException(
                    "y + height must be <= bitmap.height()");
        }
        if (Math.abs(stride) < width) {
            throw new IllegalArgumentException(
                    "abs(stride) must be >= width");
        }
        int lastScanline = offset + (height - 1) * stride;
        int length = pixels.length;
        if (offset < 0 || offset + width > length
                || lastScanline < 0
                || lastScanline + width > length) {
            throw new ArrayIndexOutOfBoundsException();
        }
    }

    public Bitmap asShared() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->asShared()Landroid/graphics/Bitmap;");
    }

    /**
     * Encodes the bitmap. Encoder support is a renderer gap until a call
     * site needs it; a decoded bitmap has no encoding seam yet.
     */
    public boolean compress(Bitmap.CompressFormat arg0, int arg1, OutputStream arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->compress(Landroid/graphics/Bitmap$CompressFormat;ILjava/io/OutputStream;)Z");
    }

    /**
     * AOSP Bitmap.copy: a new bitmap in {@code config} with this bitmap's
     * pixels. Storage stays packed ARGB; the requested config is recorded and
     * pixel values are quantized to it.
     */
    public Bitmap copy(Bitmap.Config config, boolean isMutable) {
        checkRecycled("Can't copy a recycled bitmap");
        if (config == null) {
            throw new NullPointerException("config");
        }
        if (config == Bitmap.Config.HARDWARE && isMutable) {
            throw new IllegalArgumentException(
                    "Hardware bitmaps are always immutable");
        }
        Bitmap.Config stored = config == Bitmap.Config.HARDWARE
                ? Bitmap.Config.ARGB_8888 : config;
        GfxImage image = GfxBackend.get().createImage(getWidth(), getHeight());
        ColorSpace colorSpace = stored == Bitmap.Config.ALPHA_8
                ? null : mColorSpace;
        Bitmap result = new Bitmap(image, config, colorSpace, mDensity,
                mHasAlpha);
        try {
            int[] converted = convertPixels(pixels(), getConfig(), stored);
            image.writePixels(converted, 0, getWidth(), 0, 0,
                    getWidth(), getHeight());
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
        result.mImmutable = !isMutable;
        result.mPremultiplied = mPremultiplied;
        result.mHasMipMap = mHasMipMap;
        return result;
    }

    /** Quantizes straight ARGB pixels to a config's channel layout. */
    private static int[] convertPixels(int[] source, Bitmap.Config from,
            Bitmap.Config to) {
        if (from == to) {
            return source.clone();
        }
        int[] out = new int[source.length];
        for (int i = 0; i < source.length; i++) {
            out[i] = toConfigPixel(to, source[i]);
        }
        return out;
    }

    /** Stores a straight ARGB color as this config's packed representation. */
    private static int toConfigPixel(Bitmap.Config config, int color) {
        switch (config) {
            case ALPHA_8:
                return color & 0xFF000000;
            case RGB_565:
                return 0xFF000000 | (color & 0x00F80000)
                        | (color & 0x0000FC00) | (color & 0x000000F8);
            case ARGB_4444:
                return 0xFF000000 | (color & 0x00F00000)
                        | (color & 0x0000F000) | (color & 0x000000F0);
            default:
                return color;
        }
    }

    /**
     * AOSP Bitmap.copyPixelsToBuffer: raw pixels, premultiplied when the
     * bitmap is premultiplied, packed into the buffer's element type. Only
     * the 32-bit ARGB layout has a portable byte order here.
     */
    public void copyPixelsToBuffer(Buffer dst) {
        checkRecycled("copyPixelsToBuffer called on a recycled bitmap");
        if (dst == null) {
            throw new NullPointerException("dst");
        }
        int shift = bufferShift(dst);
        long bufferBytes = (long) dst.remaining() << shift;
        int pixelBytes = getByteCount();
        if (bufferBytes < pixelBytes) {
            throw new RuntimeException("Buffer not large enough for pixels");
        }
        requireArgb8888("copyPixelsToBuffer");
        int[] source = pixels();
        int position = dst.position();
        if (dst instanceof ByteBuffer bytes) {
            for (int color : source) {
                int pixel = premultiply(color);
                bytes.put((byte) (pixel & 0xFF));
                bytes.put((byte) ((pixel >> 8) & 0xFF));
                bytes.put((byte) ((pixel >> 16) & 0xFF));
                bytes.put((byte) ((pixel >> 24) & 0xFF));
            }
        } else if (dst instanceof ShortBuffer shorts) {
            for (int color : source) {
                int pixel = premultiply(color);
                shorts.put((short) (pixel & 0xFFFF));
                shorts.put((short) ((pixel >> 16) & 0xFFFF));
            }
        } else {
            IntBuffer ints = (IntBuffer) dst;
            for (int color : source) {
                ints.put(premultiply(color));
            }
        }
        dst.position(position + (pixelBytes >> shift));
    }

    /**
     * AOSP Bitmap.copyPixelsFromBuffer: raw pixels overwrite this bitmap,
     * unpremultiplied into the seam's straight-alpha storage.
     */
    public void copyPixelsFromBuffer(Buffer src) {
        checkRecycled("copyPixelsFromBuffer called on recycled bitmap");
        if (src == null) {
            throw new NullPointerException("src");
        }
        if (!isMutable()) {
            throw new IllegalStateException(
                    "cannot copy pixels into an immutable bitmap");
        }
        int shift = bufferShift(src);
        long bufferBytes = (long) src.remaining() << shift;
        int pixelBytes = getByteCount();
        if (bufferBytes < pixelBytes) {
            throw new RuntimeException("Buffer not large enough for pixels");
        }
        requireArgb8888("copyPixelsFromBuffer");
        int[] pixels = new int[getWidth() * getHeight()];
        if (src instanceof ByteBuffer bytes) {
            for (int i = 0; i < pixels.length; i++) {
                int blue = bytes.get() & 0xFF;
                int green = bytes.get() & 0xFF;
                int red = bytes.get() & 0xFF;
                int alpha = bytes.get() & 0xFF;
                pixels[i] = unpremultiply((alpha << 24) | (red << 16)
                        | (green << 8) | blue);
            }
        } else if (src instanceof ShortBuffer shorts) {
            for (int i = 0; i < pixels.length; i++) {
                int low = shorts.get() & 0xFFFF;
                int high = shorts.get() & 0xFFFF;
                pixels[i] = unpremultiply((high << 16) | low);
            }
        } else {
            IntBuffer ints = (IntBuffer) src;
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = unpremultiply(ints.get());
            }
        }
        src.position(src.position() + (pixelBytes >> shift));
        writePixelsUnchecked(pixels, 0, getWidth(), 0, 0,
                getWidth(), getHeight());
    }

    private static int bufferShift(Buffer buffer) {
        if (buffer instanceof ByteBuffer) {
            return 0;
        }
        if (buffer instanceof ShortBuffer) {
            return 1;
        }
        if (buffer instanceof IntBuffer) {
            return 2;
        }
        throw new RuntimeException("unsupported Buffer subclass");
    }

    private void requireArgb8888(String operation) {
        if (mConfig != Bitmap.Config.ARGB_8888
                && mConfig != Bitmap.Config.RGBA_F16
                && mConfig != Bitmap.Config.RGBA_1010102) {
            throw new UnsupportedOperationException(
                    "Tartine: not implemented: " + operation
                            + " for Config." + mConfig);
        }
    }

    private static int premultiply(int color) {
        int alpha = color >>> 24;
        if (alpha == 255) {
            return color;
        }
        if (alpha == 0) {
            return 0;
        }
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        red = (red * alpha + 127) / 255;
        green = (green * alpha + 127) / 255;
        blue = (blue * alpha + 127) / 255;
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static int unpremultiply(int color) {
        int alpha = color >>> 24;
        if (alpha == 255 || alpha == 0) {
            return color;
        }
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        red = Math.min(255, (red * 255 + alpha / 2) / alpha);
        green = Math.min(255, (green * 255 + alpha / 2) / alpha);
        blue = Math.min(255, (blue * 255 + alpha / 2) / alpha);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    public static Bitmap createBitmap(Bitmap src) {
        if (src == null) {
            throw new NullPointerException("src");
        }
        return createBitmap(src, 0, 0, src.getWidth(), src.getHeight());
    }

    public static Bitmap createBitmap(Bitmap source, int x, int y,
            int width, int height) {
        return createBitmap(source, x, y, width, height, null, false);
    }

    /**
     * AOSP Bitmap.createBitmap subset/copy. An immutable source covering the
     * whole region with no transform is returned as-is.
     */
    public static Bitmap createBitmap(Bitmap source, int x, int y,
            int width, int height, Matrix m, boolean filter) {
        if (source == null) {
            throw new NullPointerException("source");
        }
        checkXYSign(x, y);
        checkWidthHeight(width, height);
        if (x + width > source.getWidth()) {
            throw new IllegalArgumentException(
                    "x + width must be <= bitmap.width()");
        }
        if (y + height > source.getHeight()) {
            throw new IllegalArgumentException(
                    "y + height must be <= bitmap.height()");
        }
        if (source.isRecycled()) {
            throw new IllegalArgumentException(
                    "cannot use a recycled source in createBitmap");
        }
        if (!source.isMutable() && x == 0 && y == 0
                && width == source.getWidth()
                && height == source.getHeight()
                && (m == null || m.isIdentity())) {
            return source;
        }

        Bitmap.Config newConfig = source.getConfig() == null
                ? Bitmap.Config.ARGB_8888 : source.getConfig();
        switch (newConfig) {
            case RGB_565:
            case ALPHA_8:
            case RGBA_F16:
                break;
            default:
                newConfig = Bitmap.Config.ARGB_8888;
                break;
        }
        ColorSpace colorSpace = source.getColorSpace();

        Rect srcR = new Rect(x, y, x + width, y + height);
        RectF dstR = new RectF(0, 0, width, height);
        RectF deviceR = new RectF(0, 0, width, height);

        int newWidth = width;
        int newHeight = height;
        Bitmap bitmap;
        Paint paint;
        if (m == null || m.isIdentity()) {
            bitmap = createBitmap(null, newWidth, newHeight, newConfig,
                    source.hasAlpha(), colorSpace);
            paint = null;
        } else {
            boolean transformed = !m.rectStaysRect();
            m.mapRect(deviceR, dstR);
            newWidth = Math.round(deviceR.width());
            newHeight = Math.round(deviceR.height());
            Bitmap.Config transformedConfig = newConfig;
            if (transformed && transformedConfig != Bitmap.Config.ARGB_8888
                    && transformedConfig != Bitmap.Config.RGBA_F16) {
                transformedConfig = Bitmap.Config.ARGB_8888;
                if (colorSpace == null) {
                    colorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
                }
            }
            bitmap = createBitmap(null, newWidth, newHeight, transformedConfig,
                    transformed || source.hasAlpha(), colorSpace);
            paint = new Paint();
            paint.setFilterBitmap(filter);
            if (transformed) {
                paint.setAntiAlias(true);
            }
        }
        bitmap.mDensity = source.mDensity;
        bitmap.setHasAlpha(source.hasAlpha());
        bitmap.setPremultiplied(source.isPremultiplied());

        Canvas canvas = new Canvas(bitmap);
        canvas.translate(-deviceR.left, -deviceR.top);
        if (m != null) {
            canvas.concat(m);
        }
        canvas.drawBitmap(source, srcR, dstR, paint);
        canvas.setBitmap(null);
        return bitmap;
    }

    public static Bitmap createBitmap(Picture arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Picture;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(Picture arg0, int arg1, int arg2, Bitmap.Config arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->createBitmap(Landroid/graphics/Picture;IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap createBitmap(DisplayMetrics display, int width,
            int height, Bitmap.Config config) {
        return createBitmap(display, width, height, config, true);
    }

    public static Bitmap createBitmap(DisplayMetrics display, int width,
            int height, Bitmap.Config config, boolean hasAlpha) {
        return createBitmap(display, width, height, config, hasAlpha,
                ColorSpace.get(ColorSpace.Named.SRGB));
    }

    /** AOSP Bitmap.createBitmap(display, width, height, config, alpha, cs). */
    public static Bitmap createBitmap(DisplayMetrics display, int width,
            int height, Bitmap.Config config, boolean hasAlpha,
            ColorSpace colorSpace) {
        checkWidthHeight(width, height);
        if (config == null) {
            throw new NullPointerException("config");
        }
        if (config == Bitmap.Config.HARDWARE) {
            throw new IllegalArgumentException(
                    "can't create mutable bitmap with Config.HARDWARE");
        }
        if (colorSpace == null && config != Bitmap.Config.ALPHA_8) {
            throw new IllegalArgumentException(
                    "can't create bitmap without a color space");
        }
        GfxImage image = GfxBackend.get().createImage(width, height);
        ColorSpace stored = config == Bitmap.Config.ALPHA_8
                ? null : colorSpace;
        Bitmap bitmap = new Bitmap(image, config, stored,
                display == null ? DENSITY_NONE : display.densityDpi,
                hasAlpha);
        if (!hasAlpha && (config == Bitmap.Config.ARGB_8888
                || config == Bitmap.Config.RGBA_F16)) {
            image.erase(0xFF000000);
        }
        return bitmap;
    }

    public static Bitmap createBitmap(DisplayMetrics display, int[] colors,
            int width, int height, Bitmap.Config config) {
        return createBitmap(display, colors, 0, width, width, height, config);
    }

    /**
     * AOSP Bitmap.createBitmap(display, colors, offset, stride, width,
     * height, config): an immutable bitmap initialized from sRGB colors.
     */
    public static Bitmap createBitmap(DisplayMetrics display, int[] colors,
            int offset, int stride, int width, int height,
            Bitmap.Config config) {
        if (colors == null) {
            throw new NullPointerException("colors");
        }
        checkWidthHeight(width, height);
        if (config == null) {
            throw new NullPointerException("config");
        }
        if (config == Bitmap.Config.HARDWARE) {
            throw new IllegalArgumentException(
                    "can't create bitmap with Config.HARDWARE");
        }
        if (Math.abs(stride) < width) {
            throw new IllegalArgumentException(
                    "abs(stride) must be >= width");
        }
        int lastScanline = offset + (height - 1) * stride;
        int length = colors.length;
        if (offset < 0 || offset + width > length
                || lastScanline < 0
                || lastScanline + width > length) {
            throw new ArrayIndexOutOfBoundsException();
        }
        ColorSpace colorSpace = config == Bitmap.Config.ALPHA_8
                ? null : ColorSpace.get(ColorSpace.Named.SRGB);
        GfxImage image = GfxBackend.get().createImage(width, height);
        Bitmap bitmap = new Bitmap(image, config, colorSpace,
                display == null ? DENSITY_NONE : display.densityDpi, true);
        try {
            int[] converted = new int[width * height];
            for (int row = 0; row < height; row++) {
                for (int column = 0; column < width; column++) {
                    converted[row * width + column] = toConfigPixel(config,
                            colors[offset + row * stride + column]);
                }
            }
            image.writePixels(converted, 0, width, 0, 0, width, height);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
        bitmap.mImmutable = true;
        return bitmap;
    }

    public static Bitmap createBitmap(int width, int height,
            Bitmap.Config config) {
        return createBitmap(width, height, config, true);
    }

    public static Bitmap createBitmap(int width, int height,
            Bitmap.Config config, boolean hasAlpha) {
        return createBitmap(width, height, config, hasAlpha,
                ColorSpace.get(ColorSpace.Named.SRGB));
    }

    public static Bitmap createBitmap(int width, int height,
            Bitmap.Config config, boolean hasAlpha, ColorSpace colorSpace) {
        return createBitmap(null, width, height, config, hasAlpha, colorSpace);
    }

    public static Bitmap createBitmap(int[] colors, int width, int height,
            Bitmap.Config config) {
        return createBitmap(null, colors, 0, width, width, height, config);
    }

    public static Bitmap createBitmap(int[] colors, int offset, int stride,
            int width, int height, Bitmap.Config config) {
        return createBitmap(null, colors, offset, stride, width, height,
                config);
    }

    /** AOSP Bitmap.createScaledBitmap: a transformed full-source copy. */
    public static Bitmap createScaledBitmap(Bitmap src, int dstWidth,
            int dstHeight, boolean filter) {
        if (src == null) {
            throw new NullPointerException("src");
        }
        checkWidthHeight(dstWidth, dstHeight);
        if (src.getWidth() == dstWidth && src.getHeight() == dstHeight) {
            return src;
        }
        Matrix matrix = new Matrix();
        matrix.setScale(dstWidth / (float) src.getWidth(),
                dstHeight / (float) src.getHeight());
        return createBitmap(src, 0, 0, src.getWidth(), src.getHeight(),
                matrix, filter);
    }

    public int describeContents() {
        return 0;
    }

    /** AOSP Bitmap.eraseColor: fill every pixel with a straight ARGB color. */
    public void eraseColor(int color) {
        checkRecycled("Can't erase a recycled bitmap");
        if (!isMutable()) {
            throw new IllegalStateException(
                    "cannot erase immutable bitmaps");
        }
        mImage.erase(toConfigPixel(mConfig, color));
        invalidatePixels();
    }

    public void eraseColor(long color) {
        eraseColor(Color.toArgb(color));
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
        checkRecycled();
        return mColorSpace;
    }

    public Bitmap.Config getConfig() {
        checkRecycled();
        return mConfig;
    }

    public int getDensity() {
        return mDensity;
    }

    public Gainmap getGainmap() {
        checkRecycled();
        return null;
    }

    public int getGenerationId() {
        checkRecycled();
        return mGenerationId;
    }

    public HardwareBuffer getHardwareBuffer() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Bitmap;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;");
    }

    public int getHeight() {
        checkRecycled();
        return mImage.getHeight();
    }

    public byte[] getNinePatchChunk() {
        return mNinePatchChunk;
    }

    /** AOSP native decoder attaches the PNG npTc chunk to the bitmap. */
    void setNinePatchChunk(byte[] chunk) {
        mNinePatchChunk = chunk;
    }

    /** AOSP Bitmap.getPixel: straight-alpha packed ARGB. */
    public int getPixel(int x, int y) {
        checkRecycled("Can't call getPixel() on a recycled bitmap");
        checkPixelAccess(x, y);
        int raw = pixels()[y * getWidth() + x];
        if (mConfig == Bitmap.Config.ALPHA_8) {
            return raw & 0xFF000000;
        }
        if (mConfig == Bitmap.Config.RGB_565) {
            return 0xFF000000 | raw;
        }
        return raw;
    }

    /** AOSP Bitmap.getPixels range checks and row-strided copy. */
    public void getPixels(int[] pixels, int offset, int stride,
            int x, int y, int width, int height) {
        checkRecycled("Can't call getPixels() on a recycled bitmap");
        if (width == 0 || height == 0) {
            return;
        }
        if (pixels == null) {
            throw new NullPointerException("pixels");
        }
        checkPixelsAccess(x, y, width, height, offset, stride, pixels);
        if (mImage.isMutable()) {
            mImage.readPixels(pixels, offset, stride, x, y, width, height);
            return;
        }
        int[] source = pixels();
        for (int row = 0; row < height; row++) {
            System.arraycopy(source, (y + row) * getWidth() + x,
                    pixels, offset + row * stride, width);
        }
    }

    public int getRowBytes() {
        checkRecycled();
        return getWidth() * bytesPerPixel(mConfig);
    }

    private static int bytesPerPixel(Bitmap.Config config) {
        switch (config) {
            case ALPHA_8:
                return 1;
            case RGB_565:
            case ARGB_4444:
                return 2;
            case RGBA_F16:
                return 8;
            default:
                return 4;
        }
    }

    public int getScaledHeight(Canvas canvas) {
        return scaleFromDensity(getHeight(), mDensity,
                canvas == null ? DENSITY_NONE : canvas.getDensity());
    }

    public int getScaledHeight(DisplayMetrics display) {
        return scaleFromDensity(getHeight(), mDensity,
                display == null ? DENSITY_NONE : display.densityDpi);
    }

    public int getScaledHeight(int targetDensity) {
        return scaleFromDensity(getHeight(), mDensity, targetDensity);
    }

    public int getScaledWidth(Canvas canvas) {
        return scaleFromDensity(getWidth(), mDensity,
                canvas == null ? DENSITY_NONE : canvas.getDensity());
    }

    public int getScaledWidth(DisplayMetrics display) {
        return scaleFromDensity(getWidth(), mDensity,
                display == null ? DENSITY_NONE : display.densityDpi);
    }

    public int getScaledWidth(int targetDensity) {
        return scaleFromDensity(getWidth(), mDensity, targetDensity);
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
        return mConfig != Bitmap.Config.RGB_565 && mHasAlpha;
    }

    public boolean hasGainmap() {
        checkRecycled();
        return false;
    }

    public boolean hasMipMap() {
        checkRecycled();
        return mHasMipMap;
    }

    public boolean isMutable() {
        return !mRecycled && !mImmutable && mImage.isMutable();
    }

    public boolean isPremultiplied() {
        checkRecycled();
        return mPremultiplied;
    }

    public boolean isRecycled() {
        return mRecycled;
    }

    public void prepareToDraw() {
        checkRecycled();
    }

    /**
     * AOSP Bitmap.reconfigure: replaces the allocation with a new width,
     * height and config, preserving the overlapping pixels.
     */
    public void reconfigure(int width, int height, Bitmap.Config config) {
        checkRecycled("Can't call reconfigure() on a recycled bitmap");
        checkWidthHeight(width, height);
        if (config == null) {
            throw new NullPointerException("config");
        }
        if (!isMutable()) {
            throw new IllegalStateException(
                    "only mutable bitmaps may be reconfigured");
        }
        if (config == Bitmap.Config.HARDWARE) {
            throw new IllegalArgumentException(
                    "can't reconfigure to Config.HARDWARE");
        }
        GfxImage replacement = GfxBackend.get().createImage(width, height);
        int[] oldPixels = pixels();
        int oldWidth = getWidth();
        int oldHeight = getHeight();
        int copyWidth = Math.min(oldWidth, width);
        int copyHeight = Math.min(oldHeight, height);
        int[] copied = new int[copyWidth * copyHeight];
        for (int row = 0; row < copyHeight; row++) {
            System.arraycopy(oldPixels, row * oldWidth, copied,
                    row * copyWidth, copyWidth);
        }
        replacement.writePixels(copied, 0, copyWidth, 0, 0,
                copyWidth, copyHeight);
        GfxImage old = mImage;
        mImage = replacement;
        old.close();
        mConfig = config;
        mColorSpace = config == Bitmap.Config.ALPHA_8
                ? null : ColorSpace.get(ColorSpace.Named.SRGB);
        invalidatePixels();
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
        if (this == other) {
            return true;
        }
        return getWidth() == other.getWidth()
                && getHeight() == other.getHeight()
                && getConfig() == other.getConfig()
                && Arrays.equals(pixels(), other.pixels());
    }

    /**
     * AOSP Bitmap.setColorSpace: changes the interpretation of the existing
     * pixels, rejecting null, ALPHA_8 and a numerical range reduction.
     */
    public void setColorSpace(ColorSpace colorSpace) {
        checkRecycled("setColorSpace called on a recycled bitmap");
        if (colorSpace == null) {
            throw new IllegalArgumentException(
                    "The colorSpace cannot be set to null");
        }
        if (getConfig() == Bitmap.Config.ALPHA_8) {
            throw new IllegalArgumentException(
                    "Cannot set a ColorSpace on ALPHA_8");
        }
        if (colorSpace.getModel() != ColorSpace.Model.RGB) {
            throw new IllegalArgumentException(
                    "The ColorSpace must be an RGB color space");
        }
        ColorSpace old = mColorSpace;
        if (old != null) {
            if (old.getComponentCount() != colorSpace.getComponentCount()) {
                throw new IllegalArgumentException(
                        "The new ColorSpace must have the same component"
                                + " count as the current ColorSpace");
            }
            for (int i = 0; i < old.getComponentCount(); i++) {
                if (old.getMinValue(i) < colorSpace.getMinValue(i)) {
                    throw new IllegalArgumentException(
                            "The new ColorSpace cannot increase the minimum"
                                    + " value for any component");
                }
                if (old.getMaxValue(i) > colorSpace.getMaxValue(i)) {
                    throw new IllegalArgumentException(
                            "The new ColorSpace cannot decrease the maximum"
                                    + " value for any component");
                }
            }
        }
        mColorSpace = colorSpace;
    }

    public void setConfig(Bitmap.Config config) {
        reconfigure(getWidth(), getHeight(), config);
    }

    public void setDensity(int density) {
        mDensity = density;
    }

    public void setGainmap(Gainmap gainmap) {
        checkRecycled();
        if (gainmap != null) {
            throw new UnsupportedOperationException(
                    "Tartine: not implemented:"
                            + " Landroid/graphics/Bitmap;->setGainmap"
                            + "(Landroid/graphics/Gainmap;)V");
        }
    }

    public void setHasAlpha(boolean hasAlpha) {
        checkRecycled();
        if (mConfig != Bitmap.Config.RGB_565) {
            mHasAlpha = hasAlpha;
        }
    }

    public void setHasMipMap(boolean hasMipMap) {
        checkRecycled();
        mHasMipMap = hasMipMap;
    }

    public void setHeight(int height) {
        reconfigure(getWidth(), height, getConfig());
    }

    /** AOSP Bitmap.setPixel: one straight ARGB color, mutable only. */
    public void setPixel(int x, int y, int color) {
        checkRecycled("Can't call setPixel() on a recycled bitmap");
        if (!isMutable()) {
            throw new IllegalStateException();
        }
        checkPixelAccess(x, y);
        mImage.writePixel(x, y, toConfigPixel(mConfig, color));
        invalidatePixels();
    }

    /** AOSP Bitmap.setPixels: a row-strided straight ARGB region. */
    public void setPixels(int[] pixels, int offset, int stride,
            int x, int y, int width, int height) {
        checkRecycled("Can't call setPixels() on a recycled bitmap");
        if (pixels == null) {
            throw new NullPointerException("pixels");
        }
        if (!isMutable()) {
            throw new IllegalStateException();
        }
        if (width == 0 || height == 0) {
            return;
        }
        checkPixelsAccess(x, y, width, height, offset, stride, pixels);
        writePixelsUnchecked(pixels, offset, stride, x, y, width, height);
    }

    private void writePixelsUnchecked(int[] pixels, int offset, int stride,
            int x, int y, int width, int height) {
        int[] converted = pixels;
        if (mConfig != Bitmap.Config.ARGB_8888
                && mConfig != Bitmap.Config.RGBA_F16
                && mConfig != Bitmap.Config.RGBA_1010102) {
            converted = new int[width * height];
            for (int row = 0; row < height; row++) {
                for (int column = 0; column < width; column++) {
                    converted[row * width + column] = toConfigPixel(mConfig,
                            pixels[offset + row * stride + column]);
                }
            }
            offset = 0;
            stride = width;
        }
        mImage.writePixels(converted, offset, stride, x, y, width, height);
        invalidatePixels();
    }

    public void setPremultiplied(boolean premultiplied) {
        checkRecycled();
        mPremultiplied = premultiplied;
    }

    public void setWidth(int width) {
        reconfigure(width, getHeight(), getConfig());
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
