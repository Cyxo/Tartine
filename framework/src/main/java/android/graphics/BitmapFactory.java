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
        fillOptions(opts, image, encoded);
        if (opts != null && opts.inJustDecodeBounds) {
            image.close();
            return null;
        }
        return new Bitmap(image);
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

    /** Decodes a resource stream and retains its source density when known. */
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
        Bitmap bitmap = decodeStream(stream, pad, effective);
        if (bitmap != null && effective.inDensity != 0) {
            bitmap.setDensity(effective.inDensity);
        }
        return bitmap;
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

    /** Records the native decoder's dimensions even for bounds-only mode. */
    private static void fillOptions(Options opts, GfxImage image,
            byte[] encoded) {
        if (opts == null) {
            return;
        }
        opts.outWidth = image.getWidth();
        opts.outHeight = image.getHeight();
        opts.outConfig = Bitmap.Config.ARGB_8888;
        opts.outMimeType = mimeType(encoded);
    }

    private static void failedDecode(Options opts) {
        if (opts != null) {
            opts.outWidth = -1;
            opts.outHeight = -1;
            opts.outMimeType = null;
        }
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
