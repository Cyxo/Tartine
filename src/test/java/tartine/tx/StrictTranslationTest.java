package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.guest.SandboxDenied;

/**
 * Strict-mode regression pin: translating the fixture corpus must degrade
 * exactly the methods documented here. A new entry means a translation
 * regression (or a new deliberate sandbox denial); a missing one means a
 * known gap was fixed and the baseline should shrink.
 */
final class StrictTranslationTest {
    /** Fixture demos for intentionally denied host/framework surfaces. */
    private static final Set<String> EXPECTED_SANDBOX_DENIALS = Set.of(
            "Ltest/Hello;->applicationDemo()Ljava/lang/Object;",
            "Ltest/Hello;->blockedExec()V",
            "Ltest/Hello;->fwCast()I",
            "Ltest/Hello;->fwGhost()V",
            "Ltest/Hello;->fwInit()V",
            "Ltest/Hello;->intentDemo()Ljava/lang/Object;",
            "Ltest/Hello;->intentExtrasDemo()Ljava/lang/Object;",
            "Ltest/Hello;->missing()V",
            "Ltest/Hello;->retainedDemo()Ljava/lang/Object;",
            "Ltest/Hello;->runtimeExecDemo()Ljava/lang/Object;",
            "Ltest/Hello;->runtimeExitDemo()V",
            "Ltest/Hello;->runtimeHaltDemo()V",
            "Ltest/Hello;->systemSetPropertyDemo()Ljava/lang/Object;");

    /**
     * Fixture-only shapes real d8 never emits and the JVM verifier cannot
     * accept: a {@code new-instance} consumed by a virtual call without any
     * {@code <init>}, and a second {@code <init>} on an already-initialized
     * instance. They exist to pin the interpreter-era demos.
     */
    private static final Set<String> FIXTURE_ONLY_GAPS = Set.of(
            "Ltest/Hello;->builderOptsDemo()Ljava/lang/Object;",
            "Ltest/Hello;->directionDemo()Ljava/lang/Object;",
            "Ltest/Hello;->handlerDemo()I",
            "Ltest/Hello;->lineBreakDemo()Ljava/lang/Object;");

    /**
     * Native methods are stubbed (no host JNI library), and strict mode
     * reports every one it stubbed. {@code NativeHolder} is a class outside
     * {@code Hello}, so it appears only in whole-corpus audits.
     */
    private static final Set<String> NATIVE_STUB_GAPS = Set.of(
            "Ltest/NativeHolder;->nativeProbe()I");

    /** Every method strict mode degrades across the whole fixture corpus. */
    private static final Set<String> CORPUS_GAPS = Stream
            .concat(FIXTURE_ONLY_GAPS.stream(), NATIVE_STUB_GAPS.stream())
            .collect(Collectors.toUnmodifiableSet());

    /** Fixture classes that deliberately extend an absent host class. */
    private static final Set<String> EXPECTED_CLASS_DENIALS = Set.of(
            "Ltest/Orphan;", "Ltest/Sub2;");

    @TempDir
    Path temp;

    @BeforeEach
    @AfterEach
    void reset() {
        TxTranslator.resetStrictGaps();
    }

    @Test
    void fixtureCorpusDegradesOnlyTheKnownMethods() throws Exception {
        Context context = fixture();
        TxTranslator.setStrictGaps(true);

        Set<String> denials = new TreeSet<>();
        Set<String> translatorGaps = new TreeSet<>();
        Set<String> classDenials = new TreeSet<>();
        for (Dex dex : context.dex.dexes()) {
            for (DexClass cls : dex.classes()) {
                translate(context, cls, denials, translatorGaps, classDenials);
            }
        }

        assertEquals(EXPECTED_SANDBOX_DENIALS, denials);
        assertEquals(CORPUS_GAPS, translatorGaps);
        assertEquals(EXPECTED_CLASS_DENIALS, classDenials);
    }

    @Test
    void strictAuditClassifiesGapsAndRestoresTheFlag() throws Exception {
        Context context = fixture();
        TxTranslator.setStrictGaps(true);

        StrictAudit.Result all = StrictAudit.run(
                context.dex, context.loader, null);
        assertTrue(TxTranslator.strictGaps());
        assertEquals(context.dex.classCount(), all.classes());
        assertEquals(context.dex.classCount(), all.audited());
        assertFalse(all.clean());
        assertEquals(EXPECTED_CLASS_DENIALS.size(), all.classDenials());
        assertEquals(EXPECTED_SANDBOX_DENIALS.size(),
                all.sandboxDenials().values().stream()
                        .mapToInt(Integer::intValue).sum());
        Set<String> gapSignatures = new TreeSet<>();
        for (TxTranslator.TxGap.Degradation degradation
                : all.translatorGaps()) {
            gapSignatures.add(degradation.signature());
        }
        assertEquals(CORPUS_GAPS, gapSignatures);

        StrictAudit.Result filtered = StrictAudit.run(
                context.dex, context.loader, "Ltest/Orphan");
        assertEquals(1, filtered.audited());
        assertEquals(1, filtered.classDenials());
        assertTrue(filtered.clean());
    }

    @Test
    void strictAggregateNamesEveryDegradedMethod() throws Exception {
        Context context = fixture();
        DexClass hello = context.dex.findClass("Ltest/Hello;");

        // Default mode keeps the live-and-degrade behavior.
        TxTranslator.translate(hello, context.loader.fieldSynths(),
                context.loader.guestInterfaces(), context.loader.dexLookup(),
                context.parent, context.loader.resolver());

        TxTranslator.setStrictGaps(true);
        TxTranslator.TxGap gap = assertThrows(TxTranslator.TxGap.class,
                () -> TxTranslator.translate(hello,
                        context.loader.fieldSynths(),
                        context.loader.guestInterfaces(),
                        context.loader.dexLookup(), context.parent,
                        context.loader.resolver()));

        int expected = EXPECTED_SANDBOX_DENIALS.size()
                + FIXTURE_ONLY_GAPS.size();
        assertEquals(expected, gap.degradations().size());
        assertTrue(gap.getMessage().startsWith(
                "strict translation: " + expected
                        + " degraded method(s) in Ltest/Hello;:"),
                gap.getMessage());
        for (TxTranslator.TxGap.Degradation degradation
                : gap.degradations()) {
            assertTrue(gap.getMessage().contains(
                    degradation.signature() + ": " + degradation.reason()),
                    degradation.signature());
        }
    }

    private Context fixture() throws Exception {
        Path dexFile = temp.resolve("strict-fixture.dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        ClassLoader parent = StrictTranslationTest.class.getClassLoader();
        return new Context(dex, new TranslatedLoader(parent, dex), parent);
    }

    private static void translate(Context context, DexClass cls,
            Set<String> denials, Set<String> translatorGaps,
            Set<String> classDenials) {
        try {
            TxTranslator.translate(cls, context.loader.fieldSynths(),
                    context.loader.guestInterfaces(),
                    context.loader.dexLookup(), context.parent,
                    context.loader.resolver());
        } catch (TxTranslator.TxGap gap) {
            assertFalse(gap.degradations().isEmpty(),
                    () -> "strict gap without details: " + gap.getMessage());
            for (TxTranslator.TxGap.Degradation degradation
                    : gap.degradations()) {
                if (degradation.reason().startsWith("sandbox denied: ")) {
                    denials.add(degradation.signature());
                } else {
                    translatorGaps.add(degradation.signature());
                }
            }
        } catch (SandboxDenied denied) {
            classDenials.add(cls.type);
        }
    }

    /** Fixture dex plus the loader exposing translation-time seams. */
    private record Context(DexSet dex, TranslatedLoader loader,
            ClassLoader parent) {
    }
}
