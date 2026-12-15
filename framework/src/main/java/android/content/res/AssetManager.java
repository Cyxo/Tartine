package android.content.res;

import android.os.ParcelFileDescriptor;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import tartine.fw.AppFiles;
import tartine.fw.AppResourceHost;
import tartine.fw.AppResources;

/**
 * Tartine: the asset manager seam. On a device this is the native
 * {@code AssetManager} over the APK's {@code assets/} directory; the shell
 * reads those entries through the installed {@link AppResourceHost}, keyed by
 * the {@code assets/}-prefixed APK path.
 */
public class AssetManager implements AutoCloseable {

    public static final int ACCESS_BUFFER = 3;
    public static final int ACCESS_RANDOM = 1;
    public static final int ACCESS_STREAMING = 2;
    public static final int ACCESS_UNKNOWN = 0;

    protected AssetManager() {
    }

    public void close() {
        // the host owns the APK reader; nothing to release here
    }

    protected void finalize() {
        close();
    }

    public String[] getLocales() {
        // No locale overlay pipeline yet; the shell serves one locale.
        return new String[0];
    }

    public String[] list(String path) {
        AppResourceHost host = AppResources.host();
        if (host == null) {
            return new String[0];
        }
        String normalized = path == null ? "" : path;
        String[] names = host.assetList("assets/"
                + (normalized.isEmpty() ? "" : normalized));
        return names == null ? new String[0] : names;
    }

    public InputStream open(String fileName) throws FileNotFoundException {
        return open(fileName, ACCESS_STREAMING);
    }

    public InputStream open(String fileName, int accessMode) throws FileNotFoundException {
        AppResourceHost host = AppResources.host();
        byte[] bytes = host == null ? null : host.asset(assetPath(fileName));
        if (bytes == null) {
            throw new FileNotFoundException("asset not found: " + fileName);
        }
        return new ByteArrayInputStream(bytes);
    }

    /**
     * AOSP openFd exposes an uncompressed asset as a descriptor range. The
     * resource seam supplies bytes, so the host materialises a private
     * read-only cache file; media APIs can then use either the real
     * FileDescriptor or createInputStream without a special asset protocol.
     */
    public AssetFileDescriptor openFd(String fileName) throws IOException {
        AppResourceHost host = AppResources.host();
        byte[] bytes = host == null ? null : host.asset(assetPath(fileName));
        if (bytes == null) {
            throw new FileNotFoundException("asset not found: " + fileName);
        }
        Path dataDir = AppFiles.dataDir();
        if (dataDir == null) {
            throw new IOException("asset descriptors need an app data mount");
        }
        Path cache = dataDir.resolve("cache").resolve("asset-fd");
        Files.createDirectories(cache);
        Path temporary = Files.createTempFile(cache, "openFd-", ".asset");
        try {
            Files.write(temporary, bytes);
            ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(
                    temporary.toFile(), ParcelFileDescriptor.MODE_READ_ONLY);
            temporary.toFile().deleteOnExit();
            return new AssetFileDescriptor(descriptor, 0, bytes.length);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temporary);
            throw e;
        }
    }

    public AssetFileDescriptor openNonAssetFd(int cookie, String fileName)
            throws java.io.IOException {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: AssetManager.openNonAssetFd(int, String)");
    }

    public AssetFileDescriptor openNonAssetFd(String fileName) throws java.io.IOException {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: AssetManager.openNonAssetFd(String)");
    }

    public XmlResourceParser openXmlResourceParser(int cookie, String fileName)
            throws java.io.IOException {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: AssetManager.openXmlResourceParser(int, String)");
    }

    public XmlResourceParser openXmlResourceParser(String fileName)
            throws java.io.IOException {
        throw new UnsupportedOperationException(
                "Tartine: not implemented: AssetManager.openXmlResourceParser(String)");
    }

    private static String assetPath(String fileName) {
        if (fileName == null) {
            return null;
        }
        return fileName.startsWith("assets/") ? fileName : "assets/" + fileName;
    }
}
