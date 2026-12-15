package android.content.res;

import android.os.Bundle;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import java.io.Closeable;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/** A file-descriptor range, ported from AOSP AssetFileDescriptor. */
public class AssetFileDescriptor implements Closeable, Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final long UNKNOWN_LENGTH = -1L;

    private ParcelFileDescriptor mFd;
    private long mStartOffset;
    private long mLength;
    private Bundle mExtras;

    public AssetFileDescriptor(ParcelFileDescriptor arg0, long arg1, long arg2) {
        this(arg0, arg1, arg2, null);
    }

    public AssetFileDescriptor(ParcelFileDescriptor arg0, long arg1, long arg2,
            Bundle arg3) {
        if (arg0 == null) {
            throw new NullPointerException("fd");
        }
        if (arg2 < 0 && arg1 != 0) {
            throw new IllegalArgumentException(
                    "startOffset must be zero for an unknown length");
        }
        mFd = arg0;
        mStartOffset = arg1;
        mLength = arg2;
        mExtras = arg3;
    }

    /** AOSP close: closes the owned ParcelFileDescriptor. */
    public void close() throws IOException {
        if (mFd != null) {
            mFd.close();
        }
    }

    /**
     * AOSP createInputStream: seek to startOffset and, when declared, bound
     * reads to length. Closing the stream also closes this descriptor.
     */
    public FileInputStream createInputStream() throws IOException {
        return new AssetInputStream(this);
    }

    /** AOSP createOutputStream over the same descriptor and start offset. */
    public FileOutputStream createOutputStream() throws IOException {
        FileOutputStream stream = new FileOutputStream(getFileDescriptor());
        if (mStartOffset > 0) {
            stream.getChannel().position(mStartOffset);
        }
        return stream;
    }

    public int describeContents() {
        return 0;
    }

    /** The constructor's length, including UNKNOWN_LENGTH when undeclared. */
    public long getDeclaredLength() {
        return mLength;
    }

    public Bundle getExtras() {
        return mExtras;
    }

    public FileDescriptor getFileDescriptor() {
        return mFd.getFileDescriptor();
    }

    /** AOSP getLength: declared length or remaining file size. */
    public long getLength() {
        if (mLength >= 0) {
            return mLength;
        }
        long size = mFd.getStatSize();
        return size < 0 ? UNKNOWN_LENGTH : size - mStartOffset;
    }

    public ParcelFileDescriptor getParcelFileDescriptor() {
        return mFd;
    }

    public long getStartOffset() {
        return mStartOffset;
    }

    public String toString() {
        return "{AssetFileDescriptor: " + mFd + " start=" + mStartOffset
                + " length=" + mLength + "}";
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/res/AssetFileDescriptor;->writeToParcel(Landroid/os/Parcel;I)V");
    }

    /** FileInputStream with AOSP AutoCloseInputStream's offset/length rules. */
    private static final class AssetInputStream extends FileInputStream {
        private final AssetFileDescriptor owner;
        private long remaining;

        AssetInputStream(AssetFileDescriptor descriptor) throws IOException {
            super(descriptor.getFileDescriptor());
            owner = descriptor;
            skipFully(descriptor.mStartOffset);
            remaining = descriptor.mLength < 0 ? Long.MAX_VALUE
                    : descriptor.mLength;
        }

        @Override
        public int read() throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int value = super.read();
            if (value >= 0 && remaining != Long.MAX_VALUE) {
                remaining--;
            }
            return value;
        }

        @Override
        public int read(byte[] buffer) throws IOException {
            return read(buffer, 0, buffer.length);
        }

        @Override
        public int read(byte[] buffer, int offset, int length)
                throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int count = remaining == Long.MAX_VALUE ? length
                    : (int) Math.min(length, remaining);
            int read = super.read(buffer, offset, count);
            if (read > 0 && remaining != Long.MAX_VALUE) {
                remaining -= read;
            }
            return read;
        }

        @Override
        public int available() throws IOException {
            int available = super.available();
            return remaining == Long.MAX_VALUE ? available
                    : (int) Math.min(available, remaining);
        }

        @Override
        public long skip(long count) throws IOException {
            if (remaining == 0) {
                return 0;
            }
            long requested = remaining == Long.MAX_VALUE ? count
                    : Math.min(count, remaining);
            long skipped = super.skip(requested);
            if (remaining != Long.MAX_VALUE) {
                remaining -= skipped;
            }
            return skipped;
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                owner.close();
            }
        }

        private void skipFully(long count) throws IOException {
            long left = count;
            while (left > 0) {
                long skipped = super.skip(left);
                if (skipped <= 0) {
                    if (super.read() < 0) {
                        throw new IOException("asset starts beyond end of file");
                    }
                    skipped = 1;
                }
                left -= skipped;
            }
        }
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public AssetFileDescriptor() {
    }
}
