package tartine.guest;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import org.objectweb.asm.Type;
import tartine.tx.SandboxPolicy;
import tartine.tx.TranslatedLoader;

/**
 * Guest-side reflection bridge.
 *
 * <p>The translator routes reflection lookups and member access here instead
 * of denying them outright. A member is visible when its <em>declaring
 * class</em> is either a guest class loaded by the {@link TranslatedLoader}
 * or a framework class from the shell's {@code android.*} API. Real host
 * classes ({@code java.*}, the shell itself) stay outside the guest universe.
 * Member access ({@code invoke}, {@code newInstance}, field get/set) refuses
 * a host member with a named {@link SandboxDenied}, and the check runs again
 * there because a {@code Method} object can outlive the lookup that produced
 * it.
 *
 * <p>Receiver classes are checked for the declared-member lookups
 * ({@code getDeclared*}, {@code newInstance}) because those enumerate the
 * receiver's own members. The plural public lookups ({@code getMethods},
 * {@code getFields}, {@code getClasses}) filter host-declared results, and
 * the inheritance-aware singular lookups ({@code getMethod}, {@code getField})
 * answer Java's "not found" ({@code NoSuchMethodException}/
 * {@code NoSuchFieldException}) instead of leaking a host member.
 *
 * <p>{@code setAccessible} stays guest-only: apps may call the framework's
 * public API reflectively (kotlinx-coroutines probes
 * {@code Handler.createAsync}), but private framework state keeps its
 * AOSP access checks.
 */
public final class GuestReflect {
    private GuestReflect() {
    }

    private static boolean isGuest(Class<?> type) {
        return type != null && type.getClassLoader() instanceof TranslatedLoader;
    }

    /**
     * The framework module's {@code android.*} classes are the guest's
     * Android API, not host internals. Reflection may look them up and call
     * their public methods (kotlinx-coroutines probes the API-28
     * {@code Handler.createAsync} factory this way); private framework state
     * still needs {@code setAccessible}, which stays guest-only.
     */
    private static boolean isFramework(Class<?> type) {
        return type != null && !isGuest(type)
                && type.getName().startsWith("android.");
    }

    /** Guest-visible classes: the app's own and the framework's API. */
    private static boolean isVisible(Class<?> type) {
        return isGuest(type) || isFramework(type);
    }

    /**
     * Host allocation primitive serialization frameworks resolve by name
     * ({@code sun.misc.Unsafe}). Only the singleton field and
     * {@code allocateInstance(Class)} are guest-visible; every other member
     * keeps its host denial, and the allocation target must be a guest or
     * framework class so the primitive cannot manufacture host internals.
     */
    private static final String UNSAFE_CLASS = "sun.misc.Unsafe";
    private static final String UNSAFE_SINGLETON = "theUnsafe";
    private static final String UNSAFE_ALLOCATE = "allocateInstance";

    private static boolean isUnsafe(Class<?> type) {
        return type != null && type.getName().equals(UNSAFE_CLASS);
    }

    private static boolean isUnsafeSingleton(Field field) {
        return field.getName().equals(UNSAFE_SINGLETON)
                && isUnsafe(field.getDeclaringClass());
    }

    private static boolean isUnsafeAllocate(Method method) {
        if (!method.getName().equals(UNSAFE_ALLOCATE)
                || !isUnsafe(method.getDeclaringClass())) {
            return false;
        }
        Class<?>[] parameters = method.getParameterTypes();
        return parameters.length == 1 && parameters[0] == Class.class;
    }

    private static boolean isUnsafeMember(Member member) {
        if (member instanceof Field field) {
            return isUnsafeSingleton(field);
        }
        return member instanceof Method method && isUnsafeAllocate(method);
    }

    /**
     * JDK metadata the Android API also answers: {@code Class.isRecord} and
     * {@code Class.getRecordComponents} (Gson's ReflectionHelper probes them
     * to detect record support). Only these two members are exposed on
     * {@code java.lang.Class}; every other member keeps its host denial, so
     * {@code Class.forName}/{@code getClassLoader} cannot become a back door.
     */
    private static final Set<String> CLASS_METADATA_METHODS =
            Set.of("isRecord", "getRecordComponents");

    /** RecordComponent accessors a record model reader needs. */
    private static final Set<String> RECORD_COMPONENT_METHODS = Set.of(
            "getName", "getType", "getGenericType", "getAccessor",
            "getAnnotations", "getDeclaredAnnotations", "getAnnotation",
            "isAnnotationPresent");

    private static boolean isMetadataClass(Class<?> type) {
        return type == Class.class
                || (type != null && type.getName().equals(
                        "java.lang.reflect.RecordComponent"));
    }

    private static boolean isJdkMetadataMember(Member member) {
        Class<?> declaring = member.getDeclaringClass();
        if (declaring == Class.class) {
            return CLASS_METADATA_METHODS.contains(member.getName());
        }
        return declaring != null && declaring.getName().equals(
                "java.lang.reflect.RecordComponent")
                && RECORD_COMPONENT_METHODS.contains(member.getName());
    }

    /** Visibility of one member: guest/framework API, JDK metadata, Unsafe. */
    private static boolean isMemberVisible(Member member) {
        return isVisible(member.getDeclaringClass())
                || isJdkMetadataMember(member)
                || isUnsafeMember(member);
    }

    private static void requireGuestClass(Class<?> type, String operation) {
        if (!isGuest(type)) {
            throw new SandboxDenied(operation + " on host class "
                    + (type == null ? "null" : type.getName())
                    + " is not available");
        }
    }

    /** Lookup receiver for the reflective class queries. */
    private static void requireLookupClass(Class<?> type, String operation) {
        if (!isVisible(type) && !isMetadataClass(type) && !isUnsafe(type)) {
            throw new SandboxDenied(operation + " on host class "
                    + (type == null ? "null" : type.getName())
                    + " is not available");
        }
    }

    /** Member check for invocation: guest, framework, JDK metadata, Unsafe. */
    private static void requireInvocableMember(Member member, String operation) {
        if (isMemberVisible(member)) {
            return;
        }
        // Serialization libraries (Simple XML, Gson) instantiate JDK value
        // types reflectively. A constructor is allowed exactly when the
        // equivalent NEW + invokespecial would be: the sandbox's own member
        // table decides, so file-backed streams and process builders stay
        // unreachable.
        if (member instanceof Constructor<?> constructor
                && hostConstructorDenial(constructor) == null) {
            return;
        }
        Class<?> declaring = member.getDeclaringClass();
        throw new SandboxDenied(operation + " on host member "
                + declaring.getName() + "." + member.getName()
                + " is not available");
    }

    /**
     * Denial for one host constructor, or {@code null} when guest code may
     * instantiate it. Guest, framework and metadata classes are always fine;
     * every other class defers to {@link SandboxPolicy}.
     */
    private static String hostConstructorDenial(Constructor<?> constructor) {
        Class<?> declaring = constructor.getDeclaringClass();
        if (isVisible(declaring) || isMetadataClass(declaring)) {
            return null;
        }
        return SandboxPolicy.hostMemberDenial(
                declaring.getName().replace('.', '/'), "<init>",
                Type.getConstructorDescriptor(constructor), true);
    }

    /**
     * Unsafe.allocateInstance may only manufacture guest/framework objects;
     * host internals stay out of reach even though the primitive itself is
     * the only host member exposed.
     */
    private static void requireUnsafeAllocationTarget(Object[] args) {
        if (args == null || args.length != 1
                || !(args[0] instanceof Class<?> target) || !isVisible(target)) {
            throw new SandboxDenied("Method.invoke on " + UNSAFE_CLASS
                    + ".allocateInstance is limited to guest classes");
        }
    }

    /** Field writes on the exposed Unsafe singleton stay denied. */
    private static void requireWritableMember(Field field, String operation) {
        if (isUnsafeMember(field)) {
            throw new SandboxDenied(operation + " on host member "
                    + UNSAFE_CLASS + "." + field.getName()
                    + " is not available");
        }
        requireInvocableMember(field, operation);
    }

    private static void requireGuestAccessible(AccessibleObject object,
            String operation) {
        if (object instanceof Member member) {
            requireInvocableMember(member, operation);
            return;
        }
        throw new SandboxDenied(operation
                + " on host reflection object is not available");
    }

    // ------------------------------------------------------------------
    // Class lookups
    // ------------------------------------------------------------------

    /** Declared-method lookup restricted to guest-visible members. */
    public static Method getDeclaredMethod(Class<?> type, String name,
            Class<?>... parameterTypes) throws NoSuchMethodException {
        requireLookupClass(type, "Class.getDeclaredMethod");
        Method method = type.getDeclaredMethod(name, parameterTypes);
        if (!isMemberVisible(method)) {
            throw new NoSuchMethodException("host method "
                    + method.getDeclaringClass().getName() + "." + name
                    + " is not visible to guest reflection");
        }
        return method;
    }

    /** Declared methods with host-only members filtered out. */
    public static Method[] getDeclaredMethods(Class<?> type) {
        requireLookupClass(type, "Class.getDeclaredMethods");
        return Arrays.stream(type.getDeclaredMethods())
                .filter(GuestReflect::isMemberVisible)
                .toArray(Method[]::new);
    }

    /** Declared-field lookup, including the narrow Unsafe singleton. */
    public static Field getDeclaredField(Class<?> type, String name)
            throws NoSuchFieldException {
        requireLookupClass(type, "Class.getDeclaredField");
        if (isUnsafe(type) && !name.equals(UNSAFE_SINGLETON)) {
            throw new NoSuchFieldException(UNSAFE_CLASS + "." + name
                    + " is not visible to guest reflection");
        }
        return type.getDeclaredField(name);
    }

    /** Declared fields visible to the guest. */
    public static Field[] getDeclaredFields(Class<?> type) {
        requireLookupClass(type, "Class.getDeclaredFields");
        Field[] fields = type.getDeclaredFields();
        if (isUnsafe(type)) {
            return Arrays.stream(fields)
                    .filter(GuestReflect::isUnsafeSingleton)
                    .toArray(Field[]::new);
        }
        return fields;
    }

    /**
     * Constructor lookup. Guest and framework classes expose their own
     * constructors; a host class exposes the constructors its own bytecode
     * could invoke, and reports "no such constructor" for the rest so
     * libraries keep their documented fallback paths.
     */
    public static Constructor<?> getDeclaredConstructor(Class<?> type,
            Class<?>... parameterTypes) throws NoSuchMethodException {
        if (isUnsafe(type)) {
            throw new NoSuchMethodException(UNSAFE_CLASS
                    + " has no guest-visible constructor");
        }
        if (type == null) {
            throw new NoSuchMethodException("null has no visible constructor");
        }
        if (isVisible(type) || isMetadataClass(type)) {
            return type.getDeclaredConstructor(parameterTypes);
        }
        Constructor<?> constructor =
                type.getDeclaredConstructor(parameterTypes);
        String denial = hostConstructorDenial(constructor);
        if (denial != null) {
            throw new NoSuchMethodException("host constructor "
                    + type.getName() + ": " + denial);
        }
        return constructor;
    }

    /** Constructor list, filtered to the constructors guest code may call. */
    public static Constructor<?>[] getDeclaredConstructors(Class<?> type) {
        if (isUnsafe(type) || type == null) {
            return new Constructor<?>[0];
        }
        if (isVisible(type) || isMetadataClass(type)) {
            return type.getDeclaredConstructors();
        }
        return Arrays.stream(type.getDeclaredConstructors())
                .filter(constructor -> hostConstructorDenial(constructor) == null)
                .toArray(Constructor<?>[]::new);
    }

    public static Class<?>[] getDeclaredClasses(Class<?> type) {
        requireLookupClass(type, "Class.getDeclaredClasses");
        return type.getDeclaredClasses();
    }

    /** Reflective lookup restricted to guest-visible methods. */
    public static Method getMethod(Class<?> type, String name,
            Class<?>... parameterTypes) throws NoSuchMethodException {
        requireLookupClass(type, "Class.getMethod");
        Method method = type.getMethod(name, parameterTypes);
        // Host members are outside the guest universe, so the
        // inheritance-aware lookup behaves like Java's "not found" rather
        // than leaking a host Method that invoke would refuse anyway.
        if (!isMemberVisible(method)) {
            throw new NoSuchMethodException("host method "
                    + method.getDeclaringClass().getName() + "." + name
                    + " is not visible to guest reflection");
        }
        return method;
    }

    /** Guest-visible public methods; host members are filtered out. */
    public static Method[] getMethods(Class<?> type) {
        requireLookupClass(type, "Class.getMethods");
        return Arrays.stream(type.getMethods())
                .filter(GuestReflect::isMemberVisible)
                .toArray(Method[]::new);
    }

    /** Reflective field lookup restricted to guest-visible fields. */
    public static Field getField(Class<?> type, String name)
            throws NoSuchFieldException {
        requireLookupClass(type, "Class.getField");
        Field field = type.getField(name);
        if (!isVisible(field.getDeclaringClass())
                && !isUnsafeMember(field)) {
            throw new NoSuchFieldException("host field "
                    + field.getDeclaringClass().getName() + "." + name
                    + " is not visible to guest reflection");
        }
        return field;
    }

    /** Guest-visible public fields; host members are filtered out. */
    public static Field[] getFields(Class<?> type) {
        requireLookupClass(type, "Class.getFields");
        return Arrays.stream(type.getFields())
                .filter(field -> isVisible(field.getDeclaringClass())
                        || isUnsafeMember(field))
                .toArray(Field[]::new);
    }

    /** Public-constructor lookup restricted to guest-visible classes. */
    public static Constructor<?> getConstructor(Class<?> type,
            Class<?>... parameterTypes) throws NoSuchMethodException {
        requireLookupClass(type, "Class.getConstructor");
        if (isUnsafe(type)) {
            throw new NoSuchMethodException(UNSAFE_CLASS
                    + " has no guest-visible constructor");
        }
        return type.getConstructor(parameterTypes);
    }

    /** Public constructors visible to the guest. */
    public static Constructor<?>[] getConstructors(Class<?> type) {
        requireLookupClass(type, "Class.getConstructors");
        if (isUnsafe(type)) {
            return new Constructor<?>[0];
        }
        return type.getConstructors();
    }

    /** Guest-visible member classes. */
    public static Class<?>[] getClasses(Class<?> type) {
        requireLookupClass(type, "Class.getClasses");
        return Arrays.stream(type.getClasses())
                .filter(GuestReflect::isVisible)
                .toArray(Class<?>[]::new);
    }

    /**
     * Enclosing-class query. Translated classes carry no
     * {@code EnclosingMethod} attribute, so guest classes answer null exactly
     * as a top-level class does; Kotlin reflection only needs the absence to
     * be an answer, not a denial.
     */
    public static Class<?> getEnclosingClass(Class<?> type) {
        requireLookupClass(type, "Class.getEnclosingClass");
        return type.getEnclosingClass();
    }

    /** Enclosing-constructor query; see {@link #getEnclosingClass}. */
    public static Constructor<?> getEnclosingConstructor(Class<?> type) {
        requireLookupClass(type, "Class.getEnclosingConstructor");
        return type.getEnclosingConstructor();
    }

    /** Enclosing-method query; see {@link #getEnclosingClass}. */
    public static Method getEnclosingMethod(Class<?> type) {
        requireLookupClass(type, "Class.getEnclosingMethod");
        return type.getEnclosingMethod();
    }

    /**
     * Guest classloader query. The host loader is wrapped in
     * {@link GuestClassLoader} so the value is assignable where translated
     * signatures expect a {@code ClassLoader}, but resource and parent
     * lookups stay guest-safe.
     */
    public static GuestClassLoader getClassLoader(Class<?> type) {
        requireGuestClass(type, "Class.getClassLoader");
        if (!(type.getClassLoader() instanceof TranslatedLoader loader)) {
            throw new SandboxDenied("Class.getClassLoader on host class "
                    + type.getName() + " is not available");
        }
        return new GuestClassLoader(loader);
    }

    /**
     * {@code Class.newInstance}: guest classes instantiate directly; a host
     * class instantiates through its no-arg constructor when the sandbox
     * would allow the equivalent {@code new} instruction.
     */
    @SuppressWarnings("deprecation") // Class.newInstance is the DEX surface
    public static Object newInstance(Class<?> type)
            throws InstantiationException, IllegalAccessException,
            InvocationTargetException {
        if (type == null) {
            throw new NullPointerException("type");
        }
        if (isGuest(type)) {
            return type.newInstance();
        }
        final Constructor<?> constructor;
        try {
            constructor = getDeclaredConstructor(type);
        } catch (NoSuchMethodException e) {
            InstantiationException failure = new InstantiationException(
                    type.getName() + ": " + e.getMessage());
            failure.initCause(e);
            throw failure;
        }
        return newInstance(constructor);
    }

    /** Reflection entry for {@code Constructor.newInstance}. */
    public static Object newInstance(Constructor<?> constructor, Object... args)
            throws InstantiationException, IllegalAccessException,
            InvocationTargetException {
        if (constructor == null) {
            throw new NullPointerException("constructor");
        }
        requireInvocableMember(constructor, "Constructor.newInstance");
        return constructor.newInstance(args);
    }

    // ------------------------------------------------------------------
    // Member access
    // ------------------------------------------------------------------

    /** Reflection entry for {@code Method.invoke}; host members are denied. */
    public static Object invoke(Method method, Object receiver, Object... args)
            throws IllegalAccessException, InvocationTargetException {
        if (method == null) {
            throw new NullPointerException("method");
        }
        if (isUnsafeAllocate(method)) {
            requireUnsafeAllocationTarget(args);
        }
        requireInvocableMember(method, "Method.invoke");
        return method.invoke(receiver, args);
    }

    public static Object get(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.get");
        return field.get(receiver);
    }

    public static boolean getBoolean(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getBoolean");
        return field.getBoolean(receiver);
    }

    public static byte getByte(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getByte");
        return field.getByte(receiver);
    }

    public static char getChar(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getChar");
        return field.getChar(receiver);
    }

    public static short getShort(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getShort");
        return field.getShort(receiver);
    }

    public static int getInt(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getInt");
        return field.getInt(receiver);
    }

    public static long getLong(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getLong");
        return field.getLong(receiver);
    }

    public static float getFloat(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getFloat");
        return field.getFloat(receiver);
    }

    public static double getDouble(Field field, Object receiver)
            throws IllegalAccessException {
        requireInvocableMember(field, "Field.getDouble");
        return field.getDouble(receiver);
    }

    public static void set(Field field, Object receiver, Object value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.set");
        field.set(receiver, value);
    }

    public static void setBoolean(Field field, Object receiver, boolean value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setBoolean");
        field.setBoolean(receiver, value);
    }

    public static void setByte(Field field, Object receiver, byte value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setByte");
        field.setByte(receiver, value);
    }

    public static void setChar(Field field, Object receiver, char value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setChar");
        field.setChar(receiver, value);
    }

    public static void setShort(Field field, Object receiver, short value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setShort");
        field.setShort(receiver, value);
    }

    public static void setInt(Field field, Object receiver, int value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setInt");
        field.setInt(receiver, value);
    }

    public static void setLong(Field field, Object receiver, long value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setLong");
        field.setLong(receiver, value);
    }

    public static void setFloat(Field field, Object receiver, float value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setFloat");
        field.setFloat(receiver, value);
    }

    public static void setDouble(Field field, Object receiver, double value)
            throws IllegalAccessException {
        requireWritableMember(field, "Field.setDouble");
        field.setDouble(receiver, value);
    }

    /**
     * {@code AccessibleObject.setAccessible}: guest members keep the AOSP
     * behavior, and a public constructor of a public class may additionally
     * be marked accessible when guest code could instantiate it anyway.
     */
    public static void setAccessible(AccessibleObject object, boolean flag) {
        // Simple XML and Gson mark even a public constructor accessible
        // before instantiating it. That cannot widen the guest's reach: the
        // member is public, its class is public, and the constructor itself
        // already passed the sandbox's own member table. Private host state
        // (fields, methods, non-public constructors) keeps its denial.
        if (object instanceof Constructor<?> constructor
                && Modifier.isPublic(constructor.getModifiers())
                && Modifier.isPublic(
                        constructor.getDeclaringClass().getModifiers())
                && hostConstructorDenial(constructor) == null) {
            constructor.setAccessible(flag);
            return;
        }
        requireGuestAccessible(object, "setAccessible");
        object.setAccessible(flag);
    }

    /**
     * AOSP {@code AccessibleObject.setAccessible(AccessibleObject[],
     * boolean)}: the static bulk form Gson uses to open a whole field array.
     * Each member goes through the single-member bridge, so a host member
     * still fails with the same named denial.
     */
    public static void setAccessible(AccessibleObject[] array, boolean flag) {
        if (array == null) {
            throw new NullPointerException("array == null");
        }
        for (AccessibleObject object : array) {
            if (object == null) {
                throw new NullPointerException("array element == null");
            }
            setAccessible(object, flag);
        }
    }

    public static boolean trySetAccessible(AccessibleObject object) {
        requireGuestAccessible(object, "trySetAccessible");
        return object.trySetAccessible();
    }
}
