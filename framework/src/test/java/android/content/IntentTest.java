package android.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * AOSP parity for the Intent fields and methods the guest share/export path
 * drives. Source: aosp-mirror/platform_frameworks_base
 * core/java/android/content/Intent.java (setAction/getAction, setType/getType,
 * addFlags/getFlags, getData/getClipData, the putExtra overloads, the
 * String-action constructor, and createChooser).
 */
class IntentTest {

    @Test
    void actionConstructorAndSetterStoreTheInternedAction() {
        assertEquals("android.intent.action.SEND",
                new Intent("android.intent.action.SEND").getAction());

        Intent intent = new Intent();
        assertNull(intent.getAction());
        assertSame(intent, intent.setAction("android.intent.action.SEND"),
                "the setters return this for chaining");
        assertEquals("android.intent.action.SEND", intent.getAction());
    }

    @Test
    void typeFlagsAndDataRoundTrip() {
        Intent intent = new Intent();
        assertNull(intent.getType());
        assertEquals(0, intent.getFlags());
        assertNull(intent.getData());
        assertNull(intent.getClipData());

        intent.setType("text/plain");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        assertEquals("text/plain", intent.getType());
        assertEquals(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_ACTIVITY_NEW_TASK,
                intent.getFlags(), "flags OR together");
    }

    @Test
    void resolveTypeIfNeededAvoidsResolverForExplicitOrUntypedIntents() {
        ContentResolver resolver = new ContentResolver(new Context());
        Intent explicit = new Intent()
                .setComponent(new ComponentName("com.example.app", "Receiver"))
                .setType("text/plain");
        assertEquals("text/plain", explicit.resolveTypeIfNeeded(resolver));

        Intent implicit = new Intent(Intent.ACTION_SEND);
        assertNull(implicit.resolveTypeIfNeeded(resolver));
        assertNull(implicit.resolveType(resolver));
        implicit.setType("image/png");
        assertEquals("image/png", implicit.resolveTypeIfNeeded(resolver));
        assertEquals("image/png", implicit.resolveType(new Context()));
    }

    @Test
    void putExtraStoresExtrasReadableThroughGetExtras() {
        Intent intent = new Intent();
        assertNull(intent.getExtras(), "a fresh intent carries no extras");

        intent.putExtra(Intent.EXTRA_TEXT, "the logs");
        intent.putExtra(Intent.EXTRA_SUBJECT, (CharSequence) "subject");
        Intent nested = new Intent("nested");
        intent.putExtra("nested", nested);

        Bundle extras = intent.getExtras();
        assertEquals("the logs", extras.getString(Intent.EXTRA_TEXT));
        assertEquals("subject", extras.getCharSequence(Intent.EXTRA_SUBJECT));
        assertSame(nested, extras.getParcelable("nested"),
                "a Parcelable extra is stored as-is");
    }

    @Test
    void createChooserWrapsTheTargetWithActionTitleAndIntent() {
        Intent target = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "the logs");

        Intent chooser = Intent.createChooser(target, "Export Logs");

        assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
        assertEquals("Export Logs",
                chooser.getExtras().getCharSequence(Intent.EXTRA_TITLE));
        assertSame(target,
                chooser.getExtras().getParcelable(Intent.EXTRA_INTENT));
    }

    @Test
    void contextWrapperDelegatesStartActivityToItsBase() {
        RecordingContext base = new RecordingContext();
        ContextWrapper wrapper = new ContextWrapper(base);
        Intent intent = new Intent(Intent.ACTION_SEND);

        wrapper.startActivity(intent);

        assertSame(intent, base.started.get(0), "the base context receives it");
    }

    @Test
    void baseLessContextWrapperFallsBackToTheNoOp() {
        // The shell root wrapper has no base (no ActivityThread attach); the
        // documented no-op Context.startActivity must absorb the call.
        ContextWrapper wrapper = new ContextWrapper(null);
        wrapper.startActivity(new Intent(Intent.ACTION_SEND));
    }

    /** A Context that records the intents it is asked to launch. */
    private static final class RecordingContext extends Context {

        private final List<Intent> started = new ArrayList<>();

        @Override
        public void startActivity(Intent arg0) {
            started.add(arg0);
        }

        @Override
        public void startActivity(Intent arg0, Bundle arg1) {
            started.add(arg0);
        }
    }
}
