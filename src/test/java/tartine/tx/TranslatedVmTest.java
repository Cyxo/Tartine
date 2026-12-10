package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Paint;
import android.os.SystemClock;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.fw.PermissionManager;
import tartine.gfx.GfxBackend;
import tartine.gfx.skija.SkijaBackend;
import tartine.guest.SandboxDenied;
import tartine.runtime.Vfs;

/**
 * Translator suite: the shared fixture dex runs as translated JVM bytecode
 * (classfile v49) through {@link TranslatedLoader}, invoking the launcher
 * class's static demos reflectively. This replaces the former interpreter
 * {@code VmTest} (see {@code git log}): expectations are real-JVM results,
 * not interpreter builtins.
 *
 * <p>Demos that only exercised interpreter seams are not repeated here:
 * the framework index ({@code fw.*} placeholders), {@code VmObject} field
 * mirrors, the VFS File bridge, role-faked dispatch (a class declared as
 * Object yet interface-called as Map/Comparator), protected-member access
 * from an unrelated synthetic class, AndroidX/Kotlin classes the fixture
 * does not carry, and reflection over the interpreter's single universe.
 * Real APK code compiles its supertypes and bundled libraries, so the
 * translator sees those the same way the device does.
 */
final class TranslatedVmTest {
    @TempDir
    Path temp;

    private TranslatedLoader loader;
    private String home;

    @BeforeAll
    static void installBackend() {
        // Text measurement (StaticLayout/desired width) resolves the seam.
        GfxBackend.install(new SkijaBackend());
    }

    @AfterAll
    static void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @BeforeEach
    void loadFixture() throws Exception {
        // File demos must stay inside the test temp root, never the user's
        // real Tartine home.
        home = System.getProperty("tartine.home");
        System.setProperty("tartine.home", temp.toString());
        PermissionManager.reset();
        Vfs.resetCard();
        Path dexFile = temp.resolve("fixture.dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        loader = new TranslatedLoader(getClass().getClassLoader(), dex);
    }

    @AfterEach
    void restoreHome() {
        PermissionManager.reset();
        if (home == null) {
            System.clearProperty("tartine.home");
        } else {
            System.setProperty("tartine.home", home);
        }
        Vfs.resetCard();
    }

    // ------------------------------------------------------------------
    // Harness
    // ------------------------------------------------------------------

    private Object call(String name) throws Exception {
        return call(name, new Object[0]);
    }

    private Object call(String name, Object... input) throws Exception {
        Class<?> hello = loader.loadClass("test.Hello");
        Class<?>[] sig = new Class<?>[input.length];
        for (int i = 0; i < input.length; i++) {
            sig[i] = prim(input[i].getClass());
        }
        Method m = hello.getDeclaredMethod(name, sig);
        m.setAccessible(true);
        try {
            return m.invoke(null, input);
        } catch (InvocationTargetException x) {
            // The guest's own exception surfaces; reflection wraps it.
            Throwable c = x.getCause();
            if (c instanceof Exception) {
                throw (Exception) c;
            }
            if (c instanceof Error) {
                throw (Error) c;
            }
            throw new RuntimeException(c);
        }
    }

    /** Reflection on translated methods wants primitive descriptors. */
    private static Class<?> prim(Class<?> boxed) {
        if (boxed == Integer.class) {
            return int.class;
        }
        if (boxed == Long.class) {
            return long.class;
        }
        if (boxed == Float.class) {
            return float.class;
        }
        if (boxed == Double.class) {
            return double.class;
        }
        if (boxed == Byte.class) {
            return byte.class;
        }
        if (boxed == Short.class) {
            return short.class;
        }
        if (boxed == Boolean.class) {
            return boolean.class;
        }
        if (boxed == Character.class) {
            return char.class;
        }
        return boxed;
    }

    private static int length(Object array) {
        return Array.getLength(array);
    }

    private static Object element(Object array, int index) {
        return Array.get(array, index);
    }

    /** The sandbox's named denial: a translation gap or a runtime bridge. */
    private void assertSandboxDenied(String demo) throws Exception {
        RuntimeException denied = assertThrows(RuntimeException.class,
                () -> call(demo), demo);
        assertTrue(denied instanceof UnsupportedOperationException
                || denied instanceof SandboxDenied,
                demo + ": " + denied);
        String message = denied.getMessage();
        assertTrue(message != null
                && (message.contains("sandbox denied")
                    || message.contains("is not available")),
                demo + ": " + message);
    }

    // ------------------------------------------------------------------
    // Arithmetic, control flow, stack shapes
    // ------------------------------------------------------------------

    @Test
    void arithmeticAndControlFlow() throws Exception {
        assertEquals(5, (int) (Integer) call("make"));
        assertEquals(24, (int) (Integer) call("sum"));
        assertEquals(5, (int) (Integer) call("len"));
        assertEquals(9, (int) (Integer) call("nops"));
        assertEquals(-1, (int) (Integer) call("cmpTiny"));
        assertEquals(42, (int) (Integer) call("boot"));
        assertEquals(100L, (long) (Long) call("longArith"));
        assertEquals(5.5f, (float) (Float) call("floatArith"));
        assertEquals(3.5, (double) (Double) call("doubleArith"));
        assertEquals(0x3F800000, (int) (Integer) call("high16Demo"));
        assertEquals(0x3FF0000000000000L, (long) (Long) call("wideHigh16Demo"));
        assertEquals(2, (int) (Integer) call("fillDemo"));
        assertEquals(0x3F800000, (int) (Integer) call("fillFloatDemo"));
        // The store opcode follows the array ELEMENT: kindOf collapses char
        // to INT, and iastore on a char[] (okio's hex table) fails
        // verification — the element-specific castore is what loads.
        assertEquals(51, (int) (Integer) call("fillCharDemo"));
        // fill-array-data reloads its array operand per element, so a branch
        // that skips the fill joins the fill's fallthrough at the same stack
        // height (Realm's checkFilesDirAvailable).
        assertEquals(7, (int) (Integer) call("fillMergeDemo", -1));
        assertEquals(7, (int) (Integer) call("fillMergeDemo", 1));
        // A new-instance whose ctor arg is computed by an intervening call
        // keeps NEW on the stack until <init> (never in a local), so the
        // class verifies and the built value is correct.
        assertEquals("abc", call("deferredNewDemo", "abc"));
        // ConstraintSet.getDebugName's frame merge: the array register is
        // reused for the returned String inside a try whose handler rejoins
        // the loop, so AALOAD reads a slot the JVM merged to Object. The
        // tracked-descriptor CHECKCAST keeps the class loadable and the
        // loop running.
        assertEquals("counter", (String) call("mergedAgetDemo", "c"));
        assertEquals("UNKNOWN", (String) call("mergedAgetDemo", "zz"));
        // A mixed int/float slot whose Integer box holds const/high16 float
        // bits: the float demand must reinterpret them after the join.
        assertEquals(-2.0f, (float) (Float) call("mixedBitsDemo"));
        // A unified slot whose const/4 zero sits outside a loop: the header
        // clears the zero fact but the linear kind stays INT, so the float
        // demand must read the null entry value as 0.0f (ViewUtils.
        // getParentAbsoluteElevation).
        assertEquals(3.0f, (float) (Float) call("mixedLoopFloatDemo"));
        // A forward branch into a loop header carries the pre-loop const/4
        // #0 of the accumulator; the header merge must not resurrect that
        // zero fact after the loop-body store kill (qun.<clinit>).
        assertEquals(3, (int) (Integer) call("loopZeroKillDemo"));
        // A loop whose switch-dispatched arms live past the back-edge goto:
        // the reachability-based loop-body scan must still kill the entry
        // zero fact for the mixed accumulator the far arm writes, or the
        // post-loop read folds to 0 instead of 7 (Lottie's parser).
        assertEquals(7, (int) (Integer) call("switchPastBackEdgeDemo"));
        // A pure-reference accumulator written by a far loop arm must load its
        // value instead of folding the stale entry zero to null (Lottie's
        // stroke color parser).
        assertEquals("ok", (String) call("loopRefPastBackEdgeDemo"));
        // A protected superclass method invoked on a base-typed receiver:
        // the receiver cast must narrow to the accessing class, not to the
        // ref's owner (Compose's View.setMeasuredDimension on this).
        assertEquals(42, (int) (Integer) call("protectedSuperMethodDemo"));
        // A narrow (short) demand on a mixed int/String slot dispatches the
        // int box and narrows, instead of being a named gap.
        assertEquals(7, (int) (Integer) call("mixedShortDemo"));
        // An invoke-direct whose receiver the CFG merge widened to Object
        // must be narrowed back to the declaring class.
        assertEquals(42, (int) (Integer) call("privateReceiverDemo"));
        // A class with a private static native method must define cleanly
        // (ACC_NATIVE, never ACC_ABSTRACT + private + static).
        assertEquals(1, (int) (Integer) call("nativeClassLoads"));
        assertEquals(7, (int) (Integer) call("zeroCheckDemo"));
        assertEquals(7, (int) (Integer) call("nullCheckDemo"));
        // A loop-carried {int,ref} register read by if-eqz with a stale
        // linear int kind: the reference must test true, not unbox.
        assertEquals(7, (int) (Integer) call("mixedZeroDemo"));
        assertEquals(7, (int) (Integer) call("switchDemo"));
        assertEquals(99, (int) (Integer) call("switchDefaultDemo"));
        assertEquals(8, (int) (Integer) call("arrayCopy"));
        assertEquals(7, (int) (Integer) call("mathMax"));
        assertEquals(7, (int) (Integer) call("stringOps"));
        assertEquals(42, (int) (Integer) call("hostFillDemo"));
    }

    @Test
    void invokesAndArguments() throws Exception {
        assertEquals(42, (int) (Integer) call("twice", 21));
        assertEquals(7, (int) (Integer) call("id", 7));
        assertEquals("hi", (String) call("greet"));
        assertEquals("a1", (String) call("sb"));
        assertEquals("desk", (String) call("throwCatch"));
        assertEquals(42, (int) (Integer) call("intBox"));
        assertEquals("true", (String) call("boolStr"));
        assertEquals("A", (String) call("charStr"));
        assertEquals("ababab", (String) call("repeatDemo"));
        assertEquals(1, (int) (Integer) call("emptyDemo"));
        assertEquals(4.0, (double) (Double) call("strictSqrt"));
        assertEquals("a", (String) call("cloneDemo"));
        assertEquals("a", (String) call("copyDemo"));
    }

    @Test
    void arraysAndClasses() throws Exception {
        assertEquals(7, (int) (Integer) call("safely"));
        assertNull(call("nullCast"));
        assertEquals(1, (int) (Integer) call("castOk"));
        assertEquals(1, (int) (Integer) call("clazzIsInstance"));
        assertEquals("test.Counter", (String) call("constClass"));
        assertEquals("test.Counter", (String) call("getClassDemo"));
        assertEquals("java.lang.String", (String) call("getClassHostDemo"));
        assertEquals(1, (int) (Integer) call("covarOk"));
        assertEquals(1, (int) (Integer) call("appendableCast"));
        assertEquals(3, (int) (Integer) call("enumValuesDemo"));
        assertEquals(1, (int) (Integer) call("ordinalDemo"));
        assertSandboxDenied("annoDemo"); // Object.getMethod is host-declared
    }

    @Test
    void guestExceptionsSurface() throws Exception {
        assertThrows(ClassCastException.class, () -> call("castFail"));
        assertThrows(ClassCastException.class, () -> call("covarPrim"));
        assertThrows(ClassCastException.class, () -> call("badCast"));
        assertThrows(NullPointerException.class, () -> call("nullRecv"));
    }

    @Test
    void collectionsAndUpdaters() throws Exception {
        assertEquals(42, (int) (Integer) call("mapDemo"));
        assertEquals(42, (int) (Integer) call("linkedMapDemo"));
        assertEquals(8, (int) (Integer) call("listDemo"));
        assertEquals(1, (int) (Integer) call("setDemo"));
        assertEquals(5, (int) (Integer) call("iterDemo"));
        assertEquals("k", (String) call("entryDemo"));
        assertFalse((boolean) (Boolean) call("iterableDemo"));
        assertEquals(5, (int) (Integer) call("intUpdaterDemo"));
        // casDemo returns Z; reflection faithfully yields Boolean.
        assertTrue((boolean) (Boolean) call("casDemo"));
    }

    @Test
    void clocksThreadsAndStatics() throws Exception {
        assertTrue(call("threadDemo") instanceof String);
        assertEquals(60_000_000_000L, (long) (Long) call("nanosDemo"));
        assertTrue((long) (Long) call("sysClock") >= 0L);
        // GuestRuntime answers the harmless queries; host stacks stay denied.
        assertTrue((long) (Long) call("runtimeDemo") > 0L);
        assertTrue((int) (Integer) call("cpuDemo") > 0);
        assertNull(call("propDemo"));
        assertSandboxDenied("runtimeExecDemo");
        assertSandboxDenied("runtimeExitDemo");
        assertSandboxDenied("runtimeHaltDemo");
        assertSandboxDenied("systemSetPropertyDemo");
        // Stack inspection is allowed (ADR-0012: linkage compatibility, not
        // confidentiality); the host frames answer with a nonempty trace.
        assertTrue((int) (Integer) call("stackDemo") > 0);
    }

    @Test
    void networkChecksTheInternetGrant() throws Exception {
        // The translated DNS call reaches the real guest facade. Omitting
        // INTERNET fails before lookup with the IOException shape Android
        // apps already handle; declaring the normal permission grants it at
        // install time and localhost resolves without an external network.
        PermissionManager.configure("test.Hello", List.of(), 36, null);
        IOException denied = assertThrows(IOException.class,
                () -> call("netDemo"));
        assertTrue(denied.getMessage().contains("android.permission.INTERNET"),
                denied.getMessage());

        PermissionManager.configure("test.Hello",
                List.of("android.permission.INTERNET"), 36, null);
        assertTrue(call("netDemo") instanceof InetAddress);
    }

    @Test
    void sandboxFileBridgeAndForName() throws Exception {
        // new File("/sdcard/Hello.txt").getAbsolutePath(): guest spelling.
        assertEquals("/sdcard/Hello.txt", (String) call("fileDemo"));
        // /proc is unmapped: exists() answers false, never a host path.
        assertEquals(0, (int) (Integer) call("fileDenyDemo"));
        // mkdirs under the card succeeds once, then reports already-present.
        assertEquals(1, (int) (Integer) call("fileMkdirDemo"));
        assertEquals(0, (int) (Integer) call("fileMkdirDemo"));
        assertTrue(Files.isDirectory(
                temp.resolve("sdcard").resolve("TartineProbeDir")));
        // FileOutputStream/FileInputStream open the Vfs-mapped host path:
        // the demo writes 7 and reads it back through the stream facade.
        assertEquals(7, (int) (Integer) call("fileStreamDemo"));
        assertArrayEquals(new byte[] {7}, Files.readAllBytes(
                temp.resolve("data").resolve("com.example").resolve("files")
                        .resolve("s.bin")));
        // Class.forName("java.lang.ProcessBuilder") is denied at the loader.
        assertEquals(0, (int) (Integer) call("forNameDenied"));
    }

    @Test
    void weakReferencesAndTypefaces() throws Exception {
        assertEquals("x", (String) call("weakGet"));
        assertNull(call("weakClear"));

        Object first = call("typefaceDemo");
        Object second = call("typefaceDemo");
        assertNotNull(first);
        assertSame(first, second);

        Object ltr = call("heuristicDemo");
        assertSame(ltr, call("heuristicDemo"));
        assertSame(TextDirectionHeuristics.LTR, ltr);
        assertNull(call("boringDemo"));
    }

    // ------------------------------------------------------------------
    // Framework behavior through real framework classes
    // ------------------------------------------------------------------

    @Test
    void frameworkEnumsAndColors() throws Exception {
        assertEquals(0, (int) (Integer) call("vis"));
        assertEquals("RED", (String) call("colorName"));
        assertEquals(-1, (int) (Integer) call("colorCmp"));
        assertEquals(0x0102, (int) (Integer) call("colorDemo"));
        assertEquals(0xFF010203, (int) (Integer) call("argbDemo"));
        assertEquals(0xFF010203, (int) (Integer) call("parseDemo"));
        // Paint.Style ordinals follow AOSP: FILL=0, STROKE=1.
        assertEquals(1, (int) (Integer) call("styleDemo"));
        assertEquals(1, (int) (Integer) call("styleRoundDemo"));
        assertEquals(7, (int) (Integer) call("paintDemo"));
        assertEquals(2.0f, (float) (Float) call("strokeDemo"));
        int flags = (int) (Integer) call("textPaintDemo");
        assertTrue((flags & Paint.ANTI_ALIAS_FLAG) != 0);
    }

    @Test
    void paintTextStateRoundTrips() throws Exception {
        Object result = call("paintTextDemo");
        assertTrue(result instanceof Paint);
        Paint paint = (Paint) result;
        assertEquals(Paint.HINTING_ON, paint.getHinting());
        assertEquals(7.5f, paint.getTextSize(), 0.0f);
        assertNull(paint.getTypeface());
        assertNull(paint.getShader());
        assertEquals(2.0f, paint.getTextScaleX(), 0.0f);
    }

    @Test
    void sdkLevelIsApi36() throws Exception {
        assertEquals(36, (int) (Integer) call("sdk"));
        // Framework classes are lookup-visible and their members invocable
        // (the kotlinx-coroutines widening): the reflective SDK_INT read
        // reports the modeled API too.
        assertEquals(36, (int) (Integer) call("sdkIntDemo"));
    }

    @Test
    void activityAndWindowBasics() throws Exception {
        assertNotNull(call("activityWindow"));
        assertNotNull(call("windowDemo"));
        assertNotNull(call("choreoDemo"));
        assertNotNull(call("vtoDemo"));
        assertFalse((boolean) (Boolean) call("windowFocusDemo"));
        assertFalse((boolean) (Boolean) call("hwDemo"));
        assertFalse((boolean) (Boolean) call("touchModeDemo"));
        assertNull(call("captureDemo"));
    }

    @Test
    void viewBasics() throws Exception {
        assertEquals(8, (int) (Integer) call("viewVis"));
        assertEquals(30, (int) (Integer) call("viewLp"));
        assertEquals(-1, (int) (Integer) call("lpDemo"));
        assertNotNull(call("viewConfigDemo"));
        assertNotNull(call("viewCtx"));
        assertFalse((boolean) (Boolean) call("attachedDemo"));
        assertFalse((boolean) (Boolean) call("attachLinkDemo"));
        assertNull(call("parentDemo"));
        assertEquals(0, (int) (Integer) call("childRemoveDemo"));
        assertEquals(-1, (int) (Integer) call("idDemo"));
        assertEquals(0, (int) (Integer) call("layoutDirDemo"));
        assertNull(call("missFind"));
        assertNull(call("tagMiss"));
    }

    /**
     * A translated guest View subclass is a real JVM subclass, so a
     * framework mirror body that invokes a View hook must land on the guest
     * override. The three arms are the dispatch entry points the input path
     * uses: hover, touch, and non-hover generic motion (wheel).
     */
    @Test
    void guestViewOverridesAreReachableFromFrameworkDispatch() throws Exception {
        ViewGroup parent = newGuestViewGroup();
        View child = newGuestViewGroup();
        child.layout(0, 0, 10, 10);
        parent.addView(child);
        long now = SystemClock.uptimeMillis();

        MotionEvent hover = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_HOVER_MOVE, 5f, 5f, 0);
        hover.setSource(InputDevice.SOURCE_MOUSE);
        try {
            assertTrue(parent.dispatchGenericMotionEvent(hover),
                    "guest onHoverEvent must be reachable through the hover chain");
        } finally {
            hover.recycle();
        }

        MotionEvent down = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, 5f, 5f, 0);
        down.setSource(InputDevice.SOURCE_MOUSE);
        try {
            assertTrue(parent.dispatchTouchEvent(down),
                    "guest onTouchEvent must be reachable through the touch chain");
        } finally {
            down.recycle();
        }

        MotionEvent scroll = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_SCROLL, 5f, 5f, 0);
        scroll.setSource(InputDevice.SOURCE_MOUSE);
        try {
            assertTrue(parent.dispatchGenericMotionEvent(scroll),
                    "guest onGenericMotionEvent must be reachable through the scroll chain");
        } finally {
            scroll.recycle();
        }
    }

    /** Instantiates the fixture's dex-defined ViewGroup subclass. */
    private ViewGroup newGuestViewGroup() throws Exception {
        return (ViewGroup) loader.loadClass("test.Vg")
                .getDeclaredConstructor().newInstance();
    }

    @Test
    void viewCallbacksReturnObjects() throws Exception {
        for (String demo : new String[] {
                "attachDemo", "childAddDemo", "drawDemo", "focusableDemo",
                "willNotDrawDemo", "forceDarkDemo", "translationDemo",
                "dragDemo", "importantDemo", "a11yDelegateDemo",
                "parentLinkDemo", "vtoLayoutDemo", "vtoScrollDemo",
                "configCopyDemo", "themeDemo"}) {
            assertNotNull(call(demo), demo);
        }
    }

    @Test
    void servicesAndContext() throws Exception {
        assertNotNull(call("appCtxDemo"));
        assertNotNull(call("ctxDemo"));
        assertNotNull(call("resolverDemo"));
        assertNotNull(call("resolverObsDemo"));
        assertNotNull(call("contentObserverDemo"));
        assertNotNull(call("clipboardDemo"));
        assertNotNull(call("autofillDemo"));
        assertNotNull(call("autofillCbDemo"));
        assertNotNull(call("sysServiceDemo"));
        assertNotNull(call("compCbDemo"));
        assertNotNull(call("resDemo"));
        assertTrue((boolean) (Boolean) call("a11yDemo"));
        assertFalse((boolean) (Boolean) call("a11yEnabledDemo"));
        assertEquals(0, (int) (Integer) call("a11yImportantDemo"));
        assertNull(call("viewHandlerDemo"));
        assertNull(call("detachedHandlerDemo"));
    }

    @Test
    void settingsBundlesAndMetrics() throws Exception {
        assertEquals(7.5f, (float) (Float) call("settingsFloatDemo"));
        assertNotNull(call("settingsUriDemo"));
        assertEquals("v", (String) call("bundleDemo"));
        assertEquals(711, (int) (Integer) call("bundleIntDemo"));
        assertEquals(12, (int) (Integer) call("localeDemo"));
        assertEquals(1.0f, (float) (Float) call("metricsDemo"));
        assertEquals(1.0f, (float) (Float) call("configDemo"));
        assertEquals(0x400001E0, (int) (Integer) call("specDemo"));
    }

    @Test
    void textLayoutRunsOnTheBackend() throws Exception {
        assertNotNull(call("buildLayoutDemo"));
        assertNotNull(call("obtainDemo"));
        assertTrue((float) (Float) call("desiredSpanDemo") > 0.0f);
        assertTrue((float) (Float) call("desiredDemo") > 0.0f);

        Object layout = call("layoutGetDemo");
        assertEquals(18, length(layout));
        assertEquals("hello world test", element(layout, 13));
        assertTrue(element(layout, 14) instanceof TextPaint);
        // The 30px layout width wraps the 16-character string at 8px text
        // into several lines, so line 1 is a real line and its baseline lies
        // inside it. By construction baseline = lineTop(2) - descent and
        // ascent = lineTop(1) - baseline.
        assertTrue((int) (Integer) element(layout, 0) > 1);
        int top = (int) (Integer) element(layout, 5);
        int bottom = (int) (Integer) element(layout, 6);
        int baseline = (int) (Integer) element(layout, 15);
        int lineAscent = (int) (Integer) element(layout, 16);
        int lineDescent = (int) (Integer) element(layout, 17);
        assertEquals(bottom - lineDescent, baseline);
        assertEquals(top - baseline, lineAscent);
        assertTrue(baseline > top && baseline < bottom);
    }

    @Test
    void reflection() throws Exception {
        // Framework classes are lookup-visible and their members invocable
        // (Handler.createAsync is the kotlinx-coroutines Dispatchers.Main
        // lookup); the demo also reflectively invokes Looper.getMainLooper.
        Method createAsync = (Method) call("reflectDemo");
        assertEquals("createAsync", createAsync.getName());
        assertSame(android.os.Handler.class, createAsync.getDeclaringClass());
        assertSandboxDenied("reflectMissDemo");
        assertEquals("base", (String) call("reflectPubDemo"));
        // A host method inherited by a guest class reads as "not found"
        // (NoSuchMethodException), not a sandbox denial.
        assertEquals(2, (int) (Integer) call("reflectInheritDemo"));
        // One-argument Class.forName is caller-injected and resolves guest
        // classes through the sandboxed loader.
        assertNotNull(call("ctorDemo"));
    }

    @Test
    void serviceLookupFindsNoProviders() throws Exception {
        assertFalse((boolean) (Boolean) call("serviceDemo"));
        assertFalse((boolean) (Boolean) call("traceDemo"));
        // Class.getClassLoader is wrapped; loadClass still goes through the
        // guest loader and its sandbox.
        assertNotNull(call("loaderDemo"));
        assertEquals("test.Counter", (String) call("loadClassDemo"));
    }

    // Keep the field helper honest: some framework state is package-private.
    @Test
    void translatedClassesHaveTheGuestName() throws Exception {
        Class<?> hello = loader.loadClass("test.Hello");
        assertEquals("test.Hello", hello.getName());
        assertEquals(loader, hello.getClassLoader());
    }
}
