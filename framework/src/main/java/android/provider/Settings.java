package android.provider;

import android.content.ContentResolver;
import android.net.Uri;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Locale;
import tartine.fw.AppFiles;

public final class Settings {
    public static final String AUTHORITY = "settings";

    public static final class Global {
        public static final String ANIMATOR_DURATION_SCALE =
                "animator_duration_scale";
        public static final String TRANSITION_ANIMATION_SCALE =
                "transition_animation_scale";
        public static final String WINDOW_ANIMATION_SCALE =
                "window_animation_scale";

        public static Uri getUriFor(String name) {
            return Uri.parse("content://" + AUTHORITY + "/global/" + name);
        }

        public static float getFloat(ContentResolver cr,
                String name, float def) {
            return def;
        }

        // Settings... methods often return int too
        public static int getInt(ContentResolver cr,
                String name, int def) {
            return def;
        }

        public static String getString(ContentResolver cr,
                String name) {
            return null;
        }
    }

    public static final class System {
        public static final String FONT_SCALE = "font_scale";

        public static Uri getUriFor(String name) {
            return Uri.parse("content://" + AUTHORITY + "/system/" + name);
        }
    }

    public static final class Secure {
        public static final String ANDROID_ID = "android_id";

        private static final String ID_FILE = "android-id.txt";
        private static String androidId;

        private Secure() {
        }

        public static Uri getUriFor(String name) {
            return Uri.parse("content://" + AUTHORITY + "/secure/" + name);
        }

        /**
         * AOSP Secure.getString for the shell's stable per-app ANDROID_ID.
         * Other secure settings have no desktop value and answer null.
         */
        public static synchronized String getString(ContentResolver resolver,
                String name) {
            if (!ANDROID_ID.equals(name)) {
                return null;
            }
            if (androidId == null) {
                androidId = loadOrCreateAndroidId();
            }
            return androidId;
        }

        /** Test seam: forget the cached ID but keep the persisted value. */
        public static synchronized void resetForTests() {
            androidId = null;
        }

        private static String loadOrCreateAndroidId() {
            Path file = idFile();
            if (file != null && Files.isRegularFile(file)) {
                try {
                    String value = Files.readString(file,
                            StandardCharsets.UTF_8).trim();
                    if (value.matches("[0-9a-f]{16}")) {
                        return value;
                    }
                } catch (IOException ignored) {
                    // Fall through and replace an unreadable identifier.
                }
            }
            String value = String.format(Locale.ROOT, "%016x",
                    new SecureRandom().nextLong());
            if (file != null) {
                try {
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, value, StandardCharsets.UTF_8);
                } catch (IOException ignored) {
                    // The process-local value still behaves consistently.
                }
            }
            return value;
        }

        private static Path idFile() {
            Path dataDir = AppFiles.dataDir();
            return dataDir == null ? null : dataDir.resolve(ID_FILE);
        }
    }
}
