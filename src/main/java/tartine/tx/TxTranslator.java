package tartine.tx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import tartine.dex.DexClass;
import tartine.dex.DexMethod;
import tartine.dex.Insn;
import tartine.guest.SandboxDenied;

/**
 * Translates DEX classes to JVM bytecode, one class at a time.
 *
 * <p>Classfile version 52 (Java 8) with {@code COMPUTE_MAXS |
 * COMPUTE_FRAMES}: ASM derives the StackMapTable from the emitted shapes and
 * the JVM verifier checks them, so translation defects surface as verify
 * failures (degraded to a named gap outside strict mode). All DEX types keep
 * their descriptors ({@code Lpkg/Cls;} etc.) verbatim.
 */
public final class TxTranslator implements Opcodes {

    /**
     * Whole-dex scan: fields referenced but not declared by their owner. The
     * interpreter stores such fields in placeholder maps (the fixture
     * references fields its classes never declare; real dx only emits
     * declared members), so synthesized self-owned members keep getstatic/
     * putstatic resolvable on the JVM. Keyed by the owner type descriptor.
     */
    public static Map<String, List<DexClass.DexField>> fieldSynths(
            List<DexClass> all) {
        Map<String, Set<String>> declared = new HashMap<>();
        Map<String, String> superOf = new HashMap<>();
        for (DexClass cls : all) {
            Set<String> keys = new LinkedHashSet<>();
            for (DexClass.DexField field : cls.fields) {
                keys.add(field.name + ":" + field.type);
            }
            declared.put(cls.type, keys);
            if (cls.superclass != null && !cls.superclass.isEmpty()) {
                superOf.put(cls.type, cls.superclass);
            }
        }
        Map<String, LinkedHashMap<String, DexClass.DexField>> out = new HashMap<>();
        for (DexClass cls : all) {
            for (DexMethod method : cls.methods) {
                if (method.instructions == null) {
                    continue;
                }
                for (Insn in : method.instructions) {
                    boolean stat = in.opcode.startsWith("sget")
                            || in.opcode.startsWith("sput");
                    boolean inst = in.opcode.startsWith("iget")
                            || in.opcode.startsWith("iput");
                    if (!stat && !inst) {
                        continue;
                    }
                    if (!(in.reference instanceof Insn.FieldRef ref)) {
                        continue;
                    }
                    String owner = ref.owner();
                    if (!declared.containsKey(owner)) {
                        continue; // not a guest type; resolves elsewhere
                    }
                    String key = ref.name() + ":" + ref.type();
                    if (declared.get(owner).contains(key)) {
                        continue;
                    }
                    // Ancestor-declared fields must not be synthesized: the
                    // JVM would add a shadow field to the subclass
                    // (MutableIntList;->content:[I resolves to IntList's
                    // field; announcing it on MutableIntList too split the
                    // value in two — super's <init> put the array into the
                    // declared one, and ensureCapacity's subclass-owned
                    // iget read the null shadow). Walk the guest chain to
                    // the declaring class; the emit side retargets the
                    // field instruction there (see TxMethodWriter).
                    boolean ancestorDeclares = false;
                    String anc = superOf.get(owner);
                    while (anc != null) {
                        Set<String> ancKeys = declared.get(anc);
                        if (ancKeys != null && ancKeys.contains(key)) {
                            ancestorDeclares = true;
                            break;
                        }
                        anc = superOf.get(anc);
                    }
                    if (ancestorDeclares) {
                        continue;
                    }
                    out.computeIfAbsent(owner, k -> new LinkedHashMap<>())
                            .putIfAbsent(key, new DexClass.DexField(
                                    ref.name(),
                                    ref.type(),
                                    ACC_PUBLIC | ACC_VOLATILE
                                            | (stat ? ACC_STATIC : 0),
                                    null)); // synthesized: no dex initial value
                }
            }
        }
        Map<String, List<DexClass.DexField>> byOwner = new HashMap<>();
        for (Map.Entry<String, LinkedHashMap<String, DexClass.DexField>> e
                : out.entrySet()) {
            byOwner.put(e.getKey(), new ArrayList<>(e.getValue().values()));
        }
        return byOwner;
    }

    /** DEX access flag bits (dex spec), shared by classes/methods/fields. */
    static final int ACC_PUBLIC = 0x1;
    static final int ACC_PRIVATE = 0x2;
    static final int ACC_PROTECTED = 0x4;
    static final int ACC_STATIC = 0x8;
    static final int ACC_FINAL = 0x10;
    static final int ACC_SYNCHRONIZED = 0x20;
    static final int ACC_VOLATILE = 0x40;
    static final int ACC_TRANSIENT = 0x80;
    static final int ACC_NATIVE = 0x100;
    /** Same value in dex and JVM flag spaces. */
    static final int ACC_INTERFACE = 0x200;
    static final int ACC_ABSTRACT = 0x400;
    static final int ACC_STRICT = 0x800;
    static final int ACC_SYNTHETIC = 0x1000;
    static final int ACC_ANNOTATION = 0x2000;
    static final int ACC_ENUM = 0x4000;
    static final int ACC_CONSTRUCTOR = 0x10000;

    /** Exceptions who cannot be translated surface as this named failure. */
    public static final class TxGap extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** One method that would have degraded to a named gap stub. */
        public record Degradation(String signature, String reason) {
        }

        /** Diagnostics only: safe to drop if the exception is serialized. */
        private final transient List<Degradation> degradations;

        public TxGap(String message) {
            this(message, List.of());
        }

        /** A gap carrying one entry per degraded method (strict mode). */
        public TxGap(String message, List<Degradation> degradations) {
            super(message);
            this.degradations = List.copyOf(degradations);
        }

        /** Per-method entries for an aggregate strict-mode failure. */
        public List<Degradation> degradations() {
            return degradations == null ? List.of() : degradations;
        }
    }

    /**
     * Strict translation: when set, a method that would degrade to a gap
     * stub fails the whole class instead, with one aggregate {@link TxGap}
     * naming every degraded method. Off by default so {@code run}/{@code gui}
     * keep the live-and-degrade behavior; CI switches it on to turn silent
     * correctness regressions into failures.
     */
    private static volatile boolean strictGaps;

    /** Enables or disables strict gap handling (process-wide). */
    public static void setStrictGaps(boolean strict) {
        strictGaps = strict;
    }

    /** Whether strict gap handling is on. */
    public static boolean strictGaps() {
        return strictGaps;
    }

    /** Restores the production default (off); tests call this after use. */
    public static void resetStrictGaps() {
        strictGaps = false;
    }

    private final DexClass cls;

    private TxTranslator(DexClass cls) {
        this.cls = cls;
    }

    public static byte[] translate(DexClass cls) {
        return translate(cls, Map.of(), Set.of(), null, null);
    }

    public static byte[] translate(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner) {
        return translate(cls, synthsByOwner, Set.of(), null, null);
    }

    public static byte[] translate(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner,
            Set<String> guestInterfaces) {
        return translate(cls, synthsByOwner, guestInterfaces, null, null);
    }

    /** {@code guestInterfaces}: dex-owned interface descriptors, consulted
     *  when an invoke-virtual names an interface owner (DEX lets it; the JVM
     *  needs invokeinterface). {@code dexLookup}/{@code hostLoader} resolve
     *  the merge hierarchy for computed frames (guest types never reflect
     *  onto the host loader). Classfile v1_8: the v1_5 inference path lost
     *  its JVM failover, and default interface methods (androidx) do not
     *  encode before v1_8 — StackMapTable frames on, computed by ASM. */
    public static byte[] translate(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner,
            Set<String> guestInterfaces,
            Function<String, DexClass> dexLookup,
            ClassLoader hostLoader) {
        return translate(cls, synthsByOwner, guestInterfaces, dexLookup, hostLoader,
                new ReferenceResolver(dexLookup, synthsByOwner, guestInterfaces, hostLoader));
    }

    /** {@code resolver}: the caller's shared resolution/census instance. */
    public static byte[] translate(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner,
            Set<String> guestInterfaces,
            Function<String, DexClass> dexLookup,
            ClassLoader hostLoader,
            ReferenceResolver resolver) {
        return translate(cls, synthsByOwner, guestInterfaces, dexLookup,
                hostLoader, resolver, Set.of());
    }

    /**
     * {@code forceGap}: method signatures to emit as their named stub even
     * when their body would translate. The loader uses this to degrade a
     * method the JVM verifier rejected (a {@link VerifyError} the probe's
     * kind lattice cannot see) without discarding the whole class.
     */
    public static byte[] translate(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner,
            Set<String> guestInterfaces,
            Function<String, DexClass> dexLookup,
            ClassLoader hostLoader,
            ReferenceResolver resolver,
            Set<String> forceGap) {
        final boolean strict = strictGaps;
        // Class-level flags come from the dex class_def_item (interfaces are
        // emitted ACC_INTERFACE: implementers fail at defineClass time
        // otherwise). ACC_SUPER only applies to class files.
        int access = asmAccess(cls.accessFlags);
        if ((access & ACC_INTERFACE) == 0) {
            access |= ACC_SUPER;
        }
        String name = TxDescriptors.internal(cls.type);
        String parent = cls.superclass == null ? null
                : TxDescriptors.internal(cls.superclass);
        String[] ifaces = cls.interfaces.stream().map(TxDescriptors::internal)
                .toArray(String[]::new);
        Predicate<String> isGuest = guestPredicate(name, dexLookup);
        FrameWriter cw = new FrameWriter(dexLookup, hostLoader);
        ClassVisitor out = TxAnnotations.annotate(
                new SandboxPass(cw, isGuest), cls, dexLookup);
        out.visit(Opcodes.V1_8, access, name, null, parent, ifaces);

        // Synthesized members for undeclared referenced fields (see
        // fieldSynths). Declared fields always win.
        Set<String> declared = new LinkedHashSet<>();
        for (DexClass.DexField field : cls.fields) {
            declared.add(field.name + ":" + field.type);
        }
        List<DexClass.DexField> extra = synthsByOwner
                .getOrDefault(cls.type, List.of());
        for (DexClass.DexField field : extra) {
            String key = field.name + ":" + field.type;
            if (declared.contains(key)) {
                continue;
            }
            declared.add(key); // a ref scanned twice with different flags
            out.visitField(asmAccess(field.accessFlags), field.name,
                    field.type, null, null).visitEnd();
        }
        List<DexClass.DexField> staticSeeds = new ArrayList<>();
        List<TxGap.Degradation> degraded = new ArrayList<>();
        boolean sawClinit = false;
        for (DexClass.DexField field : cls.fields) {
            if ((field.accessFlags & ACC_STATIC) != 0
                    && field.initialValue != null
                    && (field.accessFlags & ACC_FINAL) == 0) {
                // Non-final statics cannot carry a JVM ConstantValue (JVMS
                // §4.7.3 is static-final-only) yet the dex seeds them via
                // static_values before <clinit> runs — survive through a
                // head-of-<clinit> assignment (TxMethodWriter).
                staticSeeds.add(field);
            }
        }
        for (DexClass.DexField field : cls.fields) {
            // JVM ConstantValue applies to static finals only (JVMS §4.7.3)
            // and Java primitive/String types; the dex initial value is
            // pre-boxed into exactly those (DexClass#javaInitialValue), so
            // R.id-style ints survive translation. Non-final/instance
            // fields keep null — the guest <clinit> keeps setting those.
            boolean staticFinal = ((field.accessFlags
                    & (ACC_STATIC | ACC_FINAL)) == (ACC_STATIC | ACC_FINAL));
            out.visitField(asmAccess(field.accessFlags), field.name,
                    field.type, null,
                    staticFinal ? field.initialValue : null).visitEnd();
        }
        for (DexMethod method : cls.methods) {
            int flags = method.accessFlags;
            int base = asmAccess(flags);
            if ((flags & ACC_NATIVE) != 0) {
                // Temporary native bridge (user-approved): the host cannot
                // link the APK's Android/ARM libraries, so emit a concrete
                // stub returning the zero value instead of an ACC_NATIVE
                // method. Libraries that only probe/initialize native state
                // (Realm.init) can proceed; real native linkage is future
                // work. Strict mode records every stub so the correctness
                // gate still names them.
                if (strict) {
                    degraded.add(new TxGap.Degradation(
                            method.owner + "->" + method.signature(),
                            "native method stubbed (no host JNI library)"));
                }
                emitNativeStub(out, method, base);
                continue;
            }
            if (!method.hasImplementation) {
                // Abstract: signature only, no code.
                out.visitMethod(base | ACC_ABSTRACT, method.name,
                        asmDesc(method), null, null).visitEnd();
                continue;
            }
            if (forceGap.contains(method.signature())) {
                // The JVM verifier rejected this method's frames (a shape the
                // kind-lattice probe cannot see, e.g. an uninitialized
                // new-instance local merged with null at a handler). Degrade
                // just this method to its named gap; the class still defines.
                if (strict) {
                    degraded.add(new TxGap.Degradation(
                            method.owner + "->" + method.signature(),
                            "degraded after JVM verification failure"));
                } else {
                    emitGapStub(out, method, base,
                            "degraded after JVM verification failure");
                }
                continue;
            }
            // Two-pass: probe the method on a throwaway one-method class so
            // a crash never half-visits the real one (ClassWriter cannot
            // abandon an opened MethodVisitor — the stub would duplicate
            // the method). Frame computation happens at toByteArray, so the
            // probe class forces it: frames are load-bearing at defineClass
            // now (the v1_5 inference verifier has no failover on current
            // JVMs).
            boolean ok = false;
            String msg = "unknown failure";
            if (method.name.equals("<clinit>")) {
                sawClinit = true;
            }
            try {
                FrameWriter probe = new FrameWriter(dexLookup, hostLoader);
                ClassVisitor probeOut = TxAnnotations.annotate(
                        new SandboxPass(probe, isGuest), cls, dexLookup);
                probeOut.visit(Opcodes.V1_8, access, name, null, parent, ifaces);
                new TxMethodWriter(probeOut, method, staticSeeds,
                        resolver).emit();
                byte[] probeBytes = probe.toByteArray();
                // COMPUTE_FRAMES writes per-path frames and does not reject
                // an int/reference conflict at a merge (d8 reuses registers
                // polymorphically); the JVM fails the whole class instead.
                // Replaying the probe through ASM's BasicVerifier (kind
                // lattice, no hierarchy needed) degrades such methods to
                // their named stub.
                verifyKindwise(probeBytes, method.name, asmDesc(method),
                        method.signature());
                ok = true;
            } catch (RuntimeException | LinkageError x) {
                if (x instanceof SandboxDenied denied) {
                    msg = "sandbox denied: " + denied.getMessage();
                } else if (x instanceof TxTranslator.TxGap) {
                    msg = x.getMessage();
                } else {
                    if (Boolean.getBoolean("tartine.tx.trace")) {
                        x.printStackTrace();
                    }
                    msg = "writer crash: " + x;
                }
            }
            if (ok) {
                new TxMethodWriter(out, method, staticSeeds,
                        resolver).emit();
            } else if (strict) {
                degraded.add(new TxGap.Degradation(
                        method.owner + "->" + method.signature(), msg));
            } else {
                emitGapStub(out, method, base, msg);
            }
        }
        if (!degraded.isEmpty()) {
            throw strictFailure(cls, degraded);
        }
        if (!staticSeeds.isEmpty() && !sawClinit) {
            // The class seeds non-final statics but carries no <clinit>:
            // synthesize one that assigns the static_values (dex static field
            // initial values apply to any static field before <clinit>; the
            // JVM has no ConstantValue lane for non-final statics).
            MethodVisitor mv = out.visitMethod(ACC_STATIC, "<clinit>", "()V",
                    null, null);
            mv.visitCode();
            for (DexClass.DexField f : staticSeeds) {
                mv.visitLdcInsn(f.initialValue);
                mv.visitFieldInsn(PUTSTATIC, name, f.name, f.type);
            }
            mv.visitInsn(RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        out.visitEnd();
        return cw.toByteArray();
    }

    /**
     * A class name is guest when the dex set defines it (or it is the class
     * currently being translated, for the dexLookup-less forensics path).
     * Host classes go through {@link SandboxPolicy}; guest classes are the
     * sandbox's own contents.
     */
    static Predicate<String> guestPredicate(String self,
            Function<String, DexClass> dexLookup) {
        return internal -> internal.equals(self)
                || (dexLookup != null
                    && dexLookup.apply("L" + internal + ";") != null);
    }

    /**
     * ClassWriter computing StackMapTable frames (v1_8 requires them):
     * merge hierarchy resolves through the dex model first, then host
     * reflection on the class name only — guest types are never defined
     * onto the host loader.
     */
    private static final class FrameWriter extends ClassWriter {
        private final Function<String, DexClass> dexLookup;
        private final ClassLoader hostLoader;

        FrameWriter(Function<String, DexClass> dexLookup,
                ClassLoader hostLoader) {
            super(Boolean.getBoolean("tartine.tx.maxs")
                    ? ClassWriter.COMPUTE_MAXS
                    : ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
            this.dexLookup = dexLookup;
            this.hostLoader = hostLoader;
        }

        @Override
        protected String getCommonSuperClass(String type1, String type2) {
            if (type1.equals(type2)) {
                return type1;
            }
            boolean array1 = !type1.isEmpty() && type1.charAt(0) == '[';
            boolean array2 = !type2.isEmpty() && type2.charAt(0) == '[';
            if (array1 != array2) {
                return "java/lang/Object";
            }
            if (array1) {
                // Both arrays: merge the components; differing depths or an
                // Object-degraded merge fall back to Object (ASM's default
                // for anything nontrivial).
                String c1 = commonComponent(type1);
                String c2 = commonComponent(type2);
                String merged = getCommonSuperClass(c1, c2);
                int depth = commonDepth(type1, type2);
                if (depth < 0 || merged.charAt(0) == '[') {
                    return "java/lang/Object";
                }
                return "[".repeat(depth) + "L" + merged + ";";
            }
            LinkedHashSet<String> first = ancestors(type1);
            LinkedHashSet<String> second = ancestors(type2);
            for (String candidate : first) {
                if (second.contains(candidate)) {
                    return candidate;
                }
            }
            return "java/lang/Object";
        }

        /**
         * Types of the lineage of {@code type}, most specific first (BFS:
         * superclass before interfaces), including interfaces — the JVM's
         * frame merge legitimately yields a common interface.
         */
        private LinkedHashSet<String> ancestors(String type) {
            LinkedHashSet<String> set = new LinkedHashSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>();
            set.add(type);
            queue.add(type);
            while (!queue.isEmpty()) {
                for (String sup : supers(queue.poll())) {
                    if (set.add(sup)) {
                        queue.add(sup);
                    }
                }
            }
            return set;
        }

        /** Superclass then interfaces of {@code type} (internal name). */
        private List<String> supers(String type) {
            if (type.equals("java/lang/Object")) {
                return List.of();
            }
            ArrayList<String> list = new ArrayList<>();
            DexClass dex = dexLookup == null ? null
                    : dexLookup.apply("L" + type + ";");
            if (dex != null) {
                if (dex.superclass != null) {
                    list.add(TxDescriptors.internal(dex.superclass));
                }
                for (String iface : dex.interfaces) {
                    list.add(TxDescriptors.internal(iface));
                }
                return list;
            }
            try {
                Class<?> host = Class.forName(type.replace('/', '.'), false,
                        hostLoader != null ? hostLoader
                                : FrameWriter.class.getClassLoader());
                if (host.getSuperclass() != null) {
                    list.add(host.getSuperclass().getName().replace('.', '/'));
                }
                for (Class<?> iface : host.getInterfaces()) {
                    list.add(iface.getName().replace('.', '/'));
                }
            } catch (ClassNotFoundException | LinkageError e) {
                // Type unknown everywhere: this lineage stops here and the
                // merge falls back to Object (a later verification error
                // names the real gap if the frame depended on it).
            }
            return list;
        }

        private static String commonComponent(String arrayType) {
            String body = arrayType.substring(1);
            while (body.charAt(0) == '[') {
                body = body.substring(1);
            }
            if (body.charAt(0) == 'L' && body.endsWith(";")) {
                return body.substring(1, body.length() - 1);
            }
            return "java/lang/Object";
        }

        private static int commonDepth(String type1, String type2) {
            int depth = 0;
            while (depth < type1.length() && depth < type2.length()
                    && type1.charAt(depth) == '[' && type2.charAt(depth) == '[') {
                depth++;
            }
            return depth;
        }
    }

    /**
     * TEMP probe: emits one method with frames and without verifier gating
     * (for {@code txdump} forensics of a degraded method).
     */
    public static byte[] emitProbeSingle(DexClass cls,
            Map<String, List<DexClass.DexField>> synthsByOwner,
            Set<String> guestInterfaces,
            Function<String, DexClass> dexLookup,
            ClassLoader hostLoader, String methodFilter) {
        int access = asmAccess(cls.accessFlags);
        if ((access & ACC_INTERFACE) == 0) {
            access |= ACC_SUPER;
        }
        String name = TxDescriptors.internal(cls.type);
        String parent = cls.superclass == null ? null
                : TxDescriptors.internal(cls.superclass);
        String[] ifaces = cls.interfaces.stream().map(TxDescriptors::internal)
                .toArray(String[]::new);
        FrameWriter probe = new FrameWriter(dexLookup, hostLoader);
        ClassVisitor probeOut = new SandboxPass(probe,
                guestPredicate(name, dexLookup));
        probeOut.visit(Opcodes.V1_8, access, name, null, parent, ifaces);
        ReferenceResolver resolver = new ReferenceResolver(dexLookup,
                synthsByOwner, guestInterfaces, hostLoader);
        for (DexMethod method : cls.methods) {
            String want = methodFilter;
            String descFilter = null;
            int paren = want.indexOf('(');
            if (paren >= 0) {
                descFilter = want.substring(paren);
                want = want.substring(0, paren);
            }
            if (!method.name.equals(want)
                    || (descFilter != null
                        && !TxTranslator.asmDesc(method).equals(descFilter))) {
                continue;
            }
            new TxMethodWriter(probeOut, method,
                    List.of(), resolver).emit();
        }
        probeOut.visitEnd();
        return probe.toByteArray();
    }

    /**
     * Kind-lattice replay of the probe bytes: ASM's Analyzer with
     * {@code BasicVerifier} merge-conflicts an int/reference local the same
     * way the JVM's frame verifier would, before the whole class proves
     * und definable. Throws {@link TxGap} naming the method.
     */
    private static void verifyKindwise(byte[] bytes, String name, String desc,
            String sig) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode mn : node.methods) {
            if (mn.name.equals(name) && mn.desc.equals(desc)) {
                Analyzer<BasicValue>
                        verifier = new Analyzer<>(new BasicVerifier());
                try {
                    verifier.analyze(node.name, mn);
                } catch (AnalyzerException e) {
                    throw new TxGap(sig + " @frame: kind conflict: "
                            + e.getMessage() + " @ " + brief(e.node));
                }
                return;
            }
        }
    }

    /** One-line description of a failing ASM instruction for the census. */
    private static String brief(AbstractInsnNode n) {
        if (n == null) {
            return "?";
        }
        String head = n.getClass().getSimpleName();
        if (n instanceof FieldInsnNode f) {
            return head + " " + f.owner + "." + f.name + " " + f.desc;
        }
        if (n instanceof MethodInsnNode m) {
            return head + " " + m.owner + "." + m.name + m.desc;
        }
        if (n instanceof VarInsnNode v) {
            return head + " var=" + v.var;
        }
        if (n instanceof IntInsnNode ii) {
            return head + " " + ii.operand;
        }
        if (n instanceof TypeInsnNode t) {
            return head + " " + t.desc;
        }
        if (n instanceof LdcInsnNode ld) {
            return head + " " + ld.cst;
        }
        return head + " op=" + n.getOpcode();
    }

    /** Aggregate strict-mode failure: every degraded method, one per line. */
    private static TxGap strictFailure(DexClass cls,
            List<TxGap.Degradation> degraded) {
        StringBuilder msg = new StringBuilder("strict translation: ")
                .append(degraded.size()).append(" degraded method(s) in ")
                .append(cls.type).append(':');
        for (TxGap.Degradation entry : degraded) {
            msg.append("\n  ").append(entry.signature()).append(": ")
                    .append(entry.reason());
        }
        return new TxGap(msg.toString(), degraded);
    }

    /**
     * Degrades a method that hit a named gap to a throwing stub: the class
     * stays loadable (translation is class-granular, one broken body would
     * otherwise kill every sibling method) and the gap surfaces exactly at
     * first call, naming itself - the interpreter's VmException loop,
     * transposed onto translation.
     *
     * <p>A network-capability denial throws {@link java.io.IOException}
     * instead: on a device without network these calls fail with
     * {@code IOException} subclasses (UnknownHostException, ConnectException),
     * so an app's existing handlers keep working - the same call sites do
     * not treat a hard {@code UnsupportedOperationException} as recoverable.
     * The stub declares the checked exception because the JVM verifier
     * requires every thrown checked type in the throws clause (DEX has no
     * checked exceptions, so the DEX method never declared one).
     */
    private static void emitGapStub(ClassVisitor cw, DexMethod method, int base, String msg) {
        boolean network = SandboxPolicy.isNetworkDenial(msg);
        String exception = network
                ? "java/io/IOException"
                : "java/lang/UnsupportedOperationException";
        String[] thrown = network ? new String[] {exception} : null;
        String sig = method.owner + "->" + method.signature();
        MethodVisitor mv = cw.visitMethod(base, method.name, asmDesc(method),
                null, thrown);
        mv.visitCode();
        mv.visitTypeInsn(NEW, exception);
        mv.visitInsn(DUP);
        mv.visitLdcInsn("Tartine: not implemented: " + sig + ": " + msg);
        mv.visitMethodInsn(INVOKESPECIAL, exception,
                "<init>", "(Ljava/lang/String;)V", false);
        mv.visitInsn(ATHROW);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    /**
     * Emits a Java body for a native guest method: return the zero value of
     * the declared return type (or nothing for {@code void}). This is the
     * temporary native bridge; see the native-method branch in
     * {@link #translate}.
     */
    private static void emitNativeStub(ClassVisitor out, DexMethod method,
            int access) {
        MethodVisitor mv = out.visitMethod(access, method.name,
                asmDesc(method), null, null);
        mv.visitCode();
        switch (method.returnType) {
            case "V":
                mv.visitInsn(RETURN);
                break;
            case "J":
                nativeOwnerName(mv, method);
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestNative",
                        "longValue", "(Ljava/lang/String;Ljava/lang/String;)J",
                        false);
                mv.visitInsn(LRETURN);
                break;
            case "D":
                nativeOwnerName(mv, method);
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestNative",
                        "doubleValue", "(Ljava/lang/String;Ljava/lang/String;)D",
                        false);
                mv.visitInsn(DRETURN);
                break;
            case "F":
                nativeOwnerName(mv, method);
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestNative",
                        "floatValue", "(Ljava/lang/String;Ljava/lang/String;)F",
                        false);
                mv.visitInsn(FRETURN);
                break;
            case "Z":
            case "B":
            case "C":
            case "S":
            case "I":
                nativeOwnerName(mv, method);
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestNative",
                        "intValue", "(Ljava/lang/String;Ljava/lang/String;)I",
                        false);
                mv.visitInsn(IRETURN);
                break;
            default:
                nativeOwnerName(mv, method);
                mv.visitLdcInsn(method.returnType);
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestNative",
                        "referenceValue", "(Ljava/lang/String;Ljava/lang/String;"
                        + "Ljava/lang/String;)Ljava/lang/Object;", false);
                mv.visitTypeInsn(CHECKCAST,
                        Type.getType(method.returnType).getInternalName());
                mv.visitInsn(ARETURN);
                break;
        }
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    /** Pushes the native method identity used by the temporary bridge. */
    private static void nativeOwnerName(MethodVisitor mv, DexMethod method) {
        mv.visitLdcInsn(method.owner);
        mv.visitLdcInsn(method.name);
    }

    /** Maps the dex access mask onto the JVM access mask. */
    private static int asmAccess(int dexFlags) {
        int out = 0;
        if ((dexFlags & ACC_PUBLIC) != 0) {
            out |= ACC_PUBLIC;
        }
        if ((dexFlags & ACC_PRIVATE) != 0) {
            out |= ACC_PRIVATE;
        }
        if ((dexFlags & ACC_PROTECTED) != 0) {
            out |= ACC_PROTECTED;
        }
        if ((dexFlags & ACC_STATIC) != 0) {
            out |= ACC_STATIC;
        }
        if ((dexFlags & ACC_FINAL) != 0) {
            out |= ACC_FINAL;
        }
        if ((dexFlags & ACC_SYNCHRONIZED) != 0) {
            out |= ACC_SYNCHRONIZED;
        }
        if ((dexFlags & ACC_VOLATILE) != 0) {
            out |= ACC_VOLATILE;
        }
        if ((dexFlags & ACC_TRANSIENT) != 0) {
            out |= ACC_TRANSIENT;
        }
        // Class-shape bits sharing values across dex and JVM flag spaces
        // (interface 0x200, synthetic, annotation, enum); ASM validates the
        // interface bit on every `implements` referencing these classes.
        if ((dexFlags & ACC_INTERFACE) != 0) {
            out |= ACC_INTERFACE;
        }
        if ((dexFlags & ACC_SYNTHETIC) != 0) {
            out |= ACC_SYNTHETIC;
        }
        if ((dexFlags & ACC_ANNOTATION) != 0) {
            out |= ACC_ANNOTATION;
        }
        if ((dexFlags & ACC_ENUM) != 0) {
            out |= ACC_ENUM;
        }
        if ((dexFlags & ACC_ABSTRACT) != 0) {
            out |= ACC_ABSTRACT;
        }
        if ((dexFlags & ACC_STRICT) != 0) {
            out |= ACC_STRICT;
        }
        return out;
    }

    /** {@code (II)I}-style JVM descriptor from the DEX parameter list. */
    static String asmDesc(DexMethod method) {
        StringBuilder out = new StringBuilder("(");
        for (String param : method.parameterTypes) {
            out.append(param);
        }
        return out.append(')').append(method.returnType).toString();
    }
}
