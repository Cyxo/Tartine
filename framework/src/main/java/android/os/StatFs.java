package android.os;

import java.io.File;
import tartine.fw.AppFiles;

/**
 * AOSP {@code android.os.StatFs} over the host filesystem.
 *
 * <p>Guest paths name the app-data mount, so the statistics are read from
 * the host directory backing that mount (or the host temp directory when no
 * app is installed). Values use a 4096-byte block size, the same shape the
 * platform reports; the byte/long accessors are exact host values.
 */
public class StatFs {
    private static final int BLOCK_SIZE = 4096;

    private long blockCount;
    private long freeBlocks;
    private long availableBlocks;

    public StatFs(String path) {
        restat(path);
    }

    /** AOSP StatFs.restat: re-read the mount's space counters. */
    public void restat(String path) {
        File root = root(path);
        long total = root.getTotalSpace();
        long free = root.getFreeSpace();
        long usable = root.getUsableSpace();
        blockCount = total / BLOCK_SIZE;
        freeBlocks = free / BLOCK_SIZE;
        availableBlocks = usable / BLOCK_SIZE;
    }

    private static File root(String path) {
        java.nio.file.Path data = AppFiles.dataDir();
        if (data != null) {
            return data.toFile();
        }
        return new File(System.getProperty("java.io.tmpdir", "."));
    }

    public int getBlockSize() {
        return BLOCK_SIZE;
    }

    public int getBlockCount() {
        return (int) blockCount;
    }

    public int getFreeBlocks() {
        return (int) freeBlocks;
    }

    public int getAvailableBlocks() {
        return (int) availableBlocks;
    }

    public long getBlockSizeLong() {
        return BLOCK_SIZE;
    }

    public long getBlockCountLong() {
        return blockCount;
    }

    public long getFreeBlocksLong() {
        return freeBlocks;
    }

    public long getAvailableBlocksLong() {
        return availableBlocks;
    }

    public long getTotalBytes() {
        return blockCount * BLOCK_SIZE;
    }

    public long getFreeBytes() {
        return freeBlocks * BLOCK_SIZE;
    }

    public long getAvailableBytes() {
        return availableBlocks * BLOCK_SIZE;
    }
}
