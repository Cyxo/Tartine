package tartine.apk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Entry source behind {@link ResourceHostAdapter}: an APK zip (app) or an
 * in-memory entry map (the shipped framework resource archive). Keeping this
 * seam lets the adapter serve both without knowing where the bytes live.
 */
public interface ResourceSource {

    /** Entry bytes, or {@code null} when the source has no such entry. */
    byte[] read(String path) throws IOException;

    /** All entry names, sorted. */
    List<String> entries();

    /** An APK-backed source. */
    static ResourceSource of(ApkReader apk) {
        return new ApkSource(apk);
    }

    /** A fully in-memory source (entry name to bytes). */
    static ResourceSource of(Map<String, byte[]> entries) {
        return new MemorySource(entries);
    }

    /** APK zip entries; {@link ApkReader#readEntry} throws for a missing name. */
    final class ApkSource implements ResourceSource {
        private final ApkReader apk;

        private ApkSource(ApkReader apk) {
            this.apk = apk;
        }

        @Override
        public byte[] read(String path) throws IOException {
            return apk.readEntry(path);
        }

        @Override
        public List<String> entries() {
            return apk.entries();
        }
    }

    /** Default methods need a concrete holder; entries are a sorted snapshot. */
    final class MemorySource implements ResourceSource {
        private final Map<String, byte[]> entries;
        private final List<String> names;

        private MemorySource(Map<String, byte[]> entries) {
            this.entries = entries;
            List<String> sorted = new ArrayList<>(entries.keySet());
            Collections.sort(sorted);
            this.names = Collections.unmodifiableList(sorted);
        }

        @Override
        public byte[] read(String path) {
            return entries.get(path);
        }

        @Override
        public List<String> entries() {
            return names;
        }
    }
}
