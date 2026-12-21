package android.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.ContentResolver;
import android.net.Uri;
import org.junit.jupiter.api.Test;

class MediaStoreTest {

    @Test
    void audioPathUsesTheExternalMediaCollection() {
        Uri uri = MediaStore.Audio.Media.getContentUriForPath(
                "/storage/emulated/0/musical/Recordings/demo.wav");

        assertEquals(MediaStore.AUTHORITY, uri.getAuthority());
        assertEquals(0, new ContentResolver(null).delete(uri, "_data=?", null));
    }
}
