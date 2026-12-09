package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.android.tools.smali.dexlib2.AccessFlags;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction23x;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter;
import com.android.tools.smali.dexlib2.writer.builder.BuilderField;
import com.android.tools.smali.dexlib2.writer.builder.BuilderMethod;
import com.android.tools.smali.dexlib2.writer.builder.DexBuilder;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;

/** Large straight-line factories must not inherit a runtime box dispatch at
 * every numeric read; that expansion can exceed the JVM's 64-KiB code limit. */
final class LargeMethodTranslationTest {
    private static final String OWNER = "Ltest/LargeFactory;";
    private static final int REPETITIONS = 1400;

    @TempDir
    Path temp;

    @Test
    void mixedRegistersStayCompactWithoutControlFlow() throws Exception {
        Path dexFile = temp.resolve("large-factory.dex");
        writeDex(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        TranslatedLoader loader = new TranslatedLoader(
                LargeMethodTranslationTest.class.getClassLoader(), dex);

        Class<?> factory = loader.loadClass("test.LargeFactory");
        assertEquals(REPETITIONS,
                factory.getMethod("large").invoke(null));
        assertEquals(0.0f, factory.getMethod("zeroFloat").invoke(null));
    }

    private static void writeDex(Path dexFile) throws Exception {
        DexBuilder builder = new DexBuilder(Opcodes.getDefault());
        MutableMethodImplementation body = new MutableMethodImplementation(2);
        body.addInstruction(new BuilderInstruction11n(Opcode.CONST_4, 0, 0));
        for (int i = 0; i < REPETITIONS; i++) {
            // Reuse v1 for a reference and then an integer. A joined control
            // flow needs a runtime box-family dispatch; this straight-line
            // flow knows the integer store is the only possible input.
            body.addInstruction(new BuilderInstruction21c(
                    Opcode.CONST_STRING, 1, builder.internStringReference("reset")));
            body.addInstruction(new BuilderInstruction11n(Opcode.CONST_4, 1, 1));
            body.addInstruction(new BuilderInstruction23x(Opcode.ADD_INT, 0, 0, 1));
        }
        body.addInstruction(new BuilderInstruction11x(Opcode.RETURN, 0));
        final BuilderMethod large = builder.internMethod(OWNER, "large",
                Collections.<ImmutableMethodParameter>emptyList(), "I",
                AccessFlags.PUBLIC.getValue() | AccessFlags.STATIC.getValue(),
                Collections.emptySet(), Collections.emptySet(), body);
        MutableMethodImplementation zeroBody = new MutableMethodImplementation(1);
        zeroBody.addInstruction(new BuilderInstruction21c(
                Opcode.CONST_STRING, 0, builder.internStringReference("reset")));
        zeroBody.addInstruction(new BuilderInstruction11n(Opcode.CONST_4, 0, 0));
        zeroBody.addInstruction(new BuilderInstruction11x(Opcode.RETURN, 0));
        BuilderMethod zeroFloat = builder.internMethod(OWNER, "zeroFloat",
                Collections.<ImmutableMethodParameter>emptyList(), "F",
                AccessFlags.PUBLIC.getValue() | AccessFlags.STATIC.getValue(),
                Collections.emptySet(), Collections.emptySet(), zeroBody);
        builder.internClassDef(OWNER, AccessFlags.PUBLIC.getValue(),
                "Ljava/lang/Object;", Collections.<String>emptyList(),
                "LargeFactory.java", Collections.emptySet(),
                Collections.<BuilderField>emptyList(), List.of(large, zeroFloat));
        builder.writeTo(new FileDataStore(dexFile.toFile()));
    }
}
