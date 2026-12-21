package android.provider;

import android.net.Uri;

/**
 * Tartine: the media provider's public URI surface. The desktop shell has no
 * media database, but apps still construct media URIs for playback and
 * deletion; the audio collection URI is enough for those callers.
 */
public final class MediaStore {
    public static final String AUTHORITY = "media";
    public static final Uri EXTERNAL_CONTENT_URI =
            Uri.parse("content://" + AUTHORITY + "/external");

    private MediaStore() {
    }

    public static final class Audio {
        private Audio() {
        }

        public static final class Media {
            public static final Uri EXTERNAL_CONTENT_URI =
                    Uri.parse("content://" + AUTHORITY
                            + "/external/audio/media");

            private Media() {
            }

            /** AOSP MediaStore.Audio.Media.getContentUriForPath. */
            public static Uri getContentUriForPath(String path) {
                return EXTERNAL_CONTENT_URI;
            }
        }
    }
}
