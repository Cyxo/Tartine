package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.android.tools.smali.dexlib2.AccessFlags;
import com.android.tools.smali.dexlib2.AnnotationVisibility;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction23x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.immutable.ImmutableAnnotation;
import com.android.tools.smali.dexlib2.immutable.ImmutableAnnotationElement;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableAnnotationEncodedValue;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableArrayEncodedValue;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableEnumEncodedValue;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableIntEncodedValue;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableStringEncodedValue;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableTypeEncodedValue;
import com.android.tools.smali.dexlib2.writer.builder.BuilderField;
import com.android.tools.smali.dexlib2.writer.builder.BuilderMethod;
import com.android.tools.smali.dexlib2.writer.builder.DexBuilder;
import java.lang.annotation.Annotation;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;

/**
 * Runtime annotations and dynamic proxies through the translator: Retrofit
 * reads HTTP verbs off guest interface methods and hands the call to a guest
 * InvocationHandler, and Gson reads field names and defaults. The fixture is
 * a small Retrofit-shaped world written as real dex bytes.
 */
final class AnnotationProxyTest {

    private static final String MARKER = "Ltest/Marker;";
    private static final String ANNOTATED = "Ltest/Annotated;";
    private static final String API = "Ltest/Api;";
    private static final String HANDLER = "Ltest/Handler;";
    private static final String USER = "Ltest/ApiUser;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String STRING = "Ljava/lang/String;";
    private static final String INVOCATION_HANDLER =
            "Ljava/lang/reflect/InvocationHandler;";

    @TempDir
    Path temp;

    private TranslatedLoader loader;

    @BeforeEach
    void loadFixture() throws Exception {
        Path dexFile = temp.resolve("annotations.dex");
        writeDex(dexFile);
        loader = new TranslatedLoader(getClass().getClassLoader(),
                DexSet.of(Dex.load(dexFile.toFile())));
    }

    @Test
    void classAnnotationsCarryEveryValueKind() throws Exception {
        Class<?> annotated = loader.loadGuestClass("test.Annotated");
        Class<?> marker = loader.loadGuestClass("test.Marker");
        Object annotation = annotation(annotated, marker);
        assertNotNull(annotation, "class annotation must be runtime-visible");

        assertEquals("class", marker.getMethod("value").invoke(annotation));
        assertEquals(1, marker.getMethod("count").invoke(annotation));
        assertArrayEquals(new String[] {"a", "b"},
                (String[]) marker.getMethod("names").invoke(annotation));
        assertEquals(DayOfWeek.FRIDAY,
                marker.getMethod("kind").invoke(annotation));
        assertEquals(String.class, marker.getMethod("type").invoke(annotation));
    }

    @Test
    void fieldMethodAndParameterAnnotationsAndDefaults() throws Exception {
        Class<?> annotated = loader.loadGuestClass("test.Annotated");
        Class<?> marker = loader.loadGuestClass("test.Marker");

        Object field = annotation(annotated.getField("f"), marker);
        assertNotNull(field);
        assertEquals("field", marker.getMethod("value").invoke(field));
        // Unset elements answer the declared AnnotationDefault, not null.
        assertEquals(7, marker.getMethod("count").invoke(field));
        assertArrayEquals(new String[0],
                (String[]) marker.getMethod("names").invoke(field));

        Object method = annotation(annotated.getMethod("m", String.class),
                marker);
        assertNotNull(method);
        assertEquals("method", marker.getMethod("value").invoke(method));

        Annotation[][] parameters = annotated.getMethod("m", String.class)
                .getParameterAnnotations();
        assertEquals(1, parameters.length);
        assertEquals(1, parameters[0].length);
        Object parameter = parameters[0][0];
        assertEquals("param",
                marker.getMethod("value").invoke(parameter));
    }

    @Test
    void dynamicProxyDispatchesToTheGuestHandler() throws Exception {
        Class<?> user = loader.loadGuestClass("test.ApiUser");
        Object proxy = user.getMethod("make").invoke(null);

        assertNotNull(proxy);
        assertTrue(java.lang.reflect.Proxy.isProxyClass(proxy.getClass()));
        assertTrue(loader.loadGuestClass("test.Api").isInstance(proxy));
        assertEquals("guest", proxy.getClass().getMethod("call").invoke(proxy));
    }

    /** The annotation of {@code type} on {@code element}, or null. */
    @SuppressWarnings("unchecked")
    private static Object annotation(
            java.lang.reflect.AnnotatedElement element, Class<?> type) {
        return element.getAnnotation((Class) type);
    }

    /** Writes the annotation/interface/handler fixture as real dex bytes. */
    private static void writeDex(Path dexFile) throws Exception {
        DexBuilder builder = new DexBuilder(Opcodes.getDefault());
        BuilderMethod annotatedInit = builder.internMethod(
                ANNOTATED, "<init>", Collections.<ImmutableMethodParameter>emptyList(),
                "V", AccessFlags.PUBLIC.getValue()
                        | AccessFlags.CONSTRUCTOR.getValue(),
                Collections.emptySet(), Collections.emptySet(),
                initBody(builder, OBJECT));

        writeMarker(builder);
        writeAnnotated(builder, annotatedInit);
        writeApi(builder);
        writeHandler(builder);
        writeApiUser(builder);
        builder.writeTo(new com.android.tools.smali.dexlib2.writer.io.FileDataStore(
                dexFile.toFile()));
    }

    private static MutableMethodImplementation initBody(DexBuilder builder,
            String superclass) {
        MutableMethodImplementation impl = new MutableMethodImplementation(1);
        impl.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_DIRECT, 1,
                0, 0, 0, 0, 0, builder.internMethodReference(
                        new ImmutableMethodReference(superclass, "<init>",
                                Collections.<String>emptyList(), "V"))));
        impl.addInstruction(new BuilderInstruction10x(Opcode.RETURN_VOID));
        return impl;
    }

    /** {@code @interface Marker} with a DEX AnnotationDefault carrier. */
    private static void writeMarker(DexBuilder builder) {
        int flags = AccessFlags.PUBLIC.getValue() | AccessFlags.INTERFACE.getValue()
                | AccessFlags.ABSTRACT.getValue() | AccessFlags.ANNOTATION.getValue();
        BuilderMethod value = abstractMethod(builder, MARKER, "value", STRING);
        BuilderMethod count = abstractMethod(builder, MARKER, "count", "I");
        BuilderMethod names = abstractMethod(builder, MARKER, "names",
                "[Ljava/lang/String;");
        BuilderMethod kind = abstractMethod(builder, MARKER, "kind",
                "Ljava/time/DayOfWeek;");
        BuilderMethod type = abstractMethod(builder, MARKER, "type",
                "Ljava/lang/Class;");

        ImmutableAnnotationEncodedValue defaults =
                new ImmutableAnnotationEncodedValue(MARKER, List.of(
                        new ImmutableAnnotationElement("value",
                                new ImmutableStringEncodedValue("default")),
                        new ImmutableAnnotationElement("count",
                                new ImmutableIntEncodedValue(7)),
                        new ImmutableAnnotationElement("names",
                                new ImmutableArrayEncodedValue(List.of()))));
        ImmutableAnnotation carrier = new ImmutableAnnotation(
                AnnotationVisibility.SYSTEM,
                "Ldalvik/annotation/AnnotationDefault;",
                List.of(new ImmutableAnnotationElement("value", defaults)));
        ImmutableAnnotation retention = new ImmutableAnnotation(
                AnnotationVisibility.RUNTIME, "Ljava/lang/annotation/Retention;",
                List.of(new ImmutableAnnotationElement("value",
                        new ImmutableEnumEncodedValue(new ImmutableFieldReference(
                                "Ljava/lang/annotation/RetentionPolicy;", "RUNTIME",
                                "Ljava/lang/annotation/RetentionPolicy;")))));
        builder.internClassDef(MARKER, flags, OBJECT,
                List.of("Ljava/lang/annotation/Annotation;"),
                "Marker.java", Set.of(carrier, retention), List.of(),
                List.of(value, count, names, kind, type));
    }

    private static BuilderMethod abstractMethod(DexBuilder builder,
            String owner, String name, String returnType) {
        return builder.internMethod(owner, name,
                Collections.<ImmutableMethodParameter>emptyList(), returnType,
                AccessFlags.PUBLIC.getValue() | AccessFlags.ABSTRACT.getValue(),
                Collections.emptySet(), Collections.emptySet(), null);
    }

    private static ImmutableAnnotation marker(String value) {
        return new ImmutableAnnotation(AnnotationVisibility.RUNTIME, MARKER,
                List.of(new ImmutableAnnotationElement("value",
                        new ImmutableStringEncodedValue(value))));
    }

    private static void writeAnnotated(DexBuilder builder,
            BuilderMethod annotatedInit) {
        ImmutableAnnotation classAnnotation = new ImmutableAnnotation(
                AnnotationVisibility.RUNTIME, MARKER, List.of(
                        new ImmutableAnnotationElement("value",
                                new ImmutableStringEncodedValue("class")),
                        new ImmutableAnnotationElement("count",
                                new ImmutableIntEncodedValue(1)),
                        new ImmutableAnnotationElement("names",
                                new ImmutableArrayEncodedValue(List.of(
                                        new ImmutableStringEncodedValue("a"),
                                        new ImmutableStringEncodedValue("b")))),
                        new ImmutableAnnotationElement("kind",
                                new ImmutableEnumEncodedValue(
                                        new ImmutableFieldReference(
                                                "Ljava/time/DayOfWeek;", "FRIDAY",
                                                "Ljava/time/DayOfWeek;"))),
                        new ImmutableAnnotationElement("type",
                                new ImmutableTypeEncodedValue(STRING))));

        BuilderField field = builder.internField(ANNOTATED, "f", STRING,
                AccessFlags.PUBLIC.getValue(), null, Set.of(marker("field")),
                Collections.emptySet());
        ImmutableMethodParameter parameter = new ImmutableMethodParameter(
                STRING, Set.of(marker("param")), "text");
        MutableMethodImplementation body = new MutableMethodImplementation(2);
        body.addInstruction(new BuilderInstruction10x(Opcode.RETURN_VOID));
        BuilderMethod method = builder.internMethod(ANNOTATED, "m",
                List.of(parameter), "V", AccessFlags.PUBLIC.getValue(),
                Set.of(marker("method")), Collections.emptySet(), body);

        builder.internClassDef(ANNOTATED, AccessFlags.PUBLIC.getValue(), OBJECT,
                List.of(), "Annotated.java", Set.of(classAnnotation),
                List.of(field), List.of(annotatedInit, method));
    }

    private static void writeApi(DexBuilder builder) {
        BuilderMethod call = builder.internMethod(API, "call",
                Collections.<ImmutableMethodParameter>emptyList(), STRING,
                AccessFlags.PUBLIC.getValue() | AccessFlags.ABSTRACT.getValue(),
                Set.of(marker("api")), Collections.emptySet(), null);
        builder.internClassDef(API,
                AccessFlags.PUBLIC.getValue() | AccessFlags.INTERFACE.getValue()
                        | AccessFlags.ABSTRACT.getValue(),
                OBJECT, List.of(), "Api.java", Collections.emptySet(),
                List.of(), List.of(call));
    }

    private static void writeHandler(DexBuilder builder) {
        MutableMethodImplementation init = new MutableMethodImplementation(1);
        init.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_DIRECT, 1,
                0, 0, 0, 0, 0, builder.internMethodReference(
                        new ImmutableMethodReference(OBJECT, "<init>",
                                Collections.<String>emptyList(), "V"))));
        init.addInstruction(new BuilderInstruction10x(Opcode.RETURN_VOID));
        BuilderMethod handlerInit = builder.internMethod(HANDLER, "<init>",
                Collections.<ImmutableMethodParameter>emptyList(), "V",
                AccessFlags.PUBLIC.getValue() | AccessFlags.CONSTRUCTOR.getValue(),
                Collections.emptySet(), Collections.emptySet(), init);

        MutableMethodImplementation invoke = new MutableMethodImplementation(5);
        invoke.addInstruction(new BuilderInstruction21c(Opcode.CONST_STRING, 0,
                builder.internStringReference("guest")));
        invoke.addInstruction(new BuilderInstruction11x(Opcode.RETURN_OBJECT, 0));
        BuilderMethod invokeMethod = builder.internMethod(HANDLER, "invoke",
                List.of(new ImmutableMethodParameter(OBJECT,
                                Collections.emptySet(), "proxy"),
                        new ImmutableMethodParameter("Ljava/lang/reflect/Method;",
                                Collections.emptySet(), "method"),
                        new ImmutableMethodParameter("[Ljava/lang/Object;",
                                Collections.emptySet(), "args")),
                OBJECT, AccessFlags.PUBLIC.getValue(), Collections.emptySet(),
                Collections.emptySet(), invoke);

        builder.internClassDef(HANDLER, AccessFlags.PUBLIC.getValue(), OBJECT,
                List.of(INVOCATION_HANDLER), "Handler.java",
                Collections.emptySet(), List.of(),
                List.of(handlerInit, invokeMethod));
    }

    /** {@code Proxy.newProxyInstance} over the guest interface and handler. */
    private static void writeApiUser(DexBuilder builder) {
        MutableMethodImplementation make = new MutableMethodImplementation(4);
        make.addInstruction(new BuilderInstruction21c(Opcode.NEW_INSTANCE, 0,
                builder.internTypeReference(HANDLER)));
        make.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_DIRECT, 1,
                0, 0, 0, 0, 0, builder.internMethodReference(
                        new ImmutableMethodReference(HANDLER, "<init>",
                                Collections.<String>emptyList(), "V"))));
        make.addInstruction(new BuilderInstruction21c(Opcode.CONST_CLASS, 1,
                builder.internTypeReference(API)));
        make.addInstruction(new BuilderInstruction11n(Opcode.CONST_4, 2, 1));
        make.addInstruction(new BuilderInstruction22c(Opcode.NEW_ARRAY, 2, 2,
                builder.internTypeReference("[Ljava/lang/Class;")));
        make.addInstruction(new BuilderInstruction11n(Opcode.CONST_4, 3, 0));
        make.addInstruction(new BuilderInstruction23x(Opcode.APUT_OBJECT, 1, 2, 3));
        make.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 1,
                1, 0, 0, 0, 0, builder.internMethodReference(
                        new ImmutableMethodReference("Ljava/lang/Class;",
                                "getClassLoader", Collections.<String>emptyList(),
                                "Ljava/lang/ClassLoader;"))));
        make.addInstruction(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 1));
        make.addInstruction(new BuilderInstruction35c(Opcode.INVOKE_STATIC, 3,
                1, 2, 0, 0, 0, builder.internMethodReference(
                        new ImmutableMethodReference("Ljava/lang/reflect/Proxy;",
                                "newProxyInstance",
                                List.of("Ljava/lang/ClassLoader;", "[Ljava/lang/Class;",
                                        INVOCATION_HANDLER),
                                OBJECT))));
        make.addInstruction(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0));
        make.addInstruction(new BuilderInstruction11x(Opcode.RETURN_OBJECT, 0));
        BuilderMethod makeMethod = builder.internMethod(USER, "make",
                Collections.<ImmutableMethodParameter>emptyList(), OBJECT,
                AccessFlags.PUBLIC.getValue() | AccessFlags.STATIC.getValue(),
                Collections.emptySet(), Collections.emptySet(), make);
        builder.internClassDef(USER, AccessFlags.PUBLIC.getValue(), OBJECT,
                List.of(), "ApiUser.java", Collections.emptySet(), List.of(),
                List.of(makeMethod));
    }
}
