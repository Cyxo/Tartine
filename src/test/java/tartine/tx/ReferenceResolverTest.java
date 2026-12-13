package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexMethod;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.dex.Insn;

/** Guest/host reference resolution and the up-front unresolved census. */
final class ReferenceResolverTest {
    private static TranslatedLoader loader;

    @BeforeAll
    static void loadFixture() throws Exception {
        Path dexFile = Files.createTempFile("refs-fixture", ".dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        loader = new TranslatedLoader(ReferenceResolverTest.class.getClassLoader(), dex);
    }

    private static ReferenceResolver resolver() {
        return loader.resolver();
    }

    @Test
    void resolvesFieldsToTheirDeclaringClass() {
        assertEquals(FixtureDex.COUNTER, resolver().fieldDeclaring(
                new Insn.FieldRef(FixtureDex.COUNTER, "count", "I")));
        // No dex class declares this field: it lives on the synthesized owner.
        assertEquals(FixtureDex.HELLO, resolver().fieldDeclaring(
                new Insn.FieldRef(FixtureDex.HELLO, "counter", "I")));
        // Guest subclass, field declared by a host ancestor.
        assertEquals("Landroid/view/ViewGroup;", resolver().fieldDeclaring(
                new Insn.FieldRef(FixtureDex.VG, "mGroupFlags", "I")));
        assertTrue(resolver().hasField(
                new Insn.FieldRef("Landroid/view/ViewGroup$LayoutParams;", "width", "I")));
        assertFalse(resolver().hasField(
                new Insn.FieldRef(FixtureDex.HELLO, "nope", "I")));
    }

    @Test
    void detectsGuestAndHostInterfaces() {
        assertTrue(resolver().isInterface("Lkotlin/jvm/functions/Function0;"));
        assertTrue(resolver().isInterface("Ljava/util/List;"));
        assertFalse(resolver().isInterface(FixtureDex.HELLO));
        assertFalse(resolver().isInterface("Landroid/view/ViewGroup;"));
        assertFalse(resolver().isInterface("[Ljava/lang/Object;"));
    }

    @Test
    void resolvesMethodsAcrossGuestAndHostHierarchies() {
        assertTrue(resolver().hasMethod(new Insn.MethodRef(FixtureDex.SUB, "who",
                List.of(), "Ljava/lang/String;")));
        assertTrue(resolver().hasMethod(new Insn.MethodRef("Landroid/view/View;",
                "setLayoutParams", List.of("Landroid/view/ViewGroup$LayoutParams;"), "V")));
        assertTrue(resolver().hasMethod(new Insn.MethodRef("Ljava/lang/invoke/MethodHandle;",
                "invokeExact", List.of("I", "J"), "J")));
        assertTrue(resolver().hasMethod(new Insn.MethodRef("[Ljava/lang/Object;",
                "clone", List.of(), "Ljava/lang/Object;")));
        assertFalse(resolver().hasMethod(new Insn.MethodRef(FixtureDex.FW_GHOST,
                "<init>", List.of(), "V")));
        assertFalse(resolver().hasMethod(new Insn.MethodRef(FixtureDex.HELLO,
                "nope", List.of(), "V")));
    }

    @Test
    void samePackageProtectedMembersDoNotNarrowTheReceiver() {
        String base = "Lexample/widgets/Base;";
        String samePackageSub = "Lexample/widgets/Sub;";
        String otherPackageSub = "Lexample/other/Sub;";
        DexMethod protectedMethod = new DexMethod("touch", List.of(), "V",
                TxTranslator.ACC_PROTECTED, base, true, 1, List.of(), List.of());
        DexClass.DexField protectedField = new DexClass.DexField("value", "I",
                TxTranslator.ACC_PROTECTED, null);
        Map<String, DexClass> types = Map.of(
                base, new DexClass(base, TxTranslator.ACC_PUBLIC,
                        "Ljava/lang/Object;", List.of(), List.of(protectedMethod),
                        List.of(protectedField)),
                samePackageSub, new DexClass(samePackageSub,
                        TxTranslator.ACC_PUBLIC, base, List.of(), List.of(), List.of()),
                otherPackageSub, new DexClass(otherPackageSub,
                        TxTranslator.ACC_PUBLIC, base, List.of(), List.of(), List.of()));
        ReferenceResolver resolver = new ReferenceResolver(types::get, Map.of(),
                Set.of(), getClass().getClassLoader());
        Insn.MethodRef method = new Insn.MethodRef(base, "touch", List.of(), "V");
        Insn.FieldRef field = new Insn.FieldRef(base, "value", "I");

        // Same-loader package access needs no subclass-only receiver cast.
        // ConstraintWidgetContainer calls protected ConstraintWidget methods
        // on ordinary child widgets, so narrowing would throw ClassCastException.
        assertFalse(resolver.protectedSuperMethod(samePackageSub, method));
        assertFalse(resolver.protectedSuperField(samePackageSub, field));
        // A different package keeps the JVMS protected-receiver restriction.
        assertTrue(resolver.protectedSuperMethod(otherPackageSub, method));
        assertTrue(resolver.protectedSuperField(otherPackageSub, field));
    }

    @Test
    void censusNamesMissingFixtureReferences() {
        List<ReferenceResolver.Problem> problems = loader.referenceProblems();
        String text = problems.toString();
        assertTrue(text.contains("Lfw/Base;"), text);
        assertTrue(text.contains("Lfw/Ghost;"), text);
        assertTrue(text.contains("Lfw/Sub;"), text);
        // Resolvable guest/host references stay out of the census.
        assertFalse(text.contains("Ltest/Counter;->count:I"), text);
        assertFalse(text.contains("Ltest/Sub;->who()Ljava/lang/String;"), text);
        assertFalse(text.contains("Landroid/view/View;->setLayoutParams"), text);
    }
}
