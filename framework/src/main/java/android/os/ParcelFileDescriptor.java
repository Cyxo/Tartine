package android.os;

import java.io.Closeable;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.DatagramSocket;
import java.net.Socket;

    public class ParcelFileDescriptor implements Closeable, Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int MODE_APPEND = 33554432;
    public static final int MODE_CREATE = 134217728;
    public static final int MODE_READ_ONLY = 268435456;
    public static final int MODE_READ_WRITE = 805306368;
    public static final int MODE_TRUNCATE = 67108864;
    public static final int MODE_WORLD_READABLE = 1;
    public static final int MODE_WORLD_WRITEABLE = 2;
    public static final int MODE_WRITE_ONLY = 536870912;

    public ParcelFileDescriptor(ParcelFileDescriptor arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;-><init>(Landroid/os/ParcelFileDescriptor;)V");
    }

    public static ParcelFileDescriptor adoptFd(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->adoptFd(I)Landroid/os/ParcelFileDescriptor;");
    }

    public boolean canDetectErrors() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->canDetectErrors()Z");
    }

    public void checkError() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->checkError()V");
    }

    /** Closes the host descriptor; repeated closes are harmless. */
    public void close() throws IOException {
        if (mFile != null) {
            mFile.close();
        }
    }

    /** AOSP closeWithError: close and report the error to reliable peers. */
    public void closeWithError(String arg0) throws IOException {
        close();
    }

    public static ParcelFileDescriptor[] createPipe() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->createPipe()[Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor[] createReliablePipe() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->createReliablePipe()[Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor[] createReliableSocketPair() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->createReliableSocketPair()[Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor[] createSocketPair() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->createSocketPair()[Landroid/os/ParcelFileDescriptor;");
    }

    public int describeContents() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->describeContents()I");
    }

    public int detachFd() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->detachFd()I");
    }

    public ParcelFileDescriptor dup() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->dup()Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor dup(FileDescriptor arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->dup(Ljava/io/FileDescriptor;)Landroid/os/ParcelFileDescriptor;");
    }

    protected void finalize() {
        try {
            close();
        } catch (IOException ignored) {
            // Finalization cannot report a close failure to the caller.
        }
    }

    public static ParcelFileDescriptor fromDatagramSocket(DatagramSocket arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->fromDatagramSocket(Ljava/net/DatagramSocket;)Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor fromFd(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->fromFd(I)Landroid/os/ParcelFileDescriptor;");
    }

    public static ParcelFileDescriptor fromSocket(Socket arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->fromSocket(Ljava/net/Socket;)Landroid/os/ParcelFileDescriptor;");
    }

    public int getFd() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->getFd()I");
    }

    /** The real host descriptor used by FileInput/OutputStream and audio. */
    public FileDescriptor getFileDescriptor() {
        return mFile == null ? new FileDescriptor() : mDescriptor;
    }

    /** AOSP getStatSize: file length, or -1 when it cannot be determined. */
    public long getStatSize() {
        if (mFile == null) {
            return -1;
        }
        try {
            return mFile.length();
        } catch (IOException e) {
            return -1;
        }
    }

    /** Opens a host file with the AOSP read/write, truncate and append modes. */
    public static ParcelFileDescriptor open(File arg0, int arg1)
            throws FileNotFoundException {
        boolean write = (arg1 & MODE_READ_WRITE) == MODE_READ_WRITE
                || (arg1 & MODE_WRITE_ONLY) == MODE_WRITE_ONLY;
        RandomAccessFile file = new RandomAccessFile(arg0,
                write ? "rw" : "r");
        try {
            if (write && (arg1 & MODE_TRUNCATE) != 0) {
                file.setLength(0);
            }
            if (write && (arg1 & MODE_APPEND) != 0) {
                file.seek(file.length());
            }
            return new ParcelFileDescriptor(file);
        } catch (IOException | RuntimeException e) {
            try {
                file.close();
            } catch (IOException ignored) {
                // Preserve the open/mode failure.
            }
            if (e instanceof FileNotFoundException notFound) {
                throw notFound;
            }
            throw new FileNotFoundException(arg0 + ": " + e.getMessage());
        }
    }

    public static ParcelFileDescriptor open(File arg0, int arg1, Handler arg2, ParcelFileDescriptor.OnCloseListener arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->open(Ljava/io/File;ILandroid/os/Handler;Landroid/os/ParcelFileDescriptor$OnCloseListener;)Landroid/os/ParcelFileDescriptor;");
    }

    public static int parseMode(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->parseMode(Ljava/lang/String;)I");
    }

    public String toString() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->toString()Ljava/lang/String;");
    }

    public static ParcelFileDescriptor wrap(ParcelFileDescriptor arg0, Handler arg1, ParcelFileDescriptor.OnCloseListener arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->wrap(Landroid/os/ParcelFileDescriptor;Landroid/os/Handler;Landroid/os/ParcelFileDescriptor$OnCloseListener;)Landroid/os/ParcelFileDescriptor;");
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/ParcelFileDescriptor;->writeToParcel(Landroid/os/Parcel;I)V");
    }

        private RandomAccessFile mFile;
        private FileDescriptor mDescriptor;

        private ParcelFileDescriptor(RandomAccessFile file) throws IOException {
            mFile = file;
            mDescriptor = file.getFD();
        }

        /** Scratch mirror constructor (SkeletonGen). */
        public ParcelFileDescriptor() {
        }
        public static interface OnCloseListener {

        public abstract void onClose(IOException arg0);
        }
    }
