package android.graphics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.Resources;
import android.util.TypedValue;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.DisplayConfig;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** APK-independent bitmap decoding, pixel access, and native lifetime tests. */
class BitmapFactoryTest {

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        AppResources.install(null);
        DisplayConfig.reset();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
        AppResources.install(null);
        DisplayConfig.reset();
    }

    @Test
    void streamDecodeExposesDimensionsPixelsAndByteCount() {
        BitmapFactory.Options options = new BitmapFactory.Options();

        Bitmap bitmap = BitmapFactory.decodeStream(
                new ByteArrayInputStream(PNG), null, options);

        assertEquals(2, bitmap.getWidth());
        assertEquals(2, bitmap.getHeight());
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.getConfig());
        assertEquals(8, bitmap.getRowBytes());
        assertEquals(16, bitmap.getByteCount());
        assertEquals(16, bitmap.getAllocationByteCount());
        assertEquals(2, options.outWidth);
        assertEquals(2, options.outHeight);
        assertEquals(Bitmap.Config.ARGB_8888, options.outConfig);
        assertEquals("image/png", options.outMimeType);
        assertEquals(0xFF000000, bitmap.getPixel(0, 0));
        assertEquals(0xFF000003, bitmap.getPixel(1, 1));

        int[] pixels = new int[6];
        bitmap.getPixels(pixels, 1, 3, 0, 0, 2, 2);
        assertArrayEquals(new int[] {
                0, 0xFF000000, 0xFF000001, 0, 0xFF000002, 0xFF000003
        }, pixels);
        assertThrows(IllegalArgumentException.class,
                () -> bitmap.getPixel(2, 0));
        assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> bitmap.getPixels(new int[3], 0, 2, 0, 0, 2, 2));
        bitmap.recycle();
    }

    @Test
    void pngNinePatchChunkIsRetainedForTheResourceLoader() {
        byte[] chunk = {0, 2, 2, 0, 0, 0, 0, 32};
        byte[] encoded = pngWithChunk("npTc", chunk);

        Bitmap bitmap = BitmapFactory.decodeByteArray(encoded, 0,
                encoded.length);

        assertArrayEquals(chunk, bitmap.getNinePatchChunk());
        assertNull(BitmapFactory.decodeByteArray(PNG, 0, PNG.length)
                .getNinePatchChunk());
        bitmap.recycle();
    }

    private static byte[] pngWithChunk(String type, byte[] payload) {
        byte[] encoded = new byte[PNG.length + 12 + payload.length];
        System.arraycopy(PNG, 0, encoded, 0, PNG.length);
        int offset = PNG.length;
        int length = payload.length;
        encoded[offset] = (byte) (length >>> 24);
        encoded[offset + 1] = (byte) (length >>> 16);
        encoded[offset + 2] = (byte) (length >>> 8);
        encoded[offset + 3] = (byte) length;
        for (int i = 0; i < 4; i++) {
            encoded[offset + 4 + i] = (byte) type.charAt(i);
        }
        System.arraycopy(payload, 0, encoded, offset + 8, payload.length);
        return encoded;
    }

    @Test
    void byteArrayRangeIsIsolatedAndValidated() {
        byte[] framed = new byte[PNG.length + 4];
        System.arraycopy(PNG, 0, framed, 2, PNG.length);

        Bitmap bitmap = BitmapFactory.decodeByteArray(framed, 2, PNG.length);

        assertTrue(backend.calls.contains("decodeImage(" + PNG.length + ")"));
        assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> BitmapFactory.decodeByteArray(framed, 5, PNG.length));
        bitmap.recycle();
    }

    @Test
    void boundsOnlyDecodeClosesTheNativeImage() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;

        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length,
                options);

        assertNull(bitmap);
        assertEquals(2, options.outWidth);
        assertEquals(2, options.outHeight);
        assertEquals("image/png", options.outMimeType);
        assertTrue(backend.lastImage.isClosed());
    }

    @Test
    void boundsOnlyDecodeIgnoresSamplingAndDensityScaling() {
        backend.decodedImageWidth = 8;
        backend.decodedImageHeight = 4;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        options.inSampleSize = 2;
        options.inDensity = 160;
        options.inTargetDensity = 320;

        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length,
                options);

        assertNull(bitmap);
        assertEquals(8, options.outWidth);
        assertEquals(4, options.outHeight);
        assertFalse(backend.calls.stream()
                .anyMatch(call -> call.startsWith("image.resize(")));
        assertTrue(backend.lastImage.isClosed());
    }

    @Test
    void invalidBytesAndIoFailuresReturnNull() throws IOException {
        backend.rejectImages = true;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.outWidth = 9;
        options.outHeight = 9;

        assertNull(BitmapFactory.decodeByteArray(PNG, 0, PNG.length, options));
        assertEquals(-1, options.outWidth);
        assertEquals(-1, options.outHeight);
        assertNull(options.outMimeType);

        try (InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken test stream");
            }

            @Override
            public int read(byte[] bytes, int offset, int length)
                    throws IOException {
                throw new IOException("broken test stream");
            }
        }) {
            assertNull(BitmapFactory.decodeStream(broken));
        }
        assertNull(BitmapFactory.decodeStream(null));
    }

    @Test
    void sampleSizeRoundsDownAndResizeClosesTheDecodedImage() {
        backend.decodedImageWidth = 8;
        backend.decodedImageHeight = 4;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 3;

        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length,
                options);

        assertEquals(4, bitmap.getWidth());
        assertEquals(2, bitmap.getHeight());
        assertEquals(4, options.outWidth);
        assertEquals(2, options.outHeight);
        assertTrue(backend.lastImage.isClosed());
        assertTrue(backend.calls.contains(
                "image.resize(4x2,filter=false)"));
        bitmap.recycle();
    }

    @Test
    void generatedFrameworkResourceDecodesAndScalesFromItsSourceDensity() {
        backend.decodedImageWidth = 12;
        backend.decodedImageHeight = 8;
        DisplayConfig.set(480, 960, 1.25f);
        Resources resources = new Resources();
        TypedValue selected = new TypedValue();
        int info = 0x01080041;
        resources.getValue(info, selected, true);

        Bitmap bitmap = BitmapFactory.decodeResource(resources, info);

        assertNotNull(bitmap);
        assertEquals(240, selected.density);
        assertEquals(10, bitmap.getWidth());
        assertEquals(7, bitmap.getHeight());
        assertEquals(200, bitmap.getDensity());
        assertTrue(backend.calls.contains("image.resize(10x7,filter=true)"));
        bitmap.recycle();
    }

    @Test
    void explicitDensityDrawableUsesRequestedSourceAndTargetDensity() {
        int info = 0x01080041;
        backend.decodedImageWidth = 12;
        backend.decodedImageHeight = 8;
        Resources resources = new Resources();

        android.graphics.drawable.BitmapDrawable drawable =
                (android.graphics.drawable.BitmapDrawable)
                        resources.getDrawableForDensity(info, 240);
        Bitmap bitmap = drawable.getBitmap();

        assertEquals(12, bitmap.getWidth());
        assertEquals(8, bitmap.getHeight());
        assertEquals(240, bitmap.getDensity());
        assertEquals(240, drawable.getTargetDensity());
        assertFalse(backend.calls.stream()
                .anyMatch(call -> call.startsWith("image.resize(")));
        bitmap.recycle();

        android.graphics.drawable.BitmapDrawable themed =
                (android.graphics.drawable.BitmapDrawable)
                        resources.getDrawableForDensity(info, 240, null);
        assertEquals(240, themed.getBitmap().getDensity());
        themed.getBitmap().recycle();
    }

    @Test
    void resourceStreamDecodeScalesToTargetDensity() {
        Resources resources = new Resources();
        TypedValue value = new TypedValue();
        value.density = 240;
        BitmapFactory.Options options = new BitmapFactory.Options();

        Bitmap bitmap = BitmapFactory.decodeResourceStream(resources, value,
                new ByteArrayInputStream(PNG), null, options);

        assertEquals(1, bitmap.getWidth());
        assertEquals(1, bitmap.getHeight());
        assertEquals(160, bitmap.getDensity());
        assertEquals(240, options.inDensity);
        assertEquals(resources.getDisplayMetrics().densityDpi,
                options.inTargetDensity);
        assertEquals(1, options.outWidth);
        assertEquals(1, options.outHeight);
        bitmap.recycle();
    }

    @Test
    void sourceAndTargetDensityScaleTheDecodedPixels() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inDensity = 160;
        options.inTargetDensity = 320;

        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length,
                options);

        assertEquals(4, bitmap.getWidth());
        assertEquals(4, bitmap.getHeight());
        assertEquals(320, bitmap.getDensity());
        assertTrue(backend.calls.contains(
                "image.resize(4x4,filter=true)"));
        bitmap.recycle();
    }

    @Test
    void disabledDensityScalingRetainsSourceDimensionsAndDensity() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inDensity = 160;
        options.inTargetDensity = 320;
        options.inScaled = false;

        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length,
                options);

        assertEquals(2, bitmap.getWidth());
        assertEquals(2, bitmap.getHeight());
        assertEquals(160, bitmap.getDensity());
        assertFalse(backend.calls.stream()
                .anyMatch(call -> call.startsWith("image.resize(")));
        bitmap.recycle();
    }

    @Test
    void cancellationSkipsNativeDecoding() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.requestCancelDecode();

        assertNull(BitmapFactory.decodeByteArray(PNG, 0, PNG.length, options));
        assertTrue(backend.calls.isEmpty());
    }

    @Test
    void recyclingReleasesOnceAndRejectsLaterAccess() {
        Bitmap bitmap = BitmapFactory.decodeByteArray(PNG, 0, PNG.length);
        final RecordingBackend.FakeImage image = backend.lastImage;
        assertFalse(bitmap.isRecycled());

        bitmap.recycle();
        bitmap.recycle();

        assertTrue(bitmap.isRecycled());
        assertTrue(image.isClosed());
        assertEquals(1, backend.calls.stream()
                .filter("image.close"::equals).count());
        assertThrows(IllegalStateException.class, bitmap::getWidth);
        assertThrows(IllegalStateException.class,
                () -> bitmap.getPixel(0, 0));
    }
}
