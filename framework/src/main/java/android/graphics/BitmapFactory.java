package android.graphics;

import android.content.res.Resources;
import android.util.TypedValue;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxImage;

/** Decodes encoded raster images through the installed renderer backend. */
public class BitmapFactory {

    public BitmapFactory() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/BitmapFactory;-><init>()V");
    }

    /** AOSP BitmapFactory.decodeByteArray without options. */
    public static Bitmap decodeByteArray(byte[] data, int offset, int length) {
        return decodeByteArray(data, offset, length, null);
    }

    /**
     * Decodes one encoded image. Bad input answers null, as on Android;
     * malformed array bounds retain the SDK's range-check exception.
     */
    public static Bitmap decodeByteArray(byte[] data, int offset, int length,
            BitmapFactory.Options opts) {
        if (data == null) {
            throw new NullPointerException("data");
        }
        if ((offset | length) < 0 || offset > data.length
                || length > data.length - offset) {
            throw new ArrayIndexOutOfBoundsException("offset=" + offset
                    + ", length=" + length + ", data.length=" + data.length);
        }
        if (opts != null && opts.mCancel) {
            return null;
        }
        byte[] encoded = Arrays.copyOfRange(data, offset, offset + length);
        GfxImage image = GfxBackend.get().decodeImage(encoded);
        if (image == null) {
            failedDecode(opts);
            return null;
        }
        try {
            int sampleSize = sampleSize(opts);
            int outWidth = sampledDimension(image.getWidth(), sampleSize);
            int outHeight = sampledDimension(image.getHeight(), sampleSize);
            boolean densityScaled = isDensityScaled(opts);
            if (densityScaled) {
                float scale = (float) opts.inTargetDensity / opts.inDensity;
                outWidth = scaledDimension(outWidth, scale);
                outHeight = scaledDimension(outHeight, scale);
            }
            if (opts != null && opts.inJustDecodeBounds) {
                // Bounds mode reports the input dimensions before sampling or
                // density scaling; no output pixels are produced.
                fillOptions(opts, image.getWidth(), image.getHeight(), encoded);
                image.close();
                return null;
            }
            if (outWidth != image.getWidth()
                    || outHeight != image.getHeight()) {
                GfxImage resized = image.resize(outWidth, outHeight,
                        densityScaled);
                image.close();
                image = resized;
            }
            fillOptions(opts, image.getWidth(), image.getHeight(), encoded);
            Bitmap bitmap = new Bitmap(image);
            if (opts != null && opts.inDensity != 0) {
                bitmap.setDensity(densityScaled ? opts.inTargetDensity
                        : opts.inDensity);
            }
            // AOSP's PNG decoder retains the compiled nine-patch chunk so
            // Resources can build a NinePatch without marker borders.
            bitmap.setNinePatchChunk(pngChunk(encoded, "npTc"));
            return bitmap;
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
    }

    public static Bitmap decodeFile(String pathName) {
        return decodeFile(pathName, null);
    }

    /** AOSP decodeFile: an unreadable path is a failed decode, not a crash. */
    public static Bitmap decodeFile(String pathName, BitmapFactory.Options opts) {
        if (pathName == null) {
            return null;
        }
        try (InputStream stream = Files.newInputStream(Paths.get(pathName))) {
            return decodeStream(stream, null, opts);
        } catch (IOException | SecurityException unavailable) {
            failedDecode(opts);
            return null;
        }
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/BitmapFactory;->decodeFileDescriptor(Ljava/io/FileDescriptor;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap decodeFileDescriptor(FileDescriptor arg0, Rect arg1, BitmapFactory.Options arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/BitmapFactory;->decodeFileDescriptor(Ljava/io/FileDescriptor;Landroid/graphics/Rect;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;");
    }

    public static Bitmap decodeResource(Resources res, int id) {
        return decodeResource(res, id, null);
    }

    /** AOSP decodeResource: resource open/close and stream decode. */
    public static Bitmap decodeResource(Resources res, int id,
            BitmapFactory.Options opts) {
        if (res == null) {
            return null;
        }
        TypedValue value = new TypedValue();
        try (InputStream stream = res.openRawResource(id, value)) {
            return decodeResourceStream(res, value, stream, null, opts);
        } catch (Exception unavailable) {
            failedDecode(opts);
            return null;
        }
    }

    /** Decodes a resource stream with its source and target densities. */
    public static Bitmap decodeResourceStream(Resources res, TypedValue value,
            InputStream stream, Rect pad, BitmapFactory.Options opts) {
        Options effective = opts == null ? new Options() : opts;
        if (value != null) {
            if (effective.inDensity == 0
                    && value.density != TypedValue.DENSITY_NONE) {
                effective.inDensity = value.density;
            }
            if (res != null && effective.inTargetDensity == 0) {
                effective.inTargetDensity = res.getDisplayMetrics().densityDpi;
            }
        }
        return decodeStream(stream, pad, effective);
    }

    public static Bitmap decodeStream(InputStream stream) {
        return decodeStream(stream, null, null);
    }

    /** AOSP decodeStream: IO and encoded-format failures answer null. */
    public static Bitmap decodeStream(InputStream stream, Rect outPadding,
            BitmapFactory.Options opts) {
        if (stream == null) {
            failedDecode(opts);
            return null;
        }
        try {
            byte[] encoded = stream.readAllBytes();
            return decodeByteArray(encoded, 0, encoded.length, opts);
        } catch (IOException unavailable) {
            failedDecode(opts);
            return null;
        }
    }

    /** Records dimensions and encoded-format metadata in the options. */
    private static void fillOptions(Options opts, int width, int height,
            byte[] encoded) {
        if (opts == null) {
            return;
        }
        opts.outWidth = width;
        opts.outHeight = height;
        opts.outConfig = Bitmap.Config.ARGB_8888;
        opts.outMimeType = mimeType(encoded);
    }

    /** Android rounds a requested sample down to a power of two. */
    private static int sampleSize(Options opts) {
        if (opts == null || opts.inSampleSize <= 1) {
            return 1;
        }
        return Integer.highestOneBit(opts.inSampleSize);
    }

    private static int sampledDimension(int size, int sampleSize) {
        return Math.max(1, (int) (((long) size + sampleSize - 1)
                / sampleSize));
    }

    private static boolean isDensityScaled(Options opts) {
        return opts != null && opts.inScaled && opts.inDensity > 0
                && opts.inTargetDensity > 0
                && opts.inDensity != opts.inTargetDensity;
    }

    private static int scaledDimension(int size, float scale) {
        return Math.max(1, Math.round(size * scale));
    }

    private static void failedDecode(Options opts) {
        if (opts != null) {
            opts.outWidth = -1;
            opts.outHeight = -1;
            opts.outMimeType = null;
        }
    }

    /**
     * Returns the payload of one PNG chunk, or null when the data is not a
     * PNG or the chunk is absent. Chunk lengths are big-endian and include
     * the four-byte type field but not those two length/type fields or the
     * trailing CRC.
     */
    private static byte[] pngChunk(byte[] data, String type) {
        if (!startsWith(data, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A,
                '\n')) {
            return null;
        }
        int offset = 8;
        while (offset + 8 <= data.length) {
            int length = (data[offset] & 0xFF) << 24
                    | (data[offset + 1] & 0xFF) << 16
                    | (data[offset + 2] & 0xFF) << 8
                    | (data[offset + 3] & 0xFF);
            int end = offset + 8 + length;
            if (length < 0 || end < offset || end + 4 > data.length) {
                return null;
            }
            if (typeMatches(data, offset + 4, type)) {
                return Arrays.copyOfRange(data, offset + 8, end);
            }
            if (typeMatches(data, offset + 4, "IEND")) {
                return null;
            }
            offset = end + 4;
        }
        return null;
    }

    private static boolean typeMatches(byte[] data, int offset, String type) {
        return (data[offset] & 0xFF) == type.charAt(0)
                && (data[offset + 1] & 0xFF) == type.charAt(1)
                && (data[offset + 2] & 0xFF) == type.charAt(2)
                && (data[offset + 3] & 0xFF) == type.charAt(3);
    }

    /** The encoded signatures Android reports through Options.outMimeType. */
    private static String mimeType(byte[] data) {
        if (startsWith(data, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) {
            return "image/png";
        }
        if (startsWith(data, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(data, 0, 'G', 'I', 'F', '8')) {
            return "image/gif";
        }
        if (data.length >= 12 && startsWith(data, 0, 'R', 'I', 'F', 'F')
                && startsWith(data, 8, 'W', 'E', 'B', 'P')) {
            return "image/webp";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int offset, int... signature) {
        if (offset < 0 || data.length - offset < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((data[offset + i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    public static class Options {

        public Bitmap inBitmap;
        public int inDensity;
        public boolean inDither;
        public boolean inInputShareable;
        public boolean inJustDecodeBounds;
        public boolean inMutable;
        public boolean inPreferQualityOverSpeed;
        public ColorSpace inPreferredColorSpace;
        public Bitmap.Config inPreferredConfig = Bitmap.Config.ARGB_8888;
        public boolean inPremultiplied = true;
        public boolean inPurgeable;
        public int inSampleSize;
        public boolean inScaled = true;
        public int inScreenDensity;
        public int inTargetDensity;
        public byte[] inTempStorage;
        public boolean mCancel;
        public ColorSpace outColorSpace;
        public Bitmap.Config outConfig;
        public int outHeight;
        public String outMimeType;
        public int outWidth;

        public Options() {
        }

        /** AOSP Options.requestCancelDecode: native decoders poll this flag. */
        public void requestCancelDecode() {
            mCancel = true;
        }
    }
}
