package tartine.guest;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.zip.ZipFile;

/**
 * Guest-facing {@link ZipFile}: the translator rewrites
 * {@code NEW java.util.zip.ZipFile} and its constructor call here, so the
 * archive path resolves through the {@link tartine.runtime.Vfs} like every
 * other guest file. An unmapped path fails with {@link java.io.FileNotFoundException}
 * instead of opening a host archive, and {@link #getName()}/{@link #toString()}
 * answer the guest spelling rather than the mapped host path.
 */
public final class GuestZipFile extends ZipFile {
    private final String guestName;

    public GuestZipFile(String name) throws IOException {
        super(GuestFileStreams.hostForRead(name));
        guestName = name;
    }

    public GuestZipFile(String name, Charset charset) throws IOException {
        super(GuestFileStreams.hostForRead(name), charset);
        guestName = name;
    }

    public GuestZipFile(File file) throws IOException {
        super(GuestFileStreams.hostForRead(file));
        guestName = GuestFiles.guestPath(file);
    }

    public GuestZipFile(File file, Charset charset) throws IOException {
        super(GuestFileStreams.hostForRead(file), charset);
        guestName = GuestFiles.guestPath(file);
    }

    public GuestZipFile(File file, int mode) throws IOException {
        this(file, mode, null);
    }

    public GuestZipFile(File file, int mode, Charset charset)
            throws IOException {
        super(hostForRead(file, mode), charset);
        guestName = GuestFiles.guestPath(file);
    }

    private static File hostForRead(File file, int mode) throws IOException {
        if ((mode & ZipFile.OPEN_DELETE) != 0) {
            throw new SandboxDenied(
                    "ZipFile OPEN_DELETE is not available in the guest sandbox");
        }
        return GuestFileStreams.hostForRead(file);
    }

    @Override
    public String getName() {
        return guestName;
    }

    @Override
    public String toString() {
        return guestName;
    }
}
