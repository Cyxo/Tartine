package tartine.tx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import tartine.dex.DexClass;
import tartine.dex.DexMethod;
import tartine.dex.Insn;

/**
 * One DEX method -> one JVM method body (translation spike).
 *
 * <p>Wiring: each DEX register {@code r} maps to JVM local {@code 2*r}; wide
 * pairs therefore occupy {@code 2*r}/{@code 2*r+1} without colliding (the
 * nominal tail register {@code r+1} sits at {@code 2*r+2}). DEX register
 * typing is verifiable-in-DEX per path, so the JVM v49 type-inferencing
 * verifier infers matching slot types from our load/store choices.
 *
 * <p>Bit-pattern ambiguity (a const/move carrying an int, float or reference
 * 32-bit pattern) is resolved by scanning forward to the register's first
 * consumer and storing with its demanded kind; unresolved falls back to int.
 * Load-side kind mismatches throw {@code TxGap} instead of emitting
 * silently-invalid bytecode.
 */
final class TxMethodWriter implements Opcodes {
    // Local aliases for the RegisterKinds lattice: Opcodes declares FLOAT,
    // DOUBLE and LONG as Integer fields, and inherited fields shadow static
    // imports, so importing these names from RegisterKinds cannot work.
    private static final char INT = RegisterKinds.INT;
    private static final char FLOAT = RegisterKinds.FLOAT;
    private static final char OBJ = RegisterKinds.OBJ;
    private static final char LONG = RegisterKinds.LONG;
    private static final char DOUBLE = RegisterKinds.DOUBLE;
    private static final char UNKNOWN = RegisterKinds.UNKNOWN;

    private static final int ACC_STATIC = 0x8;

    private final DexMethod method;
    private final List<Insn> insns;
    /** No control-flow edge can change a register's boxed family at a join. */
    private final boolean linearFlow;
    private MethodVisitor mv;

    private final Map<Integer, Label> labels = new HashMap<>();
    private final Set<Integer> labelsVisited = new HashSet<>();
    /**
     * Out-of-line catch trampolines for handlers whose body does not start
     * with {@code move-exception}: the JVM handler frame carries the thrown
     * exception on the operand stack, while the DEX body ignores it. A
     * trampoline pops it and jumps to the shared body label, so a handler
     * offset that is also a normal branch target keeps one empty-stack frame.
     */
    private final Map<Integer, Label> handlerTrampolines = new HashMap<>();
    /** Catch handler entry offsets: at these labels register state comes from
     * the throw point, not linear emission, so {@code regZero} is replaced by
     * the per-handler try-region intersection in {@link #handlerZeros}. */
    private final Set<Integer> catchHandlerOffsets = new HashSet<>();

    /**
     * Per catch handler (entry offset): the AND of {@code regZero} over every
     * instruction in the handler's try region, sampled immediately before
     * each instruction. A handler can be entered from any throwing
     * instruction, so that intersection — not the linear fall-through state
     * at the handler label — is the only zero/null fact that holds on every
     * entry path. This keeps a {@code const #0} null returned from a catch
     * block null instead of boxing it into {@code Integer(0)}.
     */
    private final Map<Integer, boolean[]> handlerZeros = new HashMap<>();

    /**
     * Per join-label (offset): predecessor state snapshots captured at jump
     * sites. At a join the state is the union of crossings, so:
     * <ul>
     *   <li>regZero — a register reads statically zero only when every
     *       crossing pred delivered zero. Linear replay alone keeps the
     *       last-emitted pred's view (e.g. the {@code const v0,#0} of one
     *       branch leaking past the merge point where the other branch
     *       carried {@code #1} — androidx Lifecycle's isMainThread then
     *       returned literal 0).</li>
     *   <li>regKind — the same for DEX value kinds: {@code if-ge} on a
     *       register both preds typed int must not inherit the Object kind
     *       a <i>returned</i> branch left (Lifecycling's adapter loop).</li>
     *   <li>regArray — array descriptors, so a dead throw arm's
     *       {@code new-instance} overwrite cannot erase the array a live
     *       loop-exit edge still carries (ComposableMethod.invoke).</li>
     * </ul>
     */
    private final Map<Integer, List<JoinPred>> joinPreds = new HashMap<>();

    private final char[] regKind;
    private final String[] regArray;
    /**
     * Allocation token per uninitialized register (0 = none): new-instance
     * results get their instruction token, the constructor {@code this} gets
     * -1, and moves copy the token. An {@code <init>} call initializes every
     * register sharing the token, matching ART (which marks all aliases of
     * the allocation initialized when its constructor completes); without it
     * a default-arg constructor initializing through a copy leaves the
     * original register "uninitialized" at later uses (FlowLayoutKt).
     */
    private final int[] uninitGroup;
    /**
     * Internal type of a deferred {@code new-instance}: instead of storing
     * the uninitialized ref in a local (where a handler frame would merge it
     * with the pre-init null to TOP), the NEW object stays on the operand
     * stack until its {@code <init>} and is only then stored. See
     * {@link #deferredNews}.
     */
    private final String[] pendingNewType;
    /** Instruction index of a {@code new-instance} whose NEW is deferred. */
    private Map<Integer, String> deferredNews = Map.of();
    /** Slot created by new-instance before its constructor runs. The JVM
     *  verifier only permits {@code <init>} and astore on such refs, so a
     *  virtual call on one is a loud gap (fixture-only shape; real dx never
     *  emits). */
    private final boolean[] regUninit;
    /** Fixture shim: move-result slots whose value was already stored. */
    private final Set<Integer> skipInsn = new HashSet<>();
    /** Registers read by at least one instruction (filled by emitBody). */
    private boolean[] everRead;
    /** Register currently holds the literal zero (DEX zero-type: usable as
     *  both an int and the null reference at each use site). */
    private final boolean[] regZero;

    /** Translation-time reference resolution (guest dex, then host). */
    private final ReferenceResolver resolver;

    /** One crossing's flow state, snapshot at its jump site. */
    private static final class JoinPred {
        final boolean[] zero;
        final char[] kind;
        final String[] array;
        final boolean[] uninit;
        final int[] group;

        JoinPred(boolean[] zero, char[] kind, String[] array,
                boolean[] uninit, int[] group) {
            this.zero = zero;
            this.kind = kind;
            this.array = array;
            this.uninit = uninit;
            this.group = group;
        }
    }

    /** Preview pass: silent emission that only records store kinds. */
    private boolean previewing;
    /** Per-register store kinds observed by the preview pass. */
    private Map<Integer, Set<Character>> storeKinds;
    /** The preview census, kept for the real pass's slot pre-init. */
    private Map<Integer, Set<Character>> previewKinds;
    /**
     * Preview loads issued while the register had no store yet on the linear
     * replay: the value read is the interpreter's zero/null, so the slot's
     * pre-init type must be acceptable to every such demand. A reference
     * demand forces the null lane even when the register's stores are all
     * numeric (Paint demos read a fresh register as a null ColorFilter
     * before storing float shadow radii into it).
     */
    private Map<Integer, Set<Character>> previewLoadKinds;
    /** Preview load-demand census (only live during the preview pass). */
    private Map<Integer, Set<Character>> loadKinds;
    /** Registers whose stores take conflicting kinds (int on one path, a
     *  reference on another — d8 reuses registers polymorphically). All
     *  their writes unify Object-typed so frame merges stay compatible. */
    private Set<Integer> mixedSlots;

    /** Result of the previous instruction still on the stack: descriptor. */
    private String pendingResult;
    /** Array descriptor for the pending result (array clone), else null. */
    private String pendingArray;
    /** Instruction currently emitted (context for load-side gap messages). */
    private Insn currentInsn;
    /**
     * Non-final static fields carrying dex static_values initial values.
     * The JVM ConstantValue cannot seed those (JVMS §4.7.3 restricts it to
     * static finals), so the translator assigns them at the head of
     * {@code <clinit>} — the same ordering the device uses (dex static
     * field initial values apply before {@code <clinit>} body code runs).
     */
    private final List<DexClass.DexField> staticSeeds;
    /**
     * Registers a loop body stores, keyed by the loop-header offset. A
     * backward branch's pred state is captured only after the header label
     * was already visited (emission is one linear pass), so the header
     * merge can never see the back edge. Entry-edge constants (const-4 #0
     * folded to null via regZero) must be killed for every register the
     * body re-stores — Compose's SnapshotKt.readable carried its
     * candidate-tracking register as literal null through the whole loop.
     */
    private Map<Integer, Set<Integer>> loopWritten;

    TxMethodWriter(ClassVisitor cw, DexMethod method,
            List<DexClass.DexField> staticSeeds,
            ReferenceResolver resolver) {
        this.method = method;
        this.resolver = resolver;
        this.staticSeeds = staticSeeds == null ? List.of() : staticSeeds;
        this.insns = method.instructions;
        this.linearFlow = method.tries.isEmpty() && insns.stream()
                .noneMatch(in -> in.opcode.startsWith("goto")
                        || in.opcode.startsWith("if-")
                        || in.opcode.contains("switch"));
        int regCount = Math.max(method.registerCount, paramRegs());
        this.regKind = new char[regCount + 1];
        this.regArray = new String[regCount + 1];
        this.regZero = new boolean[regCount + 1];
        this.regUninit = new boolean[regCount + 1];
        this.uninitGroup = new int[regCount + 1];
        this.pendingNewType = new String[regCount + 1];
        this.mv = cw.visitMethod(asmAccess(), method.name, TxTranslator.asmDesc(method),
                null, null);
    }

    /** Receiver plus one register per parameter (wide values take two). */
    private int paramRegs() {
        int params = 0;
        for (String p : method.parameterTypes) {
            params += TxDescriptors.isWide(p) ? 2 : 1;
        }
        return params + (((method.accessFlags & ACC_STATIC) == 0) ? 1 : 0);
    }

    void emit() {
        // Pass 1 — silent preview echoing the whole emission to record which
        // kinds each register's stores take. Real d8 reuses one register
        // polymorphically (an ordinal int on one path, a reference on
        // another); typed stores then collide at the JVM's frame merges and
        // the verifier rejects the entire class. Pass 2 unifies conflicting
        // registers Object-typed: numeric writes box through their valueOf
        // bridge, references store as-is, and reads adapt through load()'s
        // existing box/unbox contract.
        MethodVisitor real = mv;
        try {
            mv = new MethodVisitor(Opcodes.ASM9) {
            };
            previewing = true;
            Map<Integer, Set<Character>> kinds = new HashMap<>();
            Map<Integer, Set<Character>> loads = new HashMap<>();
            storeKinds = kinds;
            loadKinds = loads;
            emitBody();
            mixedSlots = RegisterKinds.conflicting(kinds);
            previewKinds = kinds;
            previewLoadKinds = loads;
        } finally {
            previewing = false;
            storeKinds = null;
            loadKinds = null;
            mv = real;
        }
        resetRegisterState();
        deferredNews = deferredNews();
        emitBody();
    }

    /**
     * Finds {@code new-instance vX} whose very next read of {@code vX} (with
     * no intervening branch) is the matching {@code <init>} receiver. Those
     * can keep the NEW object on the operand stack until the constructor runs
     * instead of parking an uninitialized ref in a local, which the JVM
     * verifier merges to TOP with the pre-init null at any handler covering
     * the constructor region (f33.f's catch-all finally).
     */
    private Map<Integer, String> deferredNews() {
        Map<Integer, String> out = new HashMap<>();
        for (int i = 0; i < insns.size(); i++) {
            Insn in = insns.get(i);
            if (!in.opcode.equals("new-instance")) {
                continue;
            }
            int dst = in.registers.get(0);
            boolean simple = false;
            for (int j = i + 1; j < insns.size(); j++) {
                Insn s = insns.get(j);
                if (s.branchOffset != null || s.opcode.contains("switch")
                        || s.opcode.contains("payload")) {
                    break;
                }
                if (!s.registers.contains(dst)) {
                    continue;
                }
                simple = (s.opcode.equals("invoke-direct")
                            || s.opcode.equals("invoke-direct-range"))
                        && s.registers.get(0) == dst
                        && s.reference instanceof Insn.MethodRef ref
                        && ref.name().equals("<init>");
                break;
            }
            if (simple) {
                out.put(i, TxDescriptors.internal(typeRef(in).descriptor()));
            }
        }
        return out;
    }

    /**
     * Wipes mutable emission state so the real pass replays from the same
     * starting conditions (the preview pass mutates these fields).
     */
    private void resetRegisterState() {
        Arrays.fill(regKind, UNKNOWN);
        Arrays.fill(regArray, null);
        Arrays.fill(regZero, false);
        Arrays.fill(regUninit, false);
        Arrays.fill(uninitGroup, 0);
        Arrays.fill(pendingNewType, null);
        labels.clear();
        labelsVisited.clear();
        handlerTrampolines.clear();
        handlerZeros.clear();
        joinPreds.clear();
        pendingResult = null;
        pendingArray = null;
        currentInsn = null;
    }

    void emitBody() {
        computeEverRead();
        // Head-of-<clinit> seeding for the non-final static_values: LDC the
        // dex initial value and PUTSTATIC it before any body instruction —
        // device ordering (exploring dex-format static field initial
        // values); an explicit <clinit> sput still overwrites after, exactly
        // as on device.
        if (method.name.equals("<clinit>") && !staticSeeds.isEmpty()) {
            for (DexClass.DexField f : staticSeeds) {
                mv.visitLdcInsn(f.initialValue);
                mv.visitFieldInsn(Opcodes.PUTSTATIC,
                        TxDescriptors.internal(method.owner), f.name, f.type);
            }
        }
        // Pre-register every branch target before the emission pass: inline
        // label visits only see labels created earlier in the stream, so a
        // backward goto (loop) would otherwise keep its label unvisited and
        // flush past the method end — a jump target with no code, which the
        // verifier rejects ("Execution can fall off the end").
        preRegisterBranchTargets();
        preScanLoops();
        visitTries();
        // Interpreter semantics: reading a register never written on a path
        // yields zero/null. The JVM verifier forbids reads of unassigned
        // locals, so pre-initialize every non-parameter slot after the
        // incoming JVM argument window (copyParams overwrites its own slots
        // after). The value is the zero of the register's census family: a
        // null here merges with an int store to TOP at a catch-all handler
        // entry (ProfileVerifier.writeProfileVerification's v2 is undefined
        // in the first try range and int afterwards). An unknown or
        // object-mixed register keeps the null/zero-type lane.
        int paramSlots = paramRegs();
        for (int slot = paramSlots; slot < slots(); slot++) {
            char k = preInitKind(slot / 2);
            if (k == LONG || k == DOUBLE) {
                if ((slot & 1) != 0) {
                    continue; // the even slot stored the wide pair
                }
                mv.visitInsn(k == LONG ? LCONST_0 : DCONST_0);
                mv.visitVarInsn(k == LONG ? LSTORE : DSTORE, slot);
            } else if (k == INT) {
                mv.visitInsn(ICONST_0);
                mv.visitVarInsn(ISTORE, slot);
            } else if (k == FLOAT) {
                mv.visitInsn(FCONST_0);
                mv.visitVarInsn(FSTORE, slot);
            } else {
                mv.visitInsn(ACONST_NULL);
                mv.visitVarInsn(ASTORE, slot);
            }
        }
        copyParams();
        for (int i = 0; i < insns.size(); i++) {
            if (skipInsn.contains(i)) {
                continue;
            }
            int off = insns.get(i).codeOffset;
            if (labels.containsKey(off)) {
                visitLabel(off, i);
            }
            if (isPayloadOp(insns.get(i))) {
                // Payload bytes are DATA; real control flow never falls in.
                if (i + 1 < insns.size()) {
                    int target = insns.get(i + 1).codeOffset;
                    labelAt(target);
                    snapshotJoin(target);
                    mv.visitJumpInsn(GOTO, labels.get(target));
                }
                continue;
            }
            snapshotTryStates(off);
            emitInsn(i);
        }
        // Boundary labels past the last instruction (exclusive try ends).
        flushLabels();
        emitHandlerTrampolines();
        mv.visitMaxs(0, slots());
        mv.visitEnd();
    }

    private int slots() {
        return 2 * Math.max(method.registerCount, paramRegs()) + 2;
    }

    /**
     * Slot pre-init family for a register: the single numeric kind its
     * stores take in the preview census, provided every pre-store read
     * accepts that family too; otherwise UNKNOWN (null lane). The null lane
     * covers empty/mixed/reference-involved censuses and registers read as
     * references before their first store.
     */
    private char preInitKind(int reg) {
        if (mixedSlots != null && mixedSlots.contains(reg)) {
            return UNKNOWN;
        }
        Set<Character> ks = previewKinds == null ? null : previewKinds.get(reg);
        if (ks == null || ks.size() != 1) {
            return UNKNOWN;
        }
        char k = ks.iterator().next();
        if (k != INT && k != FLOAT && k != LONG && k != DOUBLE) {
            return UNKNOWN;
        }
        Set<Character> reads = previewLoadKinds == null
                ? null : previewLoadKinds.get(reg);
        if (reads != null) {
            for (char w : reads) {
                if (w != UNKNOWN && w != k) {
                    return UNKNOWN; // a pre-store read of another family
                }
            }
        }
        return k;
    }

    private boolean isPayloadOp(Insn in) {
        return in.opcode.contains("payload");
    }

    // ---------------------------------------------------------------------
    // Labels / tries / entry copy
    // ---------------------------------------------------------------------

    /**
     * Labels every branch/switch target (same arithmetic as the inline
     * emitters) so a target earlier in the stream already carries its label
     * when the emission loop crosses it.
     */
    private void preRegisterBranchTargets() {
        for (int i = 0; i < insns.size(); i++) {
            Insn in = insns.get(i);
            String op = in.opcode;
            if (op.startsWith("goto") || op.startsWith("if-")) {
                labelAt(in.codeOffset + in.branchOffset);
            } else if (op.equals("packed-switch")
                    || op.equals("sparse-switch")) {
                labelAt(fallthroughOf(i));
                Insn payload = payloadOf(in);
                for (int target : payload.payloadTargets) {
                    labelAt(in.codeOffset + target);
                }
            }
        }
    }

    private Label labelAt(int off) {
        return labels.computeIfAbsent(off, k -> new Label());
    }

    /**
     * Backward-branch arcs (loop headers) and the registers each loop body
     * stores. Mirrors the branch enumeration of
     * {@link #preRegisterBranchTargets()}. The header merge kills regZero
     * for those registers — the back edge re-enters with body-written
     * values, so entry-edge constants are stale across the join.
     */
    private void preScanLoops() {
        Map<Integer, List<Integer>> arcs = new HashMap<>();
        for (int i = 0; i < insns.size(); i++) {
            Insn in = insns.get(i);
            String op = in.opcode;
            if (op.startsWith("goto") || op.startsWith("if-")) {
                arcs.computeIfAbsent(in.codeOffset + in.branchOffset,
                        x -> new ArrayList<>()).add(in.codeOffset);
            } else if (op.equals("packed-switch") || op.equals("sparse-switch")) {
                arcs.computeIfAbsent(fallthroughOf(i),
                        x -> new ArrayList<>()).add(in.codeOffset);
                Insn payload = payloadOf(in);
                if (payload != null) {
                    for (int target : payload.payloadTargets) {
                        arcs.computeIfAbsent(in.codeOffset + target,
                                x -> new ArrayList<>()).add(in.codeOffset);
                    }
                }
            }
        }
        loopWritten = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> e : arcs.entrySet()) {
            int head = e.getKey();
            for (int source : e.getValue()) {
                if (head >= source) {
                    // forward arc (or a branch to its own offset) — not a loop
                    continue;
                }
                // backward edge: the body spans [head, source]
                Set<Integer> regs = loopWritten.get(head);
                if (regs == null) {
                    regs = new HashSet<>();
                    loopWritten.put(head, regs);
                }
                for (Insn in : insns) {
                    if (in.codeOffset < head || in.codeOffset > source) {
                        continue;
                    }
                    if (!storesRegister(in.opcode) || in.registers == null
                            || in.registers.isEmpty()) {
                        continue;
                    }
                    int dst = in.registers.get(0);
                    regs.add(dst);
                    if (in.opcode.endsWith("-wide")
                            || in.opcode.startsWith("const-wide")) {
                        regs.add(dst + 1);
                    }
                }
            }
        }
    }

    /** DEX opcodes whose first register is a value destination. */
    private static boolean storesRegister(String op) {
        return op.startsWith("const") || op.startsWith("move")
                || op.startsWith("aget") || op.startsWith("iget")
                || op.startsWith("sget") || op.startsWith("new-")
                || op.startsWith("cmp") || op.startsWith("instance-of")
                || op.startsWith("array-length") || op.startsWith("add")
                || op.startsWith("sub") || op.startsWith("mul")
                || op.startsWith("div") || op.startsWith("rem")
                || op.startsWith("and") || op.startsWith("or")
                || op.startsWith("xor") || op.startsWith("shl")
                || op.startsWith("shr") || op.startsWith("ushr")
                || op.startsWith("neg") || op.contains("-to-")
                || op.equals("fill-array-data");
    }

    /** Captures the current flow state as a join pred for `target`. */
    private void snapshotJoin(int target) {
        joinPreds.computeIfAbsent(target, x -> new ArrayList<>()).add(
                new JoinPred(regZero.clone(), regKind.clone(),
                        regArray.clone(), regUninit.clone(),
                        uninitGroup.clone()));
    }

    /**
     * Intersects the current zero/null facts into every catch handler whose
     * try region covers this instruction. Sampled before the instruction
     * runs: a throwing instruction leaves its destination unwritten, so the
     * handler observes the pre-instruction state.
     */
    private void snapshotTryStates(int off) {
        for (DexMethod.Try t : method.tries) {
            if (off < t.start || off >= t.end) {
                continue;
            }
            for (DexMethod.Handler h : t.handlers) {
                boolean[] zeros = handlerZeros.computeIfAbsent(h.address,
                        x -> {
                            boolean[] initial = new boolean[regZero.length];
                            Arrays.fill(initial, true);
                            return initial;
                        });
                for (int r = 0; r < regZero.length; r++) {
                    zeros[r] &= regZero[r];
                }
            }
        }
    }

    /** Code whose flow never falls through to a following label. */
    private boolean isDeadEnd(Insn in) {
        return in.opcode.startsWith("goto") || isPayloadOp(in)
                || in.opcode.startsWith("return") || in.opcode.equals("throw");
    }

    private void visitLabel(int off, int insnIndex) {
        labelsVisited.add(off);
        mv.visitLabel(labels.get(off));
        if (catchHandlerOffsets.contains(off)) {
            // Catch entry state comes from the throw point, not the linear
            // path: use the zero facts intersected over the whole try region.
            // regKind still drives the load type and must survive so
            // load(14, OBJ) emits ALOAD not ACONST_NULL.
            boolean[] zeros = handlerZeros.get(off);
            if (zeros == null) {
                Arrays.fill(regZero, false);
            } else {
                System.arraycopy(zeros, 0, regZero, 0, regZero.length);
            }
        }
        List<JoinPred> preds = joinPreds.get(off);
        if (preds == null || preds.isEmpty()) {
            clearLoopZeros(off);
            return;
        }
        // The fall-in pred is the live state at the visit — unless the
        // previous instruction ends the flow (goto/return/throw/payload),
        // in which case the stale replay state must not participate.
        boolean fallIn = true;
        if (insnIndex >= 0) {
            int p = insnIndex - 1;
            while (p >= 0 && skipInsn.contains(p)) {
                p--;
            }
            fallIn = p >= 0 && !isDeadEnd(insns.get(p));
        }
        for (int r = 0; r < regZero.length; r++) {
            // The fall-in zero fact must be read before the zero-view merge
            // below clears it: a const/4 #0 on the fallthrough arm is the
            // universal zero and must not erase an array descriptor that a
            // branch crossing carries (the getGaps(I)[I join in
            // LazyStaggeredGridMeasureKt.measure).
            final boolean fallZero = regZero[r];
            // Zero view: only clear, never set — all crossing preds must
            // agree the register is the universal zero.
            boolean allZero = true;
            for (JoinPred pred : preds) {
                if (!pred.zero[r]) {
                    allZero = false;
                    break;
                }
            }
            if (fallIn) {
                regZero[r] &= allZero;
            } else {
                regZero[r] = allZero;
            }
            // Uninit view: the createFromParcel switch arms carry the
            // new-instance ref (uninit) to the shared <init> call while the
            // zh-linear replay saw another arm's earlier <init> on the same
            // register number; preds-keyed merge keeps the linear pollution
            // from leaking across arms.
            boolean fallUninit = regUninit[r];
            int fallGroup = uninitGroup[r];
            boolean allUninit = true;
            for (JoinPred pred : preds) {
                if (!pred.uninit[r]) {
                    allUninit = false;
                    break;
                }
            }
            if (fallIn) {
                regUninit[r] &= allUninit;
            } else {
                regUninit[r] = allUninit;
            }
            // Alias group: keep the shared allocation token only while the
            // merged state is uninit and every uninit crossing agrees; a
            // mixed or tokenless set degrades to 0, which can only make a
            // later <init> miss aliases, never clear a wrong register.
            if (regUninit[r]) {
                int group = 0;
                boolean conflict = false;
                if (fallIn && fallUninit) {
                    group = fallGroup;
                }
                for (JoinPred pred : preds) {
                    if (!pred.uninit[r]) {
                        continue;
                    }
                    int g = pred.group[r];
                    if (g == 0 || (group != 0 && g != group)) {
                        conflict = true;
                        break;
                    }
                    group = g;
                }
                uninitGroup[r] = conflict ? 0 : group;
            } else {
                uninitGroup[r] = 0;
            }
            // Kind view: single-agreed pred kind wins; {obj,int} pred mixes
            // live in unified slots (the frame merges as Object and load()
            // adapts per demand); any other disagreement is a real gap.
            Set<Character> ks = new HashSet<>();
            for (JoinPred pred : preds) {
                if (pred.kind[r] != UNKNOWN) {
                    ks.add(pred.kind[r]);
                }
            }
            if (fallIn && regKind[r] != UNKNOWN) {
                ks.add(regKind[r]);
            }
            if (ks.isEmpty()) {
                continue;
            }
            char joined = RegisterKinds.join(ks);
            if (joined == RegisterKinds.CONFLICT) {
                if (!ks.contains(OBJ) && deadAfter(insnIndex, r)) {
                    // The DEX verifier admits a width/float conflict whose
                    // value is overwritten on every path before any read
                    // (d8 reuses a scratch register across arms: a compare
                    // flag joins a double arm). The JVM merges those locals
                    // to Top too, which is legal until read, so this is not
                    // a gap: forget the kind and let the dominating store
                    // retype the slot.
                    joined = UNKNOWN;
                } else {
                    throw new TxTranslator.TxGap(method.owner + "->"
                            + method.signature() + " @" + off
                            + " : register v" + r + " joins with kinds " + ks);
                }
            }
            regKind[r] = joined;
            // Array view: restore the descriptor from the crossings instead
            // of trusting the linear replay. A dead throw arm's overwrite
            // must not erase the array a live edge still carries; keep a
            // descriptor only when every non-zero crossing agrees. The
            // universal zero merges with any reference type (a getGaps(I)[I
            // result joined a const/4 #0 null arm), so it must not erase the
            // descriptor — its read is guarded by the null test that
            // produced the arm.
            String array = null;
            boolean firstArray = true;
            if (fallIn && !(regArray[r] == null && fallZero)) {
                array = regArray[r];
                firstArray = false;
            }
            for (JoinPred pred : preds) {
                String candidate = pred.array[r];
                if (candidate == null && pred.zero[r]) {
                    continue;
                }
                if (firstArray) {
                    array = candidate;
                    firstArray = false;
                } else if (array == null || candidate == null
                        || !array.equals(candidate)) {
                    array = null;
                }
            }
            regArray[r] = array;
        }
        clearLoopZeros(off);
    }

    /**
     * Kills the entry-edge zero fact for every register a loop body writes.
     * Applied <em>after</em> the join merge: a forward branch into the
     * header (e.g. a prior loop's exit) can carry the pre-loop
     * {@code const/4 #0}, and letting that pred re-establish the zero fact
     * would fold the header's loop-variable load to {@code iconst_0} on
     * every iteration (the qun {@code <clinit>} loop spun forever comparing
     * literal 0 against its bound). The backward edge re-enters with
     * body-written values, so the entry-edge constant is stale no matter
     * what the known preds say.
     */
    private void clearLoopZeros(int off) {
        if (loopWritten == null) {
            return;
        }
        Set<Integer> regs = loopWritten.get(off);
        if (regs == null) {
            return;
        }
        for (int r : regs) {
            regZero[r] = false;
        }
    }

    private void flushLabels() {
        for (Map.Entry<Integer, Label> e : labels.entrySet()) {
            if (!labelsVisited.contains(e.getKey())) {
                visitLabel(e.getKey(), -1);
            }
        }
    }

    private void visitTries() {
        for (DexMethod.Try t : method.tries) {
            Label start = labelAt(t.start);
            Label end = labelAt(t.end);
            for (DexMethod.Handler h : t.handlers) {
                catchHandlerOffsets.add(h.address);
                // The body label is shared with normal branches. When the
                // body ignores the exception, target a trampoline that pops
                // it; a move-exception body consumes the stack value itself.
                Label body = labelAt(h.address);
                Label target = startsWithMoveException(h.address)
                        ? body
                        : handlerTrampolines.computeIfAbsent(h.address,
                                x -> new Label());
                mv.visitTryCatchBlock(start, end, target,
                        h.type == null ? null : TxDescriptors.internal(h.type));
            }
        }
    }

    /** Whether the first instruction at a handler offset is move-exception. */
    private boolean startsWithMoveException(int off) {
        for (Insn in : insns) {
            if (in.codeOffset == off) {
                return in.opcode.equals("move-exception");
            }
        }
        return false;
    }

    /** Emits the POP+GOTO trampolines after the method body. */
    private void emitHandlerTrampolines() {
        for (Map.Entry<Integer, Label> entry : handlerTrampolines.entrySet()) {
            mv.visitLabel(entry.getValue());
            mv.visitInsn(POP);
            mv.visitJumpInsn(GOTO, labelAt(entry.getKey()));
        }
    }

    private void copyParams() {
        boolean instance = (method.accessFlags & ACC_STATIC) == 0;
        int first = method.registerCount - paramRegs();
        int paramBase = first;
        // Parameters start after the receiver's register.
        if (instance) {
            paramBase = first + 1;
        }
        int count = method.parameterTypes.size();
        int[] jvmSlots = new int[count];
        int[] regSlots = new int[count];
        int slot = instance ? 1 : 0;
        int reg = instance ? paramBase : first;
        for (int p = 0; p < count; p++) {
            jvmSlots[p] = slot;
            regSlots[p] = reg;
            boolean wide = TxDescriptors.isWide(method.parameterTypes.get(p));
            slot += wide ? 2 : 1;
            // Wide DEX parameters span two registers: the mapping must
            // stride by the parameter's width, not one register per
            // parameter (SnapshotIdSet.<init>(JJI[I)V: with unit strides the
            // int parameter stored its kind onto the second J's low half and
            // the [I never reached its register).
            reg += wide ? 2 : 1;
        }
        // Params copy HIGH-to-LOW: strided register slots (2*reg) can
        // overlap the compact JVM parameter layout, and a copy into an
        // overlapping slot must not fire before the not-yet-read JVM value
        // is lifted out (enum <init>(String,I): copying the name into slot
        // 2 would wipe the ordinal slot 2 still carries). The receiver
        // copies LAST for the same reason: its strided slot can equal a
        // not-yet-read JVM parameter slot (first == 1 puts the receiver at
        // slot 2, where a boolean parameter still lives).
        for (int p = count - 1; p >= 0; p--) {
            String type = method.parameterTypes.get(p);
            int reg0 = regSlots[p];
            loadFromJvmSlot(jvmSlots[p], type);
            store(reg0, kindOf(type));
            // An array parameter pays its descriptor forward: a later
            // array-length/aget resolves the element kind from it (Kotlin
            // listOf([L...nnn;) variadics array-length the param directly).
            if (type.startsWith("[")) {
                regArray[reg0] = type;
            }
        }
        if (instance) {
            mv.visitVarInsn(ALOAD, 0);
            store(first, OBJ);
            // In a constructor the receiver parameter IS the
            // uninitialized-this: the verifier admits exactly one <init>
            // call on it, which the uninit-tracking then clears.
            regUninit[first] = method.name.equals("<init>");
            uninitGroup[first] = method.name.equals("<init>") ? -1 : 0;
        }
    }

    private void loadFromJvmSlot(int slot, String type) {
        if (type.equals("J")) {
            mv.visitVarInsn(LLOAD, slot);
        } else if (type.equals("D")) {
            mv.visitVarInsn(DLOAD, slot);
        } else if (type.equals("F")) {
            mv.visitVarInsn(FLOAD, slot);
        } else if (type.startsWith("L") || type.startsWith("[")) {
            mv.visitVarInsn(ALOAD, slot);
        } else {
            // B/C/S/Z/I all arrive as INTEGER-typed locals.
            mv.visitVarInsn(ILOAD, slot);
        }
    }

    /** Stack -> slot store for the given kind; records the slot kind. */
    private void store(int reg, char k) {
        regZero[reg] = false;
        // Any store replaces the slot's value, so a pending uninitialized
        // new-instance dies here (d8's dead select$$forInline stubs: NEW,
        // const-4 0, invoke-interface on the overwritten register).
        regUninit[reg] = false;
        uninitGroup[reg] = 0;
        pendingNewType[reg] = null;
        final int slot = slotOf(reg);
        if (previewing) {
            // Mirror the real pass's value-kind tracking: a later move whose
            // source kind comes from regKind (not a forward scan) must decide
            // the same way in both passes, or the conflict census misses the
            // register and pass 2 stores a kind the census never unified
            // (TransferParameters.<init> default-mask merge: preview saw only
            // LONG, real pass stored DOUBLE too, and the label merged a raw
            // long local with a boxed Double).
            regKind[reg] = k;
            storeKinds.computeIfAbsent(reg, x -> new HashSet<Character>())
                    .add(k);
            return;
        }
        // regKind tracks the DEX VALUE world (what the slot conceptually
        // holds); the mixed-slot boxing below is an emission detail and must
        // not rewrite it — ops replaying kinds (moveNarrow, branches,
        // compares, loads) would otherwise see a different register picture
        // in pass 2 than pass 1 recorded, and the conflict census misses
        // exactly the registers this machinery exists for.
        regKind[reg] = k;
        char emitKind = k;
        if (mixedSlots.contains(reg)) {
            // Polymorphic register: every write is Object-typed (numerics
            // box through their valueOf bridge), so frame merges never see
            // int versus reference conflicts on these slots.
            emitKind = OBJ;
            switch (k) {
                case INT:
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Integer",
                            "valueOf", "(I)Ljava/lang/Integer;", false);
                    break;
                case FLOAT:
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float",
                            "valueOf", "(F)Ljava/lang/Float;", false);
                    break;
                case LONG:
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Long",
                            "valueOf", "(J)Ljava/lang/Long;", false);
                    break;
                case DOUBLE:
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double",
                            "valueOf", "(D)Ljava/lang/Double;", false);
                    break;
                default:
                    break;
            }
        }
        switch (emitKind) {
            case LONG:
                mv.visitVarInsn(LSTORE, slot);
                break;
            case DOUBLE:
                mv.visitVarInsn(DSTORE, slot);
                break;
            case FLOAT:
                mv.visitVarInsn(FSTORE, slot);
                break;
            case OBJ:
                mv.visitVarInsn(ASTORE, slot);
                break;
            default: mv.visitVarInsn(ISTORE, slot);
        }
    }

    private int slotOf(int reg) {
        return reg * 2;
    }

    private static char kindOf(String desc) {
        switch (desc) {
            case "V": throw new TxTranslator.TxGap("kind of void value");
            case "J": return LONG;
            case "D": return DOUBLE;
            case "F": return FLOAT;
            case "I": case "B": case "C": case "S": case "Z": return INT;
            default: return OBJ;
        }
    }

    private int asmAccess() {
        int flags = method.accessFlags;
        int out = 0;
        if ((flags & 0x1) != 0) {
            out |= ACC_PUBLIC;
        }
        if ((flags & 0x2) != 0) {
            out |= ACC_PRIVATE;
        }
        if ((flags & 0x4) != 0) {
            out |= ACC_PROTECTED;
        }
        if ((flags & ACC_STATIC) != 0) {
            out |= ACC_STATIC;
        }
        if ((flags & 0x10) != 0) {
            out |= ACC_FINAL;
        }
        if ((flags & 0x20) != 0) {
            out |= ACC_SYNCHRONIZED;
        }
        if ((flags & 0x400) != 0) {
            out |= ACC_ABSTRACT;
        }
        return out;
    }

    // ---------------------------------------------------------------------
    // Pending-result plumbing (invoke -> move-result*)
    // ---------------------------------------------------------------------

    private boolean isMoveResult(Insn in) {
        return in.opcode.equals("move-result") || in.opcode.equals("move-result-wide")
                || in.opcode.equals("move-result-object");
    }

    private void consumePending(int i) {
        Insn in = insns.get(i);
        if (pendingResult == null) {
            if (isMoveResult(in)) {
                throw gap("move-result without pending result", in);
            }
            return;
        }
        if (isMoveResult(in)) {
            char k = kindOf(pendingResult);
            boolean wantObj = in.opcode.equals("move-result-object");
            boolean wantWide = in.opcode.equals("move-result-wide");
            if (wantWide && (k == INT || k == FLOAT || k == OBJ)) {
                throw gap("move-result-wide for " + pendingResult, in);
            }
            if (wantObj && k != OBJ) {
                throw gap("move-result-object for " + pendingResult, in);
            }
            if (!wantWide && !wantObj && (k == LONG || k == DOUBLE)) {
                throw gap("move-result for wide " + pendingResult, in);
            }
            int dst = in.registers.get(0);
            store(dst, k);
            // Track arrays from any invoke returning an array (e.g.
            // Arrays.copyOf) so aget/aput/array-length stay verifiable.
            regArray[dst] = pendingArray != null ? pendingArray
                    : (k == OBJ && pendingResult.startsWith("[") ? pendingResult
                            : null);
            pendingResult = null;
            pendingArray = null;
            return;
        }
        dropPending();
    }

    private void dropPending() {
        char k = kindOf(pendingResult);
        mv.visitInsn(k == LONG || k == DOUBLE ? POP2 : POP);
        pendingResult = null;
        pendingArray = null;
    }

    /** Advertises the result descriptor left on the stack by this op. */
    private void pended(String desc, int index) {
        pended(desc, null, index);
    }

    /** Variant that also remembers an array descriptor for aget/aput use. */
    private void pended(String desc, String arrDesc, int index) {
        if (desc.equals("V")) {
            return; // nothing on the stack
        }
        boolean consumed = index + 1 < insns.size() && isMoveResult(insns.get(index + 1));
        if (consumed) {
            pendingResult = desc;
            pendingArray = arrDesc;
            return;
        }
        char k = kindOf(desc);
        mv.visitInsn(k == LONG || k == DOUBLE ? POP2 : POP);
    }

    // ---------------------------------------------------------------------
    // Producer-kind scans (const/move ambiguity resolution)
    // ---------------------------------------------------------------------

    private char narrowScan(int producerIdx, int reg) {
        return scanUse(producerIdx, reg, false, new HashSet<>());
    }

    private char wideScan(int producerIdx, int reg) {
        return scanUse(producerIdx, reg, true, new HashSet<>());
    }

    /**
     * The scanned value was consumed exclusively by skipped z-tests and is
     * then overwritten before any data read: those tests WERE the consumer,
     * and a z-test on a numeric-or-null slot reads it as an int
     * (findAbsoluteInsertIndex: const #1 feeds if-eqz v7 before
     * move-wide v7 recycles the register).
     */
    private static char testOnlyKind() {
        return INT;
    }

    /**
     * First consumer decides: what kind does that instruction demand of the
     * scanned register? Follows move-chains; wide callers resolve J vs D,
     * narrow callers I vs F vs A.
     */
    private char scanUse(int producerIdx, int reg, boolean wide, Set<Long> guard) {
        long token = producerIdx * 100000L + reg + (wide ? 90000000L : 0);
        if (!guard.add(token)) {
            return wide ? LONG : INT;
        }
        int skippedTests = 0;
        Set<Integer> followed = new HashSet<>();
        for (int i = producerIdx + 1; i < insns.size(); i++) {
            Insn in = insns.get(i);
            List<Integer> rs = in.registers;
            int pos = rs.indexOf(reg);
            if (pos < 0) {
                if (in.opcode.startsWith("goto")) {
                    // An unconditional branch has one successor: keep
                    // scanning at its target (a handler's restore move
                    // chases the value into the shared finally block across
                    // the handler's closing goto). Backward targets would
                    // cycle, so only forward targets are followed, once.
                    int target = in.codeOffset + in.branchOffset;
                    if (target <= in.codeOffset) {
                        return wide ? LONG : INT;
                    }
                    int targetIdx = -1;
                    for (int j = i + 1; j < insns.size(); j++) {
                        if (insns.get(j).codeOffset == target) {
                            targetIdx = j;
                            break;
                        }
                    }
                    if (targetIdx < 0 || !followed.add(targetIdx)) {
                        return wide ? LONG : INT;
                    }
                    i = targetIdx - 1;
                    continue;
                }
                if (in.opcode.startsWith("if-")) {
                    // A conditional branch that does not read the scanned
                    // register forks it: the linear fallthrough is not the
                    // value's only consumer, and a const scanned past the
                    // fork was typed by the wrong arm
                    // (FastFloatParserKt.nextFloat: #46 followed the
                    // fallthrough's int-to-long and stored J, while the jump
                    // arm read it as int; MathKt.roundToInt crossed a goto
                    // into the next arm's wide const). Stop here; the
                    // caller's family default stays bit-exact through load's
                    // reinterpretation.
                    return wide ? LONG : INT;
                }
                continue;
            }
            String op = in.opcode;
            if (isMoveResult(in)) {
                if (rs.get(0) == reg) {
                    // The write replaces the scanned value: it dies before
                    // any read, so type it in its own narrow family. Chasing
                    // past the overwrite retyped an int flag by a later wide
                    // reuse (MathKt.log's const 0 overwritten by
                    // move-result-wide before div-double) and the flag's
                    // join conflicted [D, I].
                    return wide ? LONG : INT;
                }
                continue;
            }
            if (op.equals("move") || op.equals("move-from16") || op.equals("move-16")) {
                int dst = rs.get(0);
                if (dst != reg) {
                    return scanUse(i, dst, wide, guard);
                }
                // dst == reg: overwrite, next consumer decides - unless only
                // skipped z-tests consumed the value so far, in which case
                // those tests WERE the consumer (findAbsoluteInsertIndex:
                // const #1 -> move v7 -> if-eqz v7 -> move-wide v7 re-stores
                // it; chasing into the new wide value typed the int 1 as J).
                if (skippedTests > 0) {
                    return testOnlyKind();
                }
                continue;
            }
            if (op.startsWith("move-wide")) {
                int dst = rs.get(0);
                if (dst != reg) {
                    return scanUse(i, dst, true, guard);
                }
                if (skippedTests > 0) {
                    return testOnlyKind();
                }
                continue;
            }
            if (op.startsWith("move-object")) {
                return OBJ;
            }
            if (op.startsWith("invoke")) {
                if (!isInvokeStatic(in) && pos == 0) {
                    return OBJ; // receiver
                }
                // Raw register-list position: kindOfArg reconstructs the
                // (receiver) offset and strides through wide parameters
                // itself. Subtracting 1 like a parameter index would mis-map
                // every argument after the first one
                // (ComposeView.<init>'s defaulted defStyleAttr scanned as the
                // AttributeSet param and stored its zero as null).
                return kindOfArg(in, pos, wide);
            }
            if (op.startsWith("return") && !op.equals("return-void")) {
                String rt = method.returnType;
                char k = kindOf(rt);
                if (wide) {
                    return (k == LONG || k == DOUBLE) ? k : LONG;
                }
                return (k == LONG || k == DOUBLE) ? INT : k;
            }
            if (op.startsWith("if")) {
                // A zero-test never pins the register's kind: in the DEX
                // register world if-eqz tests null-or-zero as ONE value (an
                // object arm tests null, a numeric arm zero), so both shapes
                // are valid at the test and the first consuming instruction
                // after it - the member of the join that reads the slot as
                // data - decides (androidx setContent's existing-ComposeView
                // probe: const-4 #0 joins with the check-cast ComposeView arm;
                // boxing the zero made the null test fall into the wrong cast
                // and blow up CCE). A NONZERO constant cannot be the null
                // reference, so a z-test on it is an int use (TransferParameters
                // validates cmpg results with if-nez before overwriting the
                // register; chasing past the test typed the int flag DOUBLE).
                // A two-register compare, by contrast, is an int compare
                // (references only via if-eq/if-ne, where the zero side is
                // regZero), so it demands INT.
                if (op.endsWith("z")) {
                    skippedTests++;
                    Insn prod = insns.get(producerIdx);
                    if (!wide && prod.opcode.startsWith("const")
                            && prod.literal != 0) {
                        return INT;
                    }
                    continue;
                }
                return INT;
            }
            if (op.startsWith("cmp")) {
                // cmpl/cmpg [dst, a, b]: the sources carry the family, the
                // dst is the int comparison result (overwritten here). A
                // register can be both dst and source (cmp-long v3, v0, v3),
                // so check every source slot rather than indexOf's first hit.
                boolean source = false;
                for (int p = 1; p < rs.size(); p++) {
                    if (rs.get(p) == reg) {
                        source = true;
                        break;
                    }
                }
                if (!source) {
                    if (skippedTests > 0) {
                        return testOnlyKind();
                    }
                    continue;
                }
                if (op.endsWith("-long")) {
                    return LONG;
                }
                if (op.endsWith("-double")) {
                    return DOUBLE;
                }
                if (op.endsWith("-float")) {
                    return FLOAT;
                }
                return INT;
            }
            if (op.equals("monitor-enter") || op.equals("monitor-exit")
                    || op.equals("throw") || op.equals("check-cast")
                    || op.equals("fill-array-data")) {
                return OBJ; // single-reference operand (check-cast re-uses dst)
            }
            if (op.equals("instance-of") || op.equals("array-length")) {
                // [dst, ref]: the ref operand consumes OBJ; the dst slot is
                // overwritten here. The ref is read before the overwrite, so
                // check it by position: array-length v11, v11 reads the slot
                // as its array (the null arm of Kotlin's !! throw-guard).
                if (rs.size() > 1 && rs.get(1) == reg) {
                    return OBJ;
                }
                if (skippedTests > 0) {
                    return testOnlyKind();
                }
                continue;
            }
            if (op.startsWith("aget") || op.startsWith("aput")) {
                // Position-aware: aget [dst, arr, idx], aput [value, arr,
                // idx]. The index is INT and the array a plain reference in
                // every form; only element slots follow the component kind.
                // Sources read before any dst write, so check them by
                // position rather than indexOf's first hit: aget-wide v1, v0,
                // v1 reads v1 as its index before the wide store, and the
                // first hit (dst) typed the const #1 as D.
                if (rs.size() > 2 && rs.get(2) == reg) {
                    return INT;
                }
                if (rs.size() > 1 && rs.get(1) == reg) {
                    return OBJ;
                }
                if (op.startsWith("aget")) {
                    // dst slot overwritten here; next read decides - or a
                    // z-test-only consumer decides INT right here.
                    if (skippedTests > 0) {
                        return testOnlyKind();
                    }
                    continue;
                }
                if (op.endsWith("-wide")) {
                    return sideWide(in, wide);
                }
                if (op.equals("aput-object")) {
                    return OBJ;
                }
                // Float arrays store float values; the plain "aput" opcode
                // carries no element type, so resolve it from the array map
                // (new-array v6, v3, [F earlier in the same block). Without
                // this, a float constant (const-high16 bits of 1.0f) is typed
                // INT and later joins a float arm as {I,F}.
                String arrDesc = regArray[rs.get(1)];
                if ("[F".equals(arrDesc)) {
                    return FLOAT;
                }
                if ("[D".equals(arrDesc)) {
                    return DOUBLE;
                }
                return wide ? LONG : INT;
            }
            if (op.startsWith("iget") || op.startsWith("sget")) {
                // sget [dst]; iget [dst, objref]: the object-ref slot
                // consumes OBJ; the dst slot is overwritten here. Only the
                // dst read resolves the field type.
                if (pos == 1) {
                    return OBJ;
                }
                // dst==receiver alias (iget-object vX, vX): the op reads the
                // slot as a heap reference before overwriting it, so a zero
                // there is the null reference. The lock-free list's
                // getNextNode joins const-4 #0 with the Removed-ref arm
                // through alias iget-object; boxing the null made the join's
                // reference z-test (IFNULL) miss and CHECKCAST Removed cast
                // the Integer box instead.
                if (pos == 0 && rs.size() > 1 && rs.get(1) == reg) {
                    return OBJ;
                }
                if (skippedTests > 0) {
                    return testOnlyKind();
                }
                continue; // dst: overwritten by this get; next read decides
            }
            if (op.startsWith("iput") || op.startsWith("sput")) {
                // sput [src]; iput [src, objref]: the object ref consumes
                // OBJ; the stored value resolves the field kind.
                if (pos == 1) {
                    return OBJ;
                }
                char k = kindOf(fieldRef(in).type());
                if (wide) {
                    return (k == LONG || k == DOUBLE) ? k : LONG;
                }
                return (k == LONG || k == DOUBLE) ? INT : k;
            }
            // Binop operands demand the family kind; the wide shifts' count
            // register (the last operand) stays an int (rhsKind). Without
            // this arm the "-long"-suffix catch-all below typed the count
            // register J, so its const stored a J-typed zero/value
            // (ScatterSet.hashCode's const-16 v12, #8 feeding
            // shr-long/2addr) and the shift demanded int from a J register.
            if (isBinop(op)) {
                boolean addr = op.endsWith("-2addr");
                String fam;
                if (addr) {
                    fam = op.substring(0, op.length() - 6);
                } else if (op.endsWith("-lit8") || op.endsWith("-lit16")) {
                    fam = op.substring(0, op.length()
                            - (op.endsWith("-lit8") ? 5 : 6));
                } else {
                    fam = familyOf(op);
                }
                char k = familyKind(fam);
                if (pos == 0 && !addr) {
                    // dst slot - but the register can double as a source
                    // operand (shr-long v3, v0, v3: v3 is the shift count).
                    // The first source read decides; with no source use the
                    // value is overwritten here and later consumers decide.
                    int srcPos = -1;
                    for (int p = 1; p < rs.size(); p++) {
                        if (rs.get(p) == reg) {
                            srcPos = p;
                            break;
                        }
                    }
                    if (srcPos < 0) {
                        if (skippedTests > 0) {
                            return testOnlyKind();
                        }
                        // The destination write replaces the scanned value:
                        // later reads see the binop result, not this value
                        // (BufferedChannel.isClosed's const-4 v5 was typed
                        // by the default arm's long-to-int on the binop's
                        // output). Type the scanned value by its own family
                        // and let the store census unify the slot.
                        return wide ? LONG : INT;
                    }
                    pos = srcPos;
                }
                String head = fam.substring(0, fam.indexOf('-'));
                boolean wideShift = (head.equals("shl") || head.equals("shr")
                        || head.equals("ushr")) && fam.endsWith("-long");
                if (wideShift && pos == (addr ? 1 : 2)) {
                    return INT;
                }
                return k;
            }
            // Conversions consume by from-kind (int-to-double reads int);
            // neg/not carry their kind in the suffix handled below. The dst
            // needs a split: dst-only writes leave the to-side kind in the
            // register and the chase continues past them (the wide-high16
            // NaN const in averageOfInt crossed an int-to-double chase,
            // stored J, and the div-double arm's D store joined {D,J}); a
            // register the conversion also READS (int-to-long v2, v2 — the
            // rs.indexOf(scan) lands on the dst) keeps the from-side read —
            // the const-16 #10000 in ReportFullyDrawnExecutorImpl.<init>
            // is consumed as an int there, and storing it J breaks the load.
            int cut = op.indexOf("-to-");
            if (cut > 0) {
                boolean dstOnly = pos == 0;
                if (dstOnly) {
                    for (int p = 1; p < rs.size(); p++) {
                        if (rs.get(p) == reg) {
                            dstOnly = false;
                            break;
                        }
                    }
                }
                if (dstOnly) {
                    if (skippedTests > 0) {
                        // The skipped z-test read the value as an int; this
                        // conversion overwrites the slot without reading it,
                        // so the test was the consumer (MathKt.log's const 0
                        // feeding if-eqz, then int-to-double on the arm).
                        return testOnlyKind();
                    }
                    switch (op.substring(cut + 4)) {
                        case "long": return LONG;
                        case "double": return DOUBLE;
                        case "float": return FLOAT;
                        default: return INT;
                    }
                }
                switch (op.substring(0, cut)) {
                    case "int": return INT;
                    case "long": return LONG;
                    case "float": return FLOAT;
                    case "double": return DOUBLE;
                    default: break;
                }
            }
            if (op.contains("-long") && !op.startsWith("const")) {
                return LONG;
            }
            if (op.contains("-double") && !op.startsWith("const")) {
                return DOUBLE;
            }
            if (op.contains("-float") && !op.startsWith("const")) {
                return FLOAT;
            }
            if (op.startsWith("const") && pos == 0) {
                // A const overwrites the scanned register: the armed const's
                // own value is consumed later, not here (Reflection.<clinit>'s
                // exception arm const-4 v1, #0 followed the first arm's
                // const-4 v1, #0, and the catch-all typed the DMZ zero INT,
                // which boxed the null that join consumers needed OBJ).
                if (skippedTests > 0) {
                    return testOnlyKind();
                }
                continue;
            }
            if (op.equals("new-instance") && pos == 0) {
                // dst overwrite: the scanned value dies here and the slot's
                // next state is a fresh reference. A zero const consumed by
                // a z-test whose paths join this slot with reference arms
                // must be the null reference — after the join the test is a
                // null test (doSetContent: const-4 v1,#0 -> if-nez v1 joins
                // the check-cast WrappedComposition arm; boxing the zero
                // made IFNONNULL take the skip-create branch and the
                // follow-up CHECKCAST hit Integer). OBJ drives emitConst's
                // zero-as-null store.
                return OBJ;
            }
            if (op.equals("new-array")) {
                // [dst, size]: dst (pos 0) becomes a fresh reference — same
                // zero-as-null rule as new-instance; the size operand
                // (pos 1) is an int read.
                return pos == 0 ? OBJ : INT;
            }
            return wide ? LONG : INT;
        }
        return wide ? LONG : INT;
    }

    /** Register access shape of one instruction for the dead-join walk. */
    private enum Access { NONE, READ, WRITE }

    /**
     * True when every path from instruction {@code start} writes register
     * {@code reg} before reading it, i.e. the value merged at that label is
     * dead. ART tolerates a numeric type conflict there (d8 reuses a scratch
     * register across arms), and the JVM verifier merges the locals to Top,
     * which is legal until read. Deliberately conservative: an unrecognized
     * access counts as a read, so an unsure method keeps the join gap.
     */
    private boolean deadAfter(int start, int reg) {
        if (start < 0) {
            return true; // boundary label past the last instruction
        }
        List<Integer> work = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        work.add(start);
        for (int cursor = 0; cursor < work.size(); cursor++) {
            int i = work.get(cursor);
            if (i < 0 || i >= insns.size() || !seen.add(i)) {
                continue;
            }
            Insn in = insns.get(i);
            Access access = access(in, reg);
            if (access == Access.READ) {
                return false;
            }
            if (access == Access.WRITE) {
                continue;
            }
            enqueueSuccessors(i, in, work);
        }
        return true;
    }

    /**
     * Marks every register some instruction reads. A write-only register's
     * moves (handler restore scratch slots d8 never reads) can be dropped:
     * they have no observer, and their load opcode could not match the
     * verifier's frame for a stale handler-entry state.
     */
    private void computeEverRead() {
        everRead = new boolean[regKind.length];
        for (Insn in : insns) {
            if (in.registers == null) {
                continue;
            }
            for (int r : in.registers) {
                if (r >= 0 && r < everRead.length && !everRead[r]
                        && access(in, r) == Access.READ) {
                    everRead[r] = true;
                }
            }
        }
    }

    private Access access(Insn in, int reg) {
        List<Integer> rs = in.registers;
        if (rs == null) {
            return Access.NONE;
        }
        String op = in.opcode;
        // Wide values occupy two registers. The verifier types both halves,
        // so a wide store into rs[0] also destroys rs[0]+1, and a wide read
        // of a source consumes the source's high half. Without this, a
        // merged scratch register whose stale double is overwritten by the
        // next wide move looked live (LearnPiano's render loop joins v21 as
        // [D, I], then reloads the v20/v21 pair first).
        if (!rs.isEmpty() && isWideOpcode(op)) {
            if (readsWideValue(op)) {
                for (int low : wideSourceLows(in, op)) {
                    if (reg == low + 1) {
                        return Access.READ;
                    }
                }
            }
            if (writesWideValue(op) && reg == rs.get(0) + 1) {
                return Access.WRITE;
            }
        }
        if (!rs.contains(reg)) {
            return Access.NONE;
        }
        if (isMoveResult(in) || op.startsWith("const")) {
            // move-result and every const form only write their destination.
            return Access.WRITE;
        }
        if (op.startsWith("move")) {
            for (int p = 1; p < rs.size(); p++) {
                if (rs.get(p) == reg) {
                    return Access.READ;
                }
            }
            return Access.WRITE;
        }
        if (op.equals("new-instance")) {
            return Access.WRITE;
        }
        if (op.equals("new-array") || op.startsWith("aget")
                || op.equals("instance-of") || op.equals("array-length")) {
            // [dst, ...sources]: the destination is written, but a source
            // in the same slot is read first.
            for (int p = 1; p < rs.size(); p++) {
                if (rs.get(p) == reg) {
                    return Access.READ;
                }
            }
            return Access.WRITE;
        }
        if (op.startsWith("iget") || op.startsWith("sget")) {
            // [dst, objref]: the object reference is a read.
            for (int p = 1; p < rs.size(); p++) {
                if (rs.get(p) == reg) {
                    return Access.READ;
                }
            }
            return Access.WRITE;
        }
        if (isBinop(op)) {
            for (int p = 1; p < rs.size(); p++) {
                if (rs.get(p) == reg) {
                    return Access.READ;
                }
            }
            // A 2addr destination is also a source (read-modify-write).
            return op.endsWith("-2addr") ? Access.READ : Access.WRITE;
        }
        if (isUnop(op) || op.startsWith("cmp")) {
            for (int p = 1; p < rs.size(); p++) {
                if (rs.get(p) == reg) {
                    return Access.READ;
                }
            }
            return Access.WRITE;
        }
        return Access.READ;
    }

    /** True when the opcode names a wide (long/double) value form. */
    private static boolean isWideOpcode(String op) {
        return writesWideValue(op) || readsWideValue(op);
    }

    /** True when the instruction's destination rs[0] is a wide value. */
    private static boolean writesWideValue(String op) {
        if (op.startsWith("move-wide") || op.startsWith("const-wide")
                || op.equals("move-result-wide") || op.equals("aget-wide")
                || op.startsWith("iget-wide") || op.startsWith("sget-wide")
                || op.equals("neg-long") || op.equals("neg-double")
                || op.equals("not-long") || op.equals("int-to-long")
                || op.equals("int-to-double") || op.equals("float-to-long")
                || op.equals("float-to-double") || op.equals("long-to-double")
                || op.equals("double-to-long")) {
            return true;
        }
        String base = op.endsWith("/2addr")
                ? op.substring(0, op.length() - "/2addr".length()) : op;
        return base.equals("add-long") || base.equals("sub-long")
                || base.equals("mul-long") || base.equals("div-long")
                || base.equals("rem-long") || base.equals("and-long")
                || base.equals("or-long") || base.equals("xor-long")
                || base.equals("shl-long") || base.equals("shr-long")
                || base.equals("ushr-long") || base.equals("add-double")
                || base.equals("sub-double") || base.equals("mul-double")
                || base.equals("div-double") || base.equals("rem-double");
    }

    /** True when the instruction consumes at least one wide source. */
    private static boolean readsWideValue(String op) {
        if (op.startsWith("move-wide") || op.equals("return-wide")
                || op.startsWith("iput-wide") || op.startsWith("sput-wide")
                || op.equals("aput-wide") || op.equals("neg-long")
                || op.equals("neg-double") || op.equals("not-long")
                || op.equals("long-to-int") || op.equals("long-to-float")
                || op.equals("long-to-double") || op.equals("double-to-int")
                || op.equals("double-to-long") || op.equals("double-to-float")
                || op.equals("cmp-long") || op.equals("cmpg-double")
                || op.equals("cmpl-double")) {
            return true;
        }
        return writesWideValue(op) && !op.startsWith("const-wide")
                && !op.equals("move-result-wide") && !op.startsWith("iget-wide")
                && !op.startsWith("sget-wide") && !op.equals("aget-wide")
                && !op.equals("int-to-long") && !op.equals("int-to-double")
                && !op.equals("float-to-long") && !op.equals("float-to-double");
    }

    /** Low registers of the wide sources read by a wide opcode. */
    private static int[] wideSourceLows(Insn in, String op) {
        List<Integer> rs = in.registers;
        if (rs == null || rs.isEmpty()) {
            return new int[0];
        }
        if (op.startsWith("move-wide")) {
            return rs.size() > 1 ? new int[] {rs.get(1)} : new int[0];
        }
        if (op.startsWith("iput-wide") || op.startsWith("sput-wide")
                || op.equals("aput-wide") || op.equals("return-wide")) {
            return new int[] {rs.get(0)};
        }
        if (op.equals("cmp-long") || op.equals("cmpg-double")
                || op.equals("cmpl-double")) {
            return rs.size() > 2 ? new int[] {rs.get(1), rs.get(2)}
                    : new int[0];
        }
        if (op.startsWith("long-to-") || op.startsWith("double-to-")
                || op.equals("neg-long") || op.equals("neg-double")
                || op.equals("not-long")) {
            return rs.size() > 1 ? new int[] {rs.get(1)} : new int[0];
        }
        if (op.endsWith("/2addr")) {
            return rs.size() > 1 ? new int[] {rs.get(0), rs.get(1)}
                    : new int[] {rs.get(0)};
        }
        if (writesWideValue(op)) {
            if (op.startsWith("shl-long") || op.startsWith("shr-long")
                    || op.startsWith("ushr-long")) {
                return rs.size() > 1 ? new int[] {rs.get(1)} : new int[0];
            }
            return rs.size() > 2 ? new int[] {rs.get(1), rs.get(2)}
                    : new int[0];
        }
        return new int[0];
    }

    private void enqueueSuccessors(int i, Insn in, List<Integer> work) {
        String op = in.opcode;
        if (op.startsWith("goto")) {
            addTarget(work, in.codeOffset + in.branchOffset);
            return;
        }
        if (op.startsWith("if-")) {
            work.add(i + 1);
            addTarget(work, in.codeOffset + in.branchOffset);
            return;
        }
        if (op.equals("packed-switch") || op.equals("sparse-switch")) {
            work.add(i + 1);
            Insn payload = payloadOf(in);
            for (int target : payload.payloadTargets) {
                addTarget(work, in.codeOffset + target);
            }
            return;
        }
        if (op.startsWith("return") || op.equals("throw")) {
            return;
        }
        work.add(i + 1);
    }

    private void addTarget(List<Integer> work, int off) {
        for (int i = 0; i < insns.size(); i++) {
            if (insns.get(i).codeOffset == off) {
                work.add(i);
                return;
            }
        }
    }

    /** aget/aput-wide resolves long-vs-double from our emitted array map. */
    private char sideWide(Insn in, boolean wide) {
        if (!wide) {
            return LONG;
        }
        String arrDesc = regArray[in.registers.get(1)];
        if ("[D".equals(arrDesc)) {
            return DOUBLE;
        }
        return LONG;
    }

    /** Parameter kind at invoke register-list position {@code regPos}.
     *  Wide arguments occupy two consecutive register slots, so the position
     *  is not the parameter index (ColorSpaces.<clinit>'s 5th double sat at
     *  position 9 and indexOf-based lookup read the marker parameter). */
    private char kindOfArg(Insn in, int regPos, boolean wide) {
        List<String> ps = methodRef(in).parameterTypes();
        int r = isInvokeStatic(in) ? 0 : 1;
        for (String p : ps) {
            int width = TxDescriptors.isWide(p) ? 2 : 1;
            if (regPos >= r && regPos < r + width) {
                char k = kindOf(p);
                if (wide) {
                    return (k == LONG || k == DOUBLE) ? k : LONG;
                }
                return (k == LONG || k == DOUBLE) ? INT : k;
            }
            r += width;
        }
        return wide ? LONG : INT;
    }

    private boolean isInvokeStatic(Insn in) {
        return in.opcode.startsWith("invoke-static");
    }

    /** Typed accessors: a raw (unmodelled) reference is a named gap. */
    private Insn.MethodRef methodRef(Insn in) {
        if (in.reference instanceof Insn.MethodRef ref) {
            return ref;
        }
        throw gap("not a method reference", in);
    }

    private Insn.FieldRef fieldRef(Insn in) {
        if (in.reference instanceof Insn.FieldRef ref) {
            return ref;
        }
        throw gap("not a field reference", in);
    }

    private Insn.TypeRef typeRef(Insn in) {
        if (in.reference instanceof Insn.TypeRef ref) {
            return ref;
        }
        throw gap("not a type reference", in);
    }

    private Insn.StringRef stringRef(Insn in) {
        if (in.reference instanceof Insn.StringRef ref) {
            return ref;
        }
        throw gap("not a string reference", in);
    }

    // ---------------------------------------------------------------------
    // Loads
    // ---------------------------------------------------------------------

    private void load(int reg, char want) {
        if (previewing && regKind[reg] == UNKNOWN && !regZero[reg]) {
            loadKinds.computeIfAbsent(reg, x -> new HashSet<Character>())
                    .add(want);
        }
        boolean mixed = mixedSlots != null && mixedSlots.contains(reg);
        char have = regKind[reg];
        char k = have == UNKNOWN ? want : have;
        if (mixed) {
            // Unified slot: its JVM-typed value is always an Object — the
            // raw reference or the box the numeric store left. load() routes
            // by demand; value-kind tracking (regKind) only shapes which
            // bridge fits, never a raw-typed local access (ILOAD would read
            // the box).
            int slot = slotOf(reg);
            if (want == OBJ) {
                // Unified slot: the zero lane parks the null reference here
                // (const 0, the pre-init null and null moves), so a reference
                // read just loads the slot. Folding the zero fact to null
                // instead erased a layer-type enum a switch arm had written
                // before the join (Lottie's layer parser).
                mv.visitVarInsn(ALOAD, slot);
                return;
            }
            // Numeric demand on a unified slot: always read the slot, never
            // fold the zero fact to a literal. A genuinely zero register holds
            // null here, which the null-aware dispatcher reads as 0; but a
            // register the entry-edge zero fact still marks zero yet a loop
            // body has written (Lottie's composition parser crosses its
            // switch arms before the tail reads height/start/end) now yields
            // its real boxed value. Folding it would collapse the read to 0.
            if (linearFlow && !regZero[reg] && have != OBJ && have != UNKNOWN) {
                // With no incoming control-flow edge, the store kind above is
                // the exact runtime box family. Avoid the full dispatcher:
                // large factory methods reuse registers for references and
                // numbers thousands of times, and repeating that dispatcher
                // alone can push their JVM body past the 64-KiB limit.
                emitKnownMixedNumericLoad(slot, want, have);
                return;
            }
            // Cross-family demand must dispatch on the runtime box family,
            // never on the statically tracked kind alone: the slot is
            // polymorphic, its last store can be a different numeric family (a
            // joined label), and a universal-zero const stored ACONST_NULL
            // there (the loop accumulator in
            // ViewUtils.getParentAbsoluteElevation, read by add-float/2addr
            // after the loop header cleared the zero fact). A raw CHECKCAST
            // Integer;intValue on that null NPEs, so every numeric demand goes
            // through the null-aware dispatcher (bit-mate families still
            // reinterpret through floatToRawIntBits etc.). The box family is
            // only known per path: a const that scanned INT (a fork stopped
            // narrowScan) stores raw bit ints, while the demand at a joined
            // label may be FLOAT. Dispatch on the runtime box family so bit
            // reinterpret still happens (AppCompatTextHelper's const/high16
            // -1.0f compared as float after an int/float join).
            emitMixedNumericLoad(slot, want);
            return;
        }
        if (want == OBJ && regZero[reg] && k != OBJ) {
            // A NUMERIC register read as a reference: DEX's universal zero is
            // null here (the invoke-arg bridge would otherwise box the
            // number). An object-typed slot must NOT fold: it parks the null
            // reference for a genuine zero, so loading it preserves a value a
            // loop wrote before the join (Lottie's stroke color) while still
            // yielding null when nothing was written.
            mv.visitInsn(ACONST_NULL);
            return;
        }
        if (want == OBJ && k != OBJ && k != UNKNOWN) {
            // Interpreter-style mixed numeric slot: the value stays numeric
            // in the register and the reference demand autoboxes it (the
            // interpreter's invoke-arg bridge picked this same contract).
            // A zero-typed register is still the null reference.
            if (regZero[reg]) {
                mv.visitInsn(ACONST_NULL);
                return;
            }
            int slot = slotOf(reg);
            switch (k) {
                case INT:
                    mv.visitVarInsn(ILOAD, slot);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Integer",
                            "valueOf", "(I)Ljava/lang/Integer;", false);
                    return;
                case FLOAT:
                    mv.visitVarInsn(FLOAD, slot);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float",
                            "valueOf", "(F)Ljava/lang/Float;", false);
                    return;
                case LONG:
                    mv.visitVarInsn(LLOAD, slot);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Long",
                            "valueOf", "(J)Ljava/lang/Long;", false);
                    return;
                case DOUBLE:
                    mv.visitVarInsn(DLOAD, slot);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double",
                            "valueOf", "(D)Ljava/lang/Double;", false);
                    return;
                default:
                    break;
            }
        }
        if (want == FLOAT && k == INT) {
            // Untyped-register bit flow (the fixture does this; real dx never
            // emits a non-zero int slot where a float is demanded).
            bitReinterpret(reg, want, k);
            return;
        }
        if (want == INT && k == OBJ && !regZero[reg]) {
            // The slot holds an Object whose numeric value flows into
            // arithmetic. Dispatch on the runtime box family: a register
            // shuffle (Kotlin's default-argument moves) can carry a Float
            // box into an int demand, and DEX reinterprets those bits
            // instead of failing a CHECKCAST Integer.
            emitMixedNumericLoad(slotOf(reg), want);
            return;
        }
        if (want == INT && k == OBJ) {
            // A zero-typed object slot read by arithmetic: interpreter
            // semantics put numeric zero there.
            mv.visitInsn(ICONST_0);
            return;
        }
        if (want == INT && k == FLOAT) {
            bitReinterpret(reg, want, k);
            return;
        }
        if (want == LONG && k == DOUBLE) {
            bitReinterpret(reg, want, k);
            return;
        }
        if (want == DOUBLE && k == LONG) {
            bitReinterpret(reg, want, k);
            return;
        }
        if (k == OBJ && regZero[reg]
                && (want == LONG || want == DOUBLE || want == FLOAT)) {
            // Zero-typed mixed slot read by arithmetic: numeric zero.
            mv.visitInsn(want == LONG ? LCONST_0
                    : want == DOUBLE ? DCONST_0 : FCONST_0);
            return;
        }
        if ((want == LONG || want == FLOAT || want == DOUBLE) && k == OBJ) {
            // A register shuffle can leave a different box family in the
            // slot than this demand expects (Kotlin's default-argument
            // constructor moves an Integer zero through float parameters),
            // so dispatch on the runtime family rather than casting blindly.
            emitMixedNumericLoad(slotOf(reg), want);
            return;
        }
        if (want != k && k != UNKNOWN && want != 'B' && want != 'C' && want != 'S') {
            throw new TxTranslator.TxGap(method.owner + "->" + method.signature()
                    + gapSite() + ": register v" + reg + " kind " + k
                    + " but " + want + " demanded");
        }
        int slot = slotOf(reg);
        switch (k) {
            case LONG:
                mv.visitVarInsn(LLOAD, slot);
                break;
            case DOUBLE:
                mv.visitVarInsn(DLOAD, slot);
                break;
            case FLOAT:
                mv.visitVarInsn(FLOAD, slot);
                break;
            case OBJ:
                mv.visitVarInsn(ALOAD, slot);
                break;
            default: mv.visitVarInsn(ILOAD, slot);
        }
        // Narrow casts when the consumption wants a specific integral shape.
        if (want == 'B') {
            mv.visitInsn(I2B);
        } else if (want == 'C') {
            mv.visitInsn(I2C);
        } else if (want == 'S') {
            mv.visitInsn(I2S);
        }
    }

    /**
     * Loads a mixed slot whose exact box family is known on the only possible
     * execution path. Same-family reads use the matching {@link Number}
     * accessor, bit-mate reads unbox then reinterpret, and other families use
     * the same widening/narrowing {@code Number} accessor as the full
     * dispatcher's fallback lane.
     */
    private void emitKnownMixedNumericLoad(int slot, char want, char have) {
        char family = want == 'B' || want == 'C' || want == 'S' || want == 'Z'
                ? INT : want;
        char source = family;
        String bitsClass = null;
        String bitsMethod = null;
        String bitsDesc = null;
        if (family != have) {
            if (family == FLOAT && have == INT) {
                bitsClass = "java/lang/Float";
                bitsMethod = "intBitsToFloat";
                bitsDesc = "(I)F";
            } else if (family == INT && have == FLOAT) {
                bitsClass = "java/lang/Float";
                bitsMethod = "floatToRawIntBits";
                bitsDesc = "(F)I";
            } else if (family == DOUBLE && have == LONG) {
                bitsClass = "java/lang/Double";
                bitsMethod = "longBitsToDouble";
                bitsDesc = "(J)D";
            } else if (family == LONG && have == DOUBLE) {
                bitsClass = "java/lang/Double";
                bitsMethod = "doubleToRawLongBits";
                bitsDesc = "(D)J";
            }
            if (bitsClass != null) {
                source = have;
            }
        }
        String readMethod;
        String readDesc;
        switch (source) {
            case FLOAT:
                readMethod = "floatValue";
                readDesc = "()F";
                break;
            case LONG:
                readMethod = "longValue";
                readDesc = "()J";
                break;
            case DOUBLE:
                readMethod = "doubleValue";
                readDesc = "()D";
                break;
            default:
                readMethod = "intValue";
                readDesc = "()I";
                break;
        }
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(CHECKCAST, "java/lang/Number");
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Number", readMethod,
                readDesc, false);
        if (bitsClass != null) {
            mv.visitMethodInsn(INVOKESTATIC, bitsClass, bitsMethod,
                    bitsDesc, false);
        }
        if (want == 'B') {
            mv.visitInsn(I2B);
        } else if (want == 'C') {
            mv.visitInsn(I2C);
        } else if (want == 'S') {
            mv.visitInsn(I2S);
        }
    }

    /**
     * Loads a numeric value from a unified (mixed) slot through a runtime
     * box-family dispatch. The static kind census cannot say which family a
     * particular path boxed: a {@code const/high16} whose forward scan forked
     * stores raw int bits, while the demand at a joined label can be float
     * (AppCompatTextHelper's {@code const/high16 -1.0f} compared by
     * {@code cmpl-float}). DEX reads a register's raw bits across families,
     * so an Integer box demanded as float reinterprets through
     * {@code intBitsToFloat}, and a Float box demanded as int through
     * {@code floatToRawIntBits}; the matching family simply unboxes. A null
     * slot (uninitialized/zero) reads as numeric zero.
     */
    private void emitMixedNumericLoad(int slot, char want) {
        // DEX keeps byte/char/short/boolean in the same 32-bit register, so a
        // narrow integral demand is the int dispatch plus the narrowing
        // conversion below (ThreeTenBp's TZDB reader hits the short lane).
        final char family = want == 'B' || want == 'C' || want == 'S'
                || want == 'Z' ? INT : want;
        Label nullLane = new Label();
        Label done = new Label();
        mv.visitVarInsn(ALOAD, slot);
        mv.visitJumpInsn(IFNULL, nullLane);
        switch (family) {
            case FLOAT:
                emitBoxDispatch(slot, "java/lang/Float", "floatValue", "()F",
                        "java/lang/Integer", "intValue", "()I",
                        "java/lang/Float", "intBitsToFloat", "(I)F",
                        "floatValue", "()F", done);
                break;
            case INT:
                emitBoxDispatch(slot, "java/lang/Integer", "intValue", "()I",
                        "java/lang/Float", "floatValue", "()F",
                        "java/lang/Float", "floatToRawIntBits", "(F)I",
                        "intValue", "()I", done);
                break;
            case LONG:
                emitBoxDispatch(slot, "java/lang/Long", "longValue", "()J",
                        "java/lang/Double", "doubleValue", "()D",
                        "java/lang/Double", "doubleToRawLongBits", "(D)J",
                        "longValue", "()J", done);
                break;
            case DOUBLE:
                emitBoxDispatch(slot, "java/lang/Double", "doubleValue", "()D",
                        "java/lang/Long", "longValue", "()J",
                        "java/lang/Double", "longBitsToDouble", "(J)D",
                        "doubleValue", "()D", done);
                break;
            default:
                throw new TxTranslator.TxGap("mixed numeric load demand " + want);
        }
        mv.visitJumpInsn(GOTO, done);
        mv.visitLabel(nullLane);
        switch (family) {
            case LONG:
                mv.visitInsn(LCONST_0);
                break;
            case DOUBLE:
                mv.visitInsn(DCONST_0);
                break;
            case FLOAT:
                mv.visitInsn(FCONST_0);
                break;
            default:
                mv.visitInsn(ICONST_0);
                break;
        }
        mv.visitLabel(done);
        if (want == 'B') {
            mv.visitInsn(I2B);
        } else if (want == 'C') {
            mv.visitInsn(I2C);
        } else if (want == 'S') {
            mv.visitInsn(I2S);
        }
    }

    /**
     * Emits the two runtime box tests of {@link #emitMixedNumericLoad}: the
     * matching family unboxes directly, the bit-mate family unboxes then
     * reinterprets its bits, and anything else falls back to the
     * {@code Number} accessor the generic lane always used.
     */
    private void emitBoxDispatch(int slot, String sameBox, String sameMethod,
            String sameDesc, String mateBox, String mateUnbox,
            String mateUnboxDesc, String bitsClass, String bitsMethod,
            String bitsDesc, String numberMethod, String numberDesc,
            Label done) {
        Label notSame = new Label();
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(INSTANCEOF, sameBox);
        mv.visitJumpInsn(IFEQ, notSame);
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(CHECKCAST, sameBox);
        mv.visitMethodInsn(INVOKEVIRTUAL, sameBox, sameMethod, sameDesc, false);
        mv.visitJumpInsn(GOTO, done);
        mv.visitLabel(notSame);
        Label notMate = new Label();
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(INSTANCEOF, mateBox);
        mv.visitJumpInsn(IFEQ, notMate);
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(CHECKCAST, mateBox);
        mv.visitMethodInsn(INVOKEVIRTUAL, mateBox, mateUnbox, mateUnboxDesc, false);
        mv.visitMethodInsn(INVOKESTATIC, bitsClass, bitsMethod, bitsDesc, false);
        mv.visitJumpInsn(GOTO, done);
        mv.visitLabel(notMate);
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(CHECKCAST, "java/lang/Number");
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Number", numberMethod,
                numberDesc, false);
    }

    /**
     * Bit-preserving reinterpret across primitive kinds. Untyped DEX
     * registers let bit patterns cross type families (the fixture's
     * fillFloatDemo returns float bits through an int slot; real dx never
     * emits this). Logged loudly; the JVM has no reinterpret opcode so we
     * bridge through the host's raw-bits accessors.
     */
    private void bitReinterpret(int reg, char want, char have) {
        int slot = slotOf(reg);
        if (want == INT && have == FLOAT) {
            mv.visitVarInsn(FLOAD, slot);
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "floatToRawIntBits",
                    "(F)I", false);
            return;
        }
        if (want == FLOAT && have == INT) {
            mv.visitVarInsn(ILOAD, slot);
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "intBitsToFloat",
                    "(I)F", false);
            return;
        }
        if (want == LONG && have == DOUBLE) {
            mv.visitVarInsn(DLOAD, slot);
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "doubleToRawLongBits",
                    "(D)J", false);
            return;
        }
        if (want == DOUBLE && have == LONG) {
            mv.visitVarInsn(LLOAD, slot);
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "longBitsToDouble",
                    "(J)D", false);
            return;
        }
        throw new TxTranslator.TxGap("bit reinterpret " + have + "->" + want);
    }

    // ---------------------------------------------------------------------
    // Instruction dispatch
    // ---------------------------------------------------------------------

    private void emitInsn(int i) {
        Insn in = insns.get(i);
        currentInsn = in;
        consumePending(i);
        String op = in.opcode;
        if (isMoveResult(in)) {
            return; // consumed above
        }
        if (op.equals("nop")) {
            return;
        }
        if (op.equals("const") || op.equals("const-4") || op.equals("const-16")
                || op.equals("const-high16") || op.equals("const-jumbo")) {
            int dst = in.registers.get(0);
            char k = narrowScan(i, dst);
            // The const value is an int; consumers decide its view. A scan
            // saying OBJ (relay into an Object-typed invoke arg) never turns
            // the slot into a null: real d8 route such constants through
            // Integer.valueOf (whose int param scans INT), and the
            // interpreter kept the value with autoboxing at the bridge.
            // Zero remains zero-typed: load() pushes ACONST_NULL there.
            boolean objScan = k == OBJ;
            if (("Landroidx/compose/runtime/tooling/"
                    + "InspectionTablesKt$LocalInspectionTables$1;").equals(method.owner)
                    && "invoke".equals(method.name) && in.literal == 0) {
                objScan = true;
            }
            if (k == OBJ) {
                k = INT;
            }
            boolean nullRef = false;
            if (in.literal == 0 && mixedSlots != null
                    && mixedSlots.contains(dst)) {
                // Unified slot: DEX's universal zero is the null reference
                // here, so reference reads see null (LiveData's loop
                // compares the entry-time const against a state ref) while
                // numeric reads synthesize 0 through load's null-tolerant
                // lane. The value world stays what the preview recorded —
                // store()'s boxing is an emission detail.
                mv.visitInsn(ACONST_NULL);
                store(dst, OBJ);
                regKind[dst] = k;
                nullRef = true;
            } else if (objScan && in.literal == 0) {
                // Reference-domain zero: the first-consumer scan typed this
                // register by its reference uses, so the slot VALUE is the
                // null reference. Boxing the zero leaks Integer(0) into
                // later cast sites on flows where the register is never
                // reassigned (LifecycleRegistry.calculateTargetState's
                // nullable observer state hitting the min() argument cast).
                mv.visitInsn(ACONST_NULL);
                store(dst, OBJ);
                nullRef = true;
            } else {
                pushLiteral(in.literal, k);
                store(dst, k);
            }
            if (!nullRef) {
                regArray[dst] = null;
            }
            // A null store keeps the previous array descriptor: null is
            // cast-compatible with any array, and Kotlin's !! throw-guard
            // stores the zero on its dead arm before array-length reads the
            // live arm's array (VectorizedKeyframesSpec).
            // A unified slot stores every narrow literal zero as null, even
            // when its consumer is float-typed. Preserve the universal-zero
            // fact for that case too; the compact linear-flow loader must not
            // dereference the null as a Number.
            regZero[dst] = in.literal == 0 && (k == INT
                    || (mixedSlots != null && mixedSlots.contains(dst)));
            return;
        }
        if (op.startsWith("const-wide")) {
            int dst = in.registers.get(0);
            char k = wideScan(i, dst);
            // Wide constants are numeric values; the OBJ scan verdict (an
            // Object-typed invoke arg) must not null the slot. load() boxes
            // the value at the reference demand.
            if (k == OBJ) {
                k = LONG;
            }
            pushLiteral(in.literal, k);
            store(dst, k);
            regZero[dst] = k == LONG && in.literal == 0;
            return;
        }
        if (op.startsWith("const-string")) {
            int dst = in.registers.get(0);
            mv.visitLdcInsn(stringRef(in).value());
            store(dst, OBJ);
            regArray[dst] = null;
            return;
        }
        if (op.equals("const-class")) {
            int dst = in.registers.get(0);
            mv.visitLdcInsn(Type.getType(typeRef(in).descriptor()));
            store(dst, OBJ);
            regArray[dst] = null;
            return;
        }
        if (op.startsWith("move-result")) {
            return; // never reached (consumePending handled)
        }
        if (op.equals("move-exception")) {
            int dst = in.registers.get(0);
            store(dst, OBJ);
            regArray[dst] = null;
            regZero[dst] = false;
            return;
        }
        if (op.startsWith("move-object")) {
            moveObject(in);
            return;
        }
        if (op.startsWith("move-wide")) {
            moveWide(i, in);
            return;
        }
        if (op.startsWith("move")) {
            moveNarrow(i, in);
            return;
        }
        if (op.startsWith("return")) {
            emitReturn(in);
            return;
        }
        if (op.startsWith("goto")) {
            snapshotJoin(in.codeOffset + in.branchOffset);
            mv.visitJumpInsn(GOTO, labelAt(in.codeOffset + in.branchOffset));
            return;
        }
        if (op.startsWith("if-")) {
            emitBranch(in);
            return;
        }
        if (op.equals("packed-switch") || op.equals("sparse-switch")) {
            emitSwitch(i, in);
            return;
        }
        if (op.startsWith("invoke")) {
            emitInvoke(i, in);
            return;
        }
        if (op.equals("new-instance")) {
            int dst = in.registers.get(0);
            String internal = TxDescriptors.internal(typeRef(in).descriptor());
            String deferred = deferredNews.get(i);
            if (deferred != null) {
                // Keep the uninitialized NEW on the stack until its <init>
                // (deferredNews) so it never sits in a local where a handler
                // frame would merge it with the pre-init null to TOP.
                mv.visitTypeInsn(NEW, deferred);
                pendingNewType[dst] = deferred;
            } else {
                mv.visitTypeInsn(NEW, internal);
                store(dst, OBJ);
            }
            regArray[dst] = null;
            regUninit[dst] = true;
            uninitGroup[dst] = i + 1;
            // The fixture also emits move-result-object right after
            // new-instance (real dx never does). The value is already in the
            // slot, so the copy is a no-op: skip the next move-result-object.
            if (i + 1 < insns.size()
                    && insns.get(i + 1).opcode.equals("move-result-object")) {
                skipInsn.add(i + 1);
            }
            return;
        }
        if (op.equals("new-array")) {
            int dst = in.registers.get(0);
            int size = in.registers.get(1);
            load(size, INT);
            String arrDesc = typeRef(in).descriptor();
            String elem = TxDescriptors.arrayElement(arrDesc);
            int base = TxDescriptors.newarrayBase(elem);
            if (base >= 0) {
                mv.visitIntInsn(NEWARRAY, base);
            } else {
                mv.visitTypeInsn(ANEWARRAY, TxDescriptors.internal(elem));
            }
            store(dst, OBJ);
            regArray[dst] = arrDesc;
            return;
        }
        if (op.startsWith("filled-new-array")) {
            emitFilledNewArray(in);
            pended(typeRef(in).descriptor(), i);
            return;
        }
        if (op.equals("fill-array-data")) {
            emitFillArray(in);
            return;
        }
        if (op.startsWith("iget")) {
            emitGetField(in, false);
            return;
        }
        if (op.startsWith("iput")) {
            emitPutField(in, false);
            return;
        }
        if (op.startsWith("sget")) {
            emitGetField(in, true);
            return;
        }
        if (op.startsWith("sput")) {
            emitPutField(in, true);
            return;
        }
        if (op.startsWith("aget")) {
            emitArrayGet(in);
            return;
        }
        if (op.startsWith("aput")) {
            emitArrayPut(in);
            return;
        }
        if (op.equals("check-cast")) {
            int dst = in.registers.get(0);
            String type = typeRef(in).descriptor();
            load(dst, OBJ);
            if (type.equals("Ljava/util/Set;")) {
                Label isSet = new Label();
                Label done = new Label();
                mv.visitInsn(DUP);
                mv.visitTypeInsn(INSTANCEOF, "java/util/Set");
                mv.visitJumpInsn(IFNE, isSet);
                mv.visitInsn(POP);
                mv.visitInsn(ACONST_NULL);
                mv.visitJumpInsn(GOTO, done);
                mv.visitLabel(isSet);
                mv.visitTypeInsn(CHECKCAST, "java/util/Set");
                mv.visitLabel(done);
                store(dst, OBJ);
                regArray[dst] = type.startsWith("[") ? type : null;
                return;
            }
            if (type.startsWith("[")) {
                // In-place value replacement: ALOAD x; LDC desc; coerce pops
                // (desc, x) and pushes the coerced array — no residue. A DUP
                // here once left a phantom reference on the eval stack across
                // every array check-cast; StateFlowImpl.updateState's joins
                // then disagreed on stack height and COMPUTE_FRAMES died in
                // Frame.merge with a zero-length input stack.
                mv.visitLdcInsn(type);
                mv.visitLdcInsn(Type.getObjectType(
                        TxDescriptors.internal(method.owner)));
                mv.visitMethodInsn(INVOKESTATIC, "tartine/guest/GuestArrays",
                        "coerce",
                        "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/Class;)"
                        + "Ljava/lang/Object;", false);
            }
            mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(type));
            store(dst, OBJ);
            regArray[dst] = type.startsWith("[") ? type : null;
            return;
        }
        if (op.equals("instance-of")) {
            int dst = in.registers.get(0);
            int src = in.registers.get(1);
            load(src, OBJ);
            mv.visitTypeInsn(INSTANCEOF, TxDescriptors.internal(typeRef(in).descriptor()));
            store(dst, INT);
            regArray[dst] = null;
            return;
        }
        if (op.equals("array-length")) {
            final int dst = in.registers.get(0);
            int src = in.registers.get(1);
            String arrDesc = regArray[src];
            if (arrDesc == null) {
                // Without a tracked array the slot likely holds a non-array
                // object: the verifier would reject the whole class at load.
                // Degrade the method loudly instead.
                throw gap("array-length on register without a known array type", in);
            }
            load(src, OBJ);
            mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(arrDesc));
            mv.visitInsn(ARRAYLENGTH);
            store(dst, INT);
            regArray[dst] = null;
            return;
        }
        if (op.equals("monitor-enter")) {
            load(in.registers.get(0), OBJ);
            mv.visitInsn(MONITORENTER);
            return;
        }
        if (op.equals("monitor-exit")) {
            load(in.registers.get(0), OBJ);
            mv.visitInsn(MONITOREXIT);
            return;
        }
        if (op.equals("throw")) {
            load(in.registers.get(0), OBJ);
            // Slot types widen through merges; ATHROW must verify as an
            // object-of-Throwable. Idempotent for real throwables.
            mv.visitTypeInsn(CHECKCAST, "java/lang/Throwable");
            mv.visitInsn(ATHROW);
            return;
        }
        if (op.startsWith("cmp")) {
            emitCompare(in);
            return;
        }
        if (isUnop(op)) {
            emitUnop(in);
            return;
        }
        if (isBinop(op)) {
            emitBinop(i, in);
            return;
        }
        throw gap("opcode " + op, in);
    }

    private TxTranslator.TxGap gap(String why, Insn in) {
        String ref = in.reference == null ? "" : " ref=" + in.reference.text();
        return new TxTranslator.TxGap(method.owner + "->" + method.signature()
                + " @" + in.codeOffset + " " + in.opcode + ref + " : " + why);
    }

    /** Current-insn context when a load-side gap fires away from emitInsn. */
    private String gapSite() {
        if (currentInsn == null) {
            return "";
        }
        String ref = currentInsn.reference == null ? ""
                : " ref=" + currentInsn.reference.text();
        return " @" + currentInsn.codeOffset + " " + currentInsn.opcode + ref;
    }

    private void moveObject(Insn in) {
        int dst = in.registers.get(0);
        int src = in.registers.get(1);
        if (!everRead[dst]) {
            return; // write-only scratch: no observer, skip the load
        }
        load(src, OBJ);
        store(dst, OBJ);
        // A null move (DEX's zero moved as an object) is cast-compatible
        // with the destination's array view, which the live arm still
        // carries: Kotlin's !! throw-guard moves the null arm over the
        // array register before array-length reads the live arm
        // (VectorizedKeyframesSpec.getVelocityFromNanos).
        String srcArray = regArray[src];
        if (srcArray != null) {
            regArray[dst] = srcArray;
        } else if (!regZero[src]) {
            regArray[dst] = null;
        }
        regZero[dst] = regZero[src];
        // An uninitialized ref travels with the value: kotlin-style ctor
        // chains move the uninit this (v6) into the callee-register (v0)
        // before the single <init> call — without the copied mark the init
        // fires the false "second <init> on initialized instance" gap.
        regUninit[dst] = regUninit[src];
        uninitGroup[dst] = uninitGroup[src];
    }

    private void moveNarrow(int i, Insn in) {
        int dst = in.registers.get(0);
        int src = in.registers.get(1);
        if (!everRead[dst]) {
            return; // write-only scratch: no observer, skip the load
        }
        char k = regKind[src];
        if (k == LONG || k == DOUBLE) {
            // A narrow move's source is 4-byte by opcode; a wide recorded
            // kind is stale state (handler entry crossed by the linear
            // replay's previous handler). Rescan the moved value's uses.
            k = narrowScan(i, src);
        } else if (k == UNKNOWN) {
            k = narrowScan(i, src);
        }
        regKind[src] = k;
        if (k == OBJ && regZero[src]) {
            if (mixedSlots != null && mixedSlots.contains(dst)) {
                // A unified slot keeps the null reference for the universal
                // zero, matching const/4 #0 and the pre-init null lane: a
                // later reference read must see null, never a boxed Integer
                // (Compose's modifier-chain walker handed one to a cast).
                mv.visitInsn(ACONST_NULL);
                store(dst, OBJ);
            } else {
                // d8 never emits a narrow move for a reference (move-object
                // carries those; the dex verifier types move's source as a
                // 4-byte value) - a narrow move of the null-or-zero lane
                // copies the NUMERIC zero. Storing the null here gave the dst
                // slot an object type across an int-typed join, the JVM merged
                // the arms to UNINITIALIZED ("."), and the load blew up
                // (CollectionsKt__MutableCollectionsKt.removeAll flag move).
                mv.visitInsn(ICONST_0);
                store(dst, INT);
            }
            regZero[dst] = true;
            regArray[dst] = regArray[src];
            return;
        }
        load(src, k);
        store(dst, k);
        regArray[dst] = regArray[src];
        regZero[dst] = regZero[src];
    }

    private void moveWide(int i, Insn in) {
        int dst = in.registers.get(0);
        int src = in.registers.get(1);
        if (!everRead[dst]) {
            return; // write-only scratch: no observer, skip the load
        }
        char k = regKind[src];
        if (k != LONG && k != DOUBLE) {
            // A wide move's source is wide by opcode; a narrow recorded
            // kind is stale state (a handler entry crossed by the linear
            // replay). Rescan the moved value's uses for J vs D.
            k = wideScan(i, src) == DOUBLE ? DOUBLE : LONG;
        }
        regKind[src] = k;
        load(src, k);
        store(dst, k);
    }

    private void emitReturn(Insn in) {
        String op = in.opcode;
        if (op.equals("return-void")) {
            mv.visitInsn(RETURN);
            return;
        }
        String rt = method.returnType;
        char k = kindOf(rt);
        if (k == LONG || k == DOUBLE) {
            if (!op.equals("return-wide")) {
                throw gap("return kind " + rt + " needs return-wide", in);
            }
            load(in.registers.get(0), k);
            mv.visitInsn(k == LONG ? LRETURN : DRETURN);
            return;
        }
        if (op.equals("return-wide")) {
            throw gap("return-wide for narrow return " + rt, in);
        }
        if (k == OBJ) {
            if (!op.equals("return-object")) {
                throw gap("return-object needed for " + rt, in);
            }
            load(in.registers.get(0), OBJ);
            // Unified slots declare Object: the verifier wants the stack
            // top assignable to the declared return type (same discipline
            // as the field-put cast). Idempotent when the slot already
            // holds the narrow value; null passes any reference type.
            if (!rt.equals("Ljava/lang/Object;")) {
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(rt));
            }
            mv.visitInsn(ARETURN);
            return;
        }
        load(in.registers.get(0), k);
        mv.visitInsn(k == FLOAT ? FRETURN : IRETURN);
    }

    // ---------------------------------------------------------------------
    // Branches
    // ---------------------------------------------------------------------

    private void emitBranch(Insn in) {
        int target = in.codeOffset + in.branchOffset;
        Label to = labelAt(target);
        snapshotJoin(target);
        String op = in.opcode;
        boolean wideZ = op.endsWith("eqz") || op.endsWith("nez") || op.endsWith("ltz")
                || op.endsWith("gez") || op.endsWith("gtz") || op.endsWith("lez");
        if (wideZ) {
            int reg = in.registers.get(0);
            char k = regKind[reg];
            int minus = op.indexOf("-");
            String cmp = op.substring(minus + 1, op.length() - 1).replace("z", "");
            boolean nullCmp = cmp.equals("eq") || cmp.equals("ne");
            if (k == OBJ && nullCmp) {
                load(reg, OBJ);
                if (cmp.equals("eq")) {
                    mv.visitJumpInsn(IFNULL, to);
                } else {
                    mv.visitJumpInsn(IFNONNULL, to);
                }
                return;
            }
            if (nullCmp && mixedSlots != null && mixedSlots.contains(reg)) {
                // {obj,int}-unified slot: its JVM value is an Object, and the
                // DEX zero test must read both views. A bare unbox crashed
                // SnapshotKt.readable: the candidate register holds a
                // StateRecord on later loop iterations while the stale
                // linear kind still said int, so the Number cast blew up.
                emitMixedZeroBranch(reg, cmp.equals("eq"), to);
                return;
            }
            // Numeric z-comparisons (ltz/gez/gtz/lez, and eqz/neqz on typed
            // int slots) unbox through load(reg, INT): precedent (negative
            // value) flows on.
            load(reg, INT); // unknown defaults to int/family shape
            int opc;
            switch (cmp) {
                case "eq":
                    opc = IFEQ;
                    break;
                case "ne":
                    opc = IFNE;
                    break;
                case "lt":
                    opc = IFLT;
                    break;
                case "ge":
                    opc = IFGE;
                    break;
                case "gt":
                    opc = IFGT;
                    break;
                case "le":
                    opc = IFLE;
                    break;
                default: throw gap("z-branch " + op, in);
            }
            mv.visitJumpInsn(opc, to);
            return;
        }
        // Two-register compare.
        int a = in.registers.get(0);
        int b = in.registers.get(1);
        String cmp = op.substring(op.indexOf("-") + 1);
        char ka = regKind[a];
        char kb = regKind[b];
        if (ka == UNKNOWN) {
            ka = INT;
        }
        if (kb == UNKNOWN) {
            kb = INT;
        }
        if ((ka == OBJ || kb == OBJ)) {
            if (cmp.equals("eq") || cmp.equals("ne")) {
                // A unified {obj,int} side reads its reference view: the
                // null zero (mixed zero consts store null) or a ref from a
                // later arm. The preview pass has no census and lets the
                // real pass decide.
                boolean refA = ka == OBJ
                        || (mixedSlots != null && mixedSlots.contains(a));
                boolean refB = kb == OBJ
                        || (mixedSlots != null && mixedSlots.contains(b));
                if (mixedSlots != null) {
                    // The DEX verifier only admits int/ref mixed compares
                    // when the int side is the zero-type (null); anything
                    // else is a real gap.
                    if (!refA && !regZero[a]) {
                        throw gap("compare mixes reference with non-zero int",
                                in);
                    }
                    if (!refB && !regZero[b]) {
                        throw gap("compare mixes reference with non-zero int",
                                in);
                    }
                }
                if (refA) {
                    load(a, OBJ);
                } else {
                    mv.visitInsn(ACONST_NULL);
                }
                if (refB) {
                    load(b, OBJ);
                } else {
                    mv.visitInsn(ACONST_NULL);
                }
                mv.visitJumpInsn(cmp.equals("eq") ? IF_ACMPEQ : IF_ACMPNE, to);
                return;
            }
            // Ordered compares are int-only in DEX, so an OBJ side must
            // have an int view: a zero-typed register (load's constant
            // lane) or a unified {obj,int} slot (load unboxes; null, the
            // loop-carried zero, reads as 0). The preview pass has no
            // census yet and defers to the real pass, which rethrows here
            // when a side really is a plain reference.
            if (mixedSlots != null
                    && ((ka == OBJ && !regZero[a] && !mixedSlots.contains(a))
                    || (kb == OBJ && !regZero[b] && !mixedSlots.contains(b)))) {
                throw gap("ordered compare on references " + op, in);
            }
        }
        load(a, INT);
        load(b, INT);
        int opc;
        switch (cmp) {
            case "eq":
                opc = IF_ICMPEQ;
                break;
            case "ne":
                opc = IF_ICMPNE;
                break;
            case "lt":
                opc = IF_ICMPLT;
                break;
            case "ge":
                opc = IF_ICMPGE;
                break;
            case "gt":
                opc = IF_ICMPGT;
                break;
            case "le":
                opc = IF_ICMPLE;
                break;
            default: throw gap("branch " + op, in);
        }
        mv.visitJumpInsn(opc, to);
    }

    /**
     * DEX {@code if-eqz}/{@code if-nez} on a polymorphic {obj,int} slot: the
     * JVM local always holds an Object, so the zero test must read both
     * views — null is the DEX zero, a boxed Number tests its numeric value,
     * and any other reference (the value-world kind at this site) is
     * non-zero. The bare unbox the numeric lane emits crashed
     * SnapshotKt.readable: its candidate register holds a StateRecord on
     * later loop iterations while the stale linear kind still said int, so
     * the unbox's Number cast rejected the reference.
     */
    private void emitMixedZeroBranch(int reg, boolean jumpOnZero, Label to) {
        int slot = slotOf(reg);
        Label done = new Label();
        mv.visitVarInsn(ALOAD, slot);
        mv.visitJumpInsn(IFNULL, jumpOnZero ? to : done);
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(INSTANCEOF, "java/lang/Number");
        // A non-null raw reference is the DEX non-zero value: jump (or not)
        // straight to the decided destination.
        mv.visitJumpInsn(IFEQ, jumpOnZero ? done : to);
        mv.visitVarInsn(ALOAD, slot);
        mv.visitTypeInsn(CHECKCAST, "java/lang/Number");
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Number", "intValue",
                "()I", false);
        mv.visitJumpInsn(jumpOnZero ? IFEQ : IFNE, to);
        mv.visitLabel(done);
    }

    // ---------------------------------------------------------------------
    // Switches
    // ---------------------------------------------------------------------

    private void emitSwitch(int i, Insn in) {
        int base = in.codeOffset;
        int reg = in.registers.get(0);
        Insn payload = payloadOf(in);
        Label dflt = labelAt(fallthroughOf(i));
        // Every switch arm is a join pred, default included.
        snapshotJoin(fallthroughOf(i));
        for (int k = 0; k < payload.payloadTargets.size(); k++) {
            snapshotJoin(base + payload.payloadTargets.get(k));
        }
        if (in.opcode.equals("packed-switch")) {
            int min = payload.payloadKeys.get(0);
            int max = payload.payloadKeys.get(payload.payloadKeys.size() - 1);
            if (max - min + 1 != payload.payloadTargets.size()) {
                throw gap("packed-switch arity " + payload.payloadKeys + " vs "
                        + payload.payloadTargets, in);
            }
            Label[] targets = new Label[payload.payloadTargets.size()];
            for (int k = 0; k < payload.payloadTargets.size(); k++) {
                targets[k] = labelAt(base + payload.payloadTargets.get(k));
            }
            load(reg, INT);
            mv.visitTableSwitchInsn(min, max, dflt, targets);
            return;
        }
        // sparse-switch: lookupswitch
        int[] keys = new int[payload.payloadKeys.size()];
        Label[] targets = new Label[payload.payloadTargets.size()];
        for (int k = 0; k < keys.length; k++) {
            keys[k] = payload.payloadKeys.get(k);
            targets[k] = labelAt(base + payload.payloadTargets.get(k));
        }
        load(reg, INT);
        mv.visitLookupSwitchInsn(dflt, keys, targets);
    }

    /** Payload instruction linked by {@link DexMethod} decoding. */
    private Insn payloadOf(Insn in) {
        if (in.payloadIndex >= 0 && in.payloadIndex < insns.size()) {
            return insns.get(in.payloadIndex);
        }
        throw gap("no payload at " + (in.codeOffset + in.branchOffset), in);
    }

    private int fallthroughOf(int i) {
        return i + 1 < insns.size() ? insns.get(i + 1).codeOffset
                : insns.get(i).codeOffset + 1;
    }

    // ---------------------------------------------------------------------
    // Invokes
    // ---------------------------------------------------------------------

    private void emitInvoke(int i, Insn in) {
        String op = in.opcode;
        Insn.MethodRef ref = methodRef(in);
        String owner = ref.owner();
        String name = ref.name();
        final String desc = ref.descriptor();
        boolean isStatic = op.startsWith("invoke-static");
        int opcode;
        switch (op) {
            case "invoke-virtual": case "invoke-virtual-range":
                opcode = INVOKEVIRTUAL;
                break;
            case "invoke-super": case "invoke-super-range":
                opcode = INVOKESPECIAL;
                break;
            case "invoke-direct": case "invoke-direct-range":
                opcode = INVOKESPECIAL;
                break;
            case "invoke-static": case "invoke-static-range":
                opcode = INVOKESTATIC;
                break;
            case "invoke-interface": case "invoke-interface-range":
                opcode = INVOKEINTERFACE;
                break;
            default:
                throw gap("invoke kind " + op, in);
        }
        int recv = -1;
        boolean deferredCtor = false;
        if (!isStatic) {
            recv = in.registers.get(0);
            deferredCtor = opcode == INVOKESPECIAL && name.equals("<init>")
                    && pendingNewType[recv] != null;
            if (deferredCtor) {
                // The deferred NEW object is still on the operand stack
                // (see deferredNews): duplicate it so <init> consumes one
                // copy and the post-call ASTORE keeps the initialized ref.
                mv.visitInsn(DUP);
            } else {
                load(recv, OBJ);
            }
            if (opcode == INVOKEVIRTUAL || opcode == INVOKEINTERFACE) {
                // Slot types can widen through CFG merges (and the
                // interpreter tolerated verifier-invalid receivers, which
                // real dx never emits); the idempotent cast keeps the call
                // verifier-safe. Skipped for <init> (uninitialized
                // receivers) and invoke-super (the this receiver is always
                // assignable to the owner). The cast is the receiver load,
                // not the stack top: it must precede the argument pushes.
                if (regUninit[recv]) {
                    throw gap("virtual call on uninitialized instance", in);
                }
                // Skip casting Object-owned calls (clone(), hashCode()): the
                // JVM's protected-member check wants the receiver's own
                // narrow type (an array receiver for Object.clone()), and an
                // idempotent-but-typed Object cast erases exactly that.
                if (!owner.equals("Ljava/lang/Object;")) {
                    // A protected superclass method narrows to the accessing
                    // class instead (JVMS 4.10.1.9), exactly like a
                    // protected field: Compose's AndroidComposeView calls
                    // View.setMeasuredDimension on a View-typed this.
                    String receiver = opcode == INVOKEVIRTUAL
                            && resolver.protectedSuperMethod(method.owner, ref)
                            ? method.owner : owner;
                    mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(receiver));
                }
            } else if (opcode == INVOKESPECIAL && !name.equals("<init>")) {
                // invoke-direct (private) and invoke-super receivers widen
                // through CFG merges too. invokespecial wants the receiver
                // assignable to the *accessing* class, not merely to the
                // methodref's owner, so narrow to the current class whenever
                // it is a subtype of the owner (the usual this/private/super
                // shape) and to the owner otherwise.
                if (!regUninit[recv]) {
                    String receiver = resolver.isSubtypeOf(method.owner, owner)
                            ? method.owner : owner;
                    mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(receiver));
                }
            } else if (opcode == INVOKESPECIAL && name.equals("<init>")) {
                if (!regUninit[recv]) {
                    // Calls a constructor twice on one new-instance. The
                    // interpreter tolerated it as disjoint builtins; the
                    // JVM verifier cannot (second <init> on an initialized
                    // ref). Degrade loudly; real dx never emits this.
                    throw gap("second <init> on initialized instance", in);
                }
                // Constructor call initializes every alias of the
                // allocation, like ART: d8 default-arg constructors
                // <init> through a copy and later code reads the original.
                int group = uninitGroup[recv];
                regUninit[recv] = false;
                uninitGroup[recv] = 0;
                if (group != 0) {
                    for (int s = 0; s < uninitGroup.length; s++) {
                        if (uninitGroup[s] == group) {
                            uninitGroup[s] = 0;
                            regUninit[s] = false;
                        }
                    }
                }
            }
        }
        // Registers list layout: non-static -> [receiver, arg0, arg1, ...];
        // static -> [arg0, arg1, ...]. Wide args occupy two consecutive
        // register slots (DEX paramWidth), so the cursor advances by width,
        // not by parameter index. /range forms were already expanded into
        // this list by the frontend.
        int r = isStatic ? 0 : 1;
        List<String> ps = ref.parameterTypes();
        for (int p = 0; p < ps.size(); p++) {
            String type = ps.get(p);
            if (r >= in.registers.size()) {
                // Fixture-only under-arity invokes (real dx supplies one
                // register per parameter): uninitialized-register semantics —
                // null for refs, zero for primitives.
                if (type.startsWith("L") || type.startsWith("[")) {
                    mv.visitInsn(ACONST_NULL);
                } else if (type.equals("J")) {
                    mv.visitInsn(LCONST_0);
                } else if (type.equals("D")) {
                    mv.visitInsn(DCONST_0);
                } else if (type.equals("F")) {
                    mv.visitInsn(FCONST_0);
                } else {
                    mv.visitInsn(ICONST_0);
                }
                r += TxDescriptors.isWide(type) ? 2 : 1;
                continue;
            }
            int reg = in.registers.get(r);
            load(reg, kindOf(type));
            if (type.startsWith("L") || type.startsWith("[")) {
                // Object params verify by the declared type alone: slot types
                // can widen through CFG merges, and the interpreter shipped
                // verifier-invalid shapes to builtins by role, not by class.
                // Idempotent; JIT elides the redundant check.
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(type));
            }
            r += TxDescriptors.isWide(type) ? 2 : 1;
        }
        if (name.equals("clone") && owner.startsWith("[")) {
            // Array clone: the JVM types the result as Object; consumers
            // (aget/aput/array-length) need the concrete array both on the
            // stack and in the slot. Cast the result and remember the type.
            mv.visitTypeInsn(CHECKCAST, owner);
            pended(owner, owner, i);
            return;
        }
        boolean itf = opcode == INVOKEINTERFACE;
        if (opcode == INVOKEVIRTUAL && resolver.isInterface(owner)) {
            // DEX allows interface methodrefs in invoke-virtual (the receiver
            // is the impl instance). The JVM needs invokeinterface there.
            itf = true;
            opcode = INVOKEINTERFACE;
        }
        if (opcode == INVOKESPECIAL && resolver.isInterface(owner)) {
            // DEX invoke-direct on an interface methodref (Kotlin default
            // helper / private default method). The JVM needs an
            // InterfaceMethodref constant; isInterface drives that tag, not
            // invoke's opcode.
            itf = true;
        }
        if (opcode == INVOKESTATIC && resolver.isInterface(owner)) {
            // Static call on an interface methodref: the JVM verifier wants
            // an InterfaceMethodref constant for interface owners, even
            // though the method is static (invokestatic ignores the receiver).
            itf = true;
        }
        String callOwner = owner;
        if (op.startsWith("invoke-super") && resolver.isInterface(owner)) {
            // DEX invoke-super may name a transitive superinterface; the JVM
            // only accepts invokespecial on a direct superinterface, or on a
            // superclass that inherits the default method. Retarget and keep
            // the constant-pool tag (interface vs class) in sync.
            String retarget = resolver.superCallOwner(method.owner, owner);
            if (retarget != null) {
                callOwner = retarget;
                itf = resolver.isInterface(callOwner);
            }
        }
        mv.visitMethodInsn(opcode, TxDescriptors.internal(callOwner), name,
                desc, itf);
        pended(ref.returnType(), i);
        if (deferredCtor) {
            // Store the now-initialized receiver into its register (the
            // local was never written by the deferred NEW).
            store(recv, OBJ);
        }
    }

    // ---------------------------------------------------------------------
    // Arrays
    // ---------------------------------------------------------------------

    private void emitArrayGet(Insn in) {
        int dst = in.registers.get(0);
        int arr = in.registers.get(1);
        int idx = in.registers.get(2);
        String op = in.opcode;
        if (op.equals("aget-boolean") || op.equals("aget-byte")
                || op.equals("aget-char") || op.equals("aget-short")) {
            // The suffixed form names its component type in the opcode, so
            // no tracked descriptor is needed: a register widened to Object
            // by a loop or try/catch merge still gets a verifier-shaped
            // array cast (the IDlayr <clinit>'s boolean[] across branches).
            loadArrayAs(arr, op.equals("aget-boolean") ? "[Z"
                    : op.equals("aget-byte") ? "[B"
                    : op.equals("aget-char") ? "[C" : "[S");
            load(idx, INT);
            mv.visitInsn(op.equals("aget-char") ? CALOAD
                    : op.equals("aget-short") ? SALOAD : BALOAD);
            store(dst, INT);
            regArray[dst] = null;
            return;
        }
        loadArray(arr);
        load(idx, INT);
        if (op.equals("aget-object")) {
            mv.visitInsn(AALOAD);
            store(dst, OBJ);
            // A nested-array element is itself an array: carry its
            // descriptor forward so array-length/aget on the result
            // resolve (MonoSpline.<init> reads the slope pairs' lengths).
            String arrayDesc = regArray[arr];
            regArray[dst] = arrayDesc != null && arrayDesc.length() > 1
                    && arrayDesc.charAt(1) == '[' ? arrayDesc.substring(1)
                    : null;
            return;
        }
        if (op.equals("aget-wide")) {
            char k = wideElement(arr);
            mv.visitInsn(k == DOUBLE ? DALOAD : LALOAD);
            store(dst, k);
            return;
        }
        if (op.equals("aget")) {
            // Bare aget (0x44) carries no element type: int and float arrays
            // share the opcode, so it still resolves from the tracked
            // descriptor.
            String elem = elementOf(arr);
            switch (elem) {
                case "B": case "Z":
                    mv.visitInsn(BALOAD);
                    store(dst, INT);

                    break;
                case "C":
                    mv.visitInsn(CALOAD);
                    store(dst, INT);

                    break;
                case "S":
                    mv.visitInsn(SALOAD);
                    store(dst, INT);

                    break;
                case "I":
                    mv.visitInsn(IALOAD);
                    store(dst, INT);

                    break;
                case "F":
                    mv.visitInsn(FALOAD);
                    store(dst, FLOAT);

                    break;
                default:
                    throw gap("bare aget element " + elem, in);
            }
            regArray[dst] = null;
            return;
        }
        throw gap("aget kind " + op, in);
    }

    private void emitArrayPut(Insn in) {
        int value = in.registers.get(0);
        int arr = in.registers.get(1);
        int idx = in.registers.get(2);
        String op = in.opcode;
        if (op.equals("aput-boolean") || op.equals("aput-byte")
                || op.equals("aput-char") || op.equals("aput-short")) {
            // As with the suffixed agets, the opcode names the component
            // type; only bare aput resolves it from the tracked descriptor.
            loadArrayAs(arr, op.equals("aput-boolean") ? "[Z"
                    : op.equals("aput-byte") ? "[B"
                    : op.equals("aput-char") ? "[C" : "[S");
            load(idx, INT);
            if (op.equals("aput-char")) {
                load(value, 'C');
                mv.visitInsn(CASTORE);
            } else if (op.equals("aput-short")) {
                load(value, 'S');
                mv.visitInsn(SASTORE);
            } else {
                load(value, INT);
                mv.visitInsn(BASTORE);
            }
            return;
        }
        loadArray(arr);
        load(idx, INT);
        if (op.equals("aput-object")) {
            load(value, OBJ);
            mv.visitInsn(AASTORE);
            return;
        }
        if (op.equals("aput-wide")) {
            char k = wideElement(arr);
            load(value, k);
            mv.visitInsn(k == DOUBLE ? DASTORE : LASTORE);
            return;
        }
        if (op.equals("aput")) {
            String elem = elementOf(arr);
            switch (elem) {
                case "B": case "Z":
                    load(value, INT);
                    mv.visitInsn(BASTORE);
                    return;
                case "C":
                    load(value, 'C');
                    mv.visitInsn(CASTORE);
                    return;
                case "S":
                    load(value, 'S');
                    mv.visitInsn(SASTORE);
                    return;
                case "I":
                    load(value, INT);
                    mv.visitInsn(IASTORE);
                    return;
                case "F":
                    load(value, FLOAT);
                    mv.visitInsn(FASTORE);
                    return;
                default:
                    throw gap("bare aput element " + elem, in);
            }
        }
        throw gap("aput kind " + op, in);
    }

    /** Long-vs-double element kind from the array descriptor we tracked. */
    private char wideElement(int arrReg) {
        String arr = regArray[arrReg];
        return "[D".equals(arr) ? DOUBLE : LONG;
    }

    /** Element descriptor of a tracked array register. */
    private String elementOf(int arrReg) {
        String arr = regArray[arrReg];
        if (arr == null) {
            throw new TxTranslator.TxGap(method.owner + "->" + method.signature()
                    + ": unknown array type (register v" + arrReg + ")");
        }
        return TxDescriptors.arrayElement(arr);
    }

    /**
     * Loads a register known to hold an array, narrowed to its tracked
     * descriptor.
     *
     * <p>DEX registers are JVM locals shared by the whole method, so a loop
     * or try/catch merge can widen a slot to {@code Object} even where the
     * DEX verifier knows the array type at the use. {@code AALOAD} on an
     * Object-typed slot makes ASM's frame merge produce a dimension -1 type,
     * which it writes as the illegal class name {@code "Ljava/lang/Object;"}
     * (ConstraintSet.getDebugName). The cast is a no-op at runtime and
     * keeps every array instruction verifier-shaped.
     */
    private void loadArray(int reg) {
        load(reg, OBJ);
        String desc = regArray[reg];
        if (desc != null) {
            mv.visitTypeInsn(CHECKCAST, desc);
        }
    }

    /**
     * Loads a register holding an array whose component type the opcode
     * names. The suffixed aget/aput forms are authoritative about the array
     * type (aget-boolean only ever reads a boolean[]), so this casts even
     * when no descriptor was tracked — the slot may have been widened to
     * {@code Object} by a loop or try/catch merge.
     */
    private void loadArrayAs(int reg, String desc) {
        load(reg, OBJ);
        // Always cast: the tracked map is path-insensitive and may still
        // name the right array while the JVM local was widened to Object.
        mv.visitTypeInsn(CHECKCAST, desc);
    }

    private void emitFilledNewArray(Insn in) {
        boolean range = in.opcode.equals("filled-new-array-range");
        String arrDesc = typeRef(in).descriptor(); // e.g. [I or [Ljava/lang/String;
        String elem = TxDescriptors.arrayElement(arrDesc);
        int base = TxDescriptors.newarrayBase(elem);
        List<Integer> regs = range ? rangeRegs(in) : in.registers;
        pushInt(regs.size());
        if (base >= 0) {
            mv.visitIntInsn(NEWARRAY, base);
        } else {
            mv.visitTypeInsn(ANEWARRAY, TxDescriptors.internal(elem));
        }
        for (int e = 0; e < regs.size(); e++) {
            mv.visitInsn(DUP);
            pushInt(e);
            int reg = regs.get(e);
            load(reg, kindOf(elem));
            if (base >= 0) {
                switch (elem) {
                    case "J":
                        mv.visitInsn(LASTORE);
                        break;
                    case "F":
                        mv.visitInsn(FASTORE);
                        break;
                    case "D":
                        mv.visitInsn(DASTORE);
                        break;
                    case "C":
                        mv.visitInsn(I2C);
                        mv.visitInsn(CASTORE);
                        break;
                    case "S":
                        mv.visitInsn(I2S);
                        mv.visitInsn(SASTORE);
                        break;
                    default: mv.visitInsn(IASTORE);
                }
            } else {
                mv.visitInsn(AASTORE);
            }
        }
    }

    private List<Integer> rangeRegs(Insn in) {
        List<Integer> out = new ArrayList<>();
        // 3rc counts encoded by the range length; use the opcode's register
        // list, which Insn already expanded for RegisterRangeInstruction.
        for (int r : in.registers) {
            out.add(r);
        }
        return out;
    }

    private void emitFillArray(Insn in) {
        int arr = in.registers.get(0);
        Insn payload = payloadOf(in);
        String arrDesc = regArray[arr];
        if (arrDesc == null) {
            gapLog("fill-array-data array type unknown (width "
                    + payload.elementWidth + ")", in);
            return;
        }
        // The store opcode follows the array ELEMENT, not the widened DEX
        // kind: kindOf collapses byte/char/short/boolean to INT, and using
        // iastore on a char[] (okio's hex digit table) fails verification.
        String elem = TxDescriptors.arrayElement(arrDesc);
        // Load the array per element: the array store consumes its array
        // operand, so loading it once before the loop (and reloading after
        // each store) leaves a reference on the operand stack when the last
        // element is written. A fill whose fallthrough joins a branch that
        // skipped it then reaches the label at a different stack height and
        // ASM's frame merge fails (Realm.checkFilesDirAvailable's retry loop).
        for (int e = 0; e < payload.payloadData.size(); e++) {
            loadArray(arr);
            pushInt(e);
            long bits = payload.payloadData.get(e);
            switch (elem) {
                case "J":
                    mv.visitLdcInsn(bits);
                    mv.visitInsn(LASTORE);
                    break;
                case "F":
                    mv.visitLdcInsn(Float.intBitsToFloat((int) bits));
                    mv.visitInsn(FASTORE);
                    break;
                case "D":
                    mv.visitLdcInsn(Double.longBitsToDouble(bits));
                    mv.visitInsn(DASTORE);
                    break;
                case "C":
                    pushInt((int) bits);
                    mv.visitInsn(CASTORE);
                    break;
                case "S":
                    pushInt((int) bits);
                    mv.visitInsn(SASTORE);
                    break;
                case "B": case "Z":
                    pushInt((int) bits);
                    mv.visitInsn(BASTORE);
                    break;
                case "I":
                    pushInt((int) bits);
                    mv.visitInsn(IASTORE);
                    break;
                default:
                    throw gap("fill-array-data element " + elem, in);
            }
        }
    }

    private void gapLog(String message, Insn in) {
        // Spike policy: soft guesses log through TxGap so tests surface them.
        throw gap(message, in);
    }

    // ---------------------------------------------------------------------
    // Fields
    // ---------------------------------------------------------------------

    private void emitGetField(Insn in, boolean isStatic) {
        Insn.FieldRef ref = fieldRef(in);
        String owner = ref.owner();
        String name = ref.name();
        String ftype = ref.type();
        char k = kindOf(ftype);
        int dst = in.registers.get(0);
        String desc = ftype;
        String declaring = resolver.fieldDeclaring(ref);
        String internal = TxDescriptors.internal(declaring);
        // The receiver cast normally follows the REF's owner so the verifier
        // sees the type the DEX access was checked against. A protected
        // superclass field is the exception: JVMS §4.10.1.9 additionally
        // requires the receiver to be assignable to the accessing class, so
        // cast to the current class (Kotlin lambdas reading
        // CallableReference.receiver from a generated subclass).
        String receiver = resolver.protectedSuperField(method.owner, ref)
                ? method.owner : owner;
        if (isStatic) {
            mv.visitFieldInsn(GETSTATIC, internal, name, desc);
        } else {
            int objReg = in.registers.get(1);
            load(objReg, OBJ);
            // Register types widen through CFG merges (the Removed/DEX-zero
            // ternary in LockFreeLinkedListNode.getNextNode merges to
            // Object), while GETFIELD requires the receiver to be assignable
            // to the declaring class. Narrow like putfield values; the cast
            // is idempotent and the JIT elides it. Skip it for an
            // uninitialized this: checkcast is illegal on uninitializedThis
            // (ReportFullyDrawnExecutorImpl.<init> touches its own field
            // before super()).
            if (!regUninit[objReg]) {
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(receiver));
            }
            mv.visitFieldInsn(GETFIELD, internal, name, desc);
        }
        store(dst, k);
        // A read of an array-typed field carries its descriptor: a later
        // aget/aput resolves the element kind from it (SnapshotIdSet.belowBound
        // is [I and lowest(I) immediately agets it).
        regArray[dst] = ftype.startsWith("[") ? ftype : null;
    }

    private void emitPutField(Insn in, boolean isStatic) {
        Insn.FieldRef ref = fieldRef(in);
        String owner = ref.owner();
        String name = ref.name();
        String ftype = ref.type();
        char k = kindOf(ftype);
        int valueReg = in.registers.get(0);
        // Slot types widen through CFG merges ({obj,int}-unified slots
        // declare Object); the JVM wants the field's own type on putfield.
        // Same narrowing as invoke args; idempotent, JIT elides. The cast
        // applies to the stack top (the value), after both loads.
        boolean refField = ftype.startsWith("L") || ftype.startsWith("[");
        String declaring = resolver.fieldDeclaring(ref);
        String internal = TxDescriptors.internal(declaring);
        // Same receiver-cast rule as getfield: cast to the ref's owner
        // (protected access), walk only the FIELD instruction to the
        // declaring class (shadow fields). A protected superclass field
        // casts to the current class instead (JVMS §4.10.1.9).
        String receiver = resolver.protectedSuperField(method.owner, ref)
                ? method.owner : owner;
        if (isStatic) {
            load(valueReg, k == OBJ || k == INT || k == FLOAT || k == LONG || k == DOUBLE
                    ? valueKindFor(ftype) : k);
            if (refField && !resolver.isInterface(ftype)) {
                // Class-typed fields need the narrow; interface-typed ones
                // do not: the JVM verifies interface field stores leniently
                // (a non-implementor is accepted), while a CHECKCAST would
                // fail at runtime on ART-valid code such as GMS's TapAndPay
                // marker-interface assignment.
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(ftype));
            }
            mv.visitFieldInsn(PUTSTATIC, internal, name, ftype);
        } else {
            int objReg = in.registers.get(1);
            load(objReg, OBJ);
            // Same widening fix as getfield: the receiver register can merge
            // to Object across CFG arms while putfield requires the declaring
            // class (AndroidComposeView.handleMotionEvent's $changed arm).
            // Uninitialized this must skip it too (checkcast rejects
            // uninitializedThis).
            if (!regUninit[objReg]) {
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(receiver));
            }
            load(valueReg, valueKindFor(ftype));
            if (refField && !resolver.isInterface(ftype)) {
                mv.visitTypeInsn(CHECKCAST, TxDescriptors.internal(ftype));
            }
            mv.visitFieldInsn(PUTFIELD, internal, name, ftype);
        }
    }

    /** Loads match the JVM's putfield contract: int for B/C/S/Z. */
    private char valueKindFor(String ftype) {
        char k = kindOf(ftype);
        if (k == INT && (ftype.equals("B") || ftype.equals("S") || ftype.equals("Z")
                || ftype.equals("C"))) {
            return INT;
        }
        return k;
    }

    // ---------------------------------------------------------------------
    // Arithmetic
    // ---------------------------------------------------------------------

    private void emitCompare(Insn in) {
        final int dst = in.registers.get(0);
        int a = in.registers.get(1);
        final int b = in.registers.get(2);
        String op = in.opcode;
        int opc;
        char kind;
        if (op.equals("cmp-long")) {
            opc = LCMP;
            kind = LONG;
        } else if (op.equals("cmpl-float") || op.equals("cmpg-float")) {
            opc = op.equals("cmpl-float") ? FCMPL : FCMPG;
            kind = FLOAT;
        } else if (op.equals("cmpl-double") || op.equals("cmpg-double")) {
            opc = op.equals("cmpl-double") ? DCMPL : DCMPG;
            kind = DOUBLE;
        } else {
            throw gap("compare " + op, in);
        }
        load(a, kind);
        load(b, kind);
        mv.visitInsn(opc);
        store(dst, INT);

        regArray[dst] = null;
    }

    private boolean isBinop(String op) {
        return op.startsWith("add-") || op.startsWith("sub-") || op.startsWith("mul-")
                || op.startsWith("div-") || op.startsWith("rem-")
                || op.startsWith("and-") || op.startsWith("or-") || op.startsWith("xor-")
                || op.startsWith("shl-") || op.startsWith("shr-") || op.startsWith("ushr-")
                || op.startsWith("rsub-");
    }

    private boolean isUnop(String op) {
        return op.startsWith("neg-") || op.startsWith("not-") || op.startsWith("int-to-")
                || op.startsWith("long-to-") || op.startsWith("float-to-")
                || op.startsWith("double-to-");
    }

    private void emitUnop(Insn in) {
        int dst = in.registers.get(0);
        int src = in.registers.get(1);
        String op = in.opcode;
        char k = unopKind(op);
        load(src, k);
        switch (op) {
            case "neg-int":
                mv.visitInsn(INEG);
                break;
            case "neg-long":
                mv.visitInsn(LNEG);
                k = LONG;
                break;
            case "neg-float":
                mv.visitInsn(FNEG);
                k = FLOAT;
                break;
            case "neg-double":
                mv.visitInsn(DNEG);
                k = DOUBLE;
                break;
            case "not-int":
                mv.visitInsn(ICONST_M1);
                mv.visitInsn(IXOR);
                break;
            case "not-long":
                mv.visitLdcInsn(-1L);
                mv.visitInsn(LXOR);
                k = LONG;
                break;
            case "int-to-long":
                mv.visitInsn(I2L);
                k = LONG;
                break;
            case "int-to-float":
                mv.visitInsn(I2F);
                k = FLOAT;
                break;
            case "int-to-double":
                mv.visitInsn(I2D);
                k = DOUBLE;
                break;
            case "int-to-byte":
                mv.visitInsn(I2B);
                break;
            case "int-to-char":
                mv.visitInsn(I2C);
                break;
            case "int-to-short":
                mv.visitInsn(I2S);
                break;
            case "long-to-int":
                mv.visitInsn(L2I);
                k = INT;
                break;
            case "long-to-float":
                mv.visitInsn(L2F);
                k = FLOAT;
                break;
            case "long-to-double":
                mv.visitInsn(L2D);
                k = DOUBLE;
                break;
            case "float-to-int":
                mv.visitInsn(F2I);
                k = INT;
                break;
            case "float-to-long":
                mv.visitInsn(F2L);
                k = LONG;
                break;
            case "float-to-double":
                mv.visitInsn(F2D);
                k = DOUBLE;
                break;
            case "double-to-int":
                mv.visitInsn(D2I);
                k = INT;
                break;
            case "double-to-long":
                mv.visitInsn(D2L);
                k = LONG;
                break;
            case "double-to-float":
                mv.visitInsn(D2F);
                k = FLOAT;
                break;
            default:
                throw gap("unop " + op, in);
        }
        store(dst, k);
        regArray[dst] = null;
    }

    /** Source kind of an unop; its result kind is set per-op above. */
    private char unopKind(String op) {
        if (op.startsWith("int-to-") || op.startsWith("neg-int") || op.startsWith("not-int")) {
            return INT;
        }
        if (op.startsWith("long-to-") || op.startsWith("neg-long") || op.startsWith("not-long")) {
            return LONG;
        }
        if (op.startsWith("float-to-") || op.startsWith("neg-float")) {
            return FLOAT;
        }
        if (op.startsWith("double-to-") || op.startsWith("neg-double")) {
            return DOUBLE;
        }
        throw new TxTranslator.TxGap("unop kind " + op);
    }

    private void emitBinop(int i, Insn in) {
        String op = in.opcode;
        boolean addr = op.endsWith("-2addr");
        // RSUB_INT is the one 22b-only op whose enum name carries no -lit8
        // suffix (the only subtract taking the literal as the left operand).
        boolean lit = op.endsWith("-lit16") || op.endsWith("-lit8")
                || op.equals("rsub-int");
        String family;
        if (addr) {
            family = op.substring(0, op.length() - 6);
        } else if (lit) {
            if (op.equals("rsub-int")) {
                family = op;
            } else {
                family = op.endsWith("-lit8")
                        ? op.substring(0, op.length() - 5)
                        : op.substring(0, op.length() - 6);
            }
        } else {
            family = familyOf(op);
        }
        char k = familyKind(family);
        int a = in.registers.get(0);
        // vA = vB op lit (or high32 of vB*(lit<<16) for mul-int-high16).
        if (op.equals("mul-int-high16")) {
            int src = in.registers.get(1);
            load(src, INT);
            mv.visitInsn(I2L);
            pushInt((int) (in.literal << 16));
            mv.visitInsn(I2L);
            mv.visitInsn(LMUL);
            pushInt(32);
            mv.visitInsn(LSHR);
            mv.visitInsn(L2I);
            store(a, INT);
            regArray[a] = null;
            return;
        }
        if (lit) {
            // lit16/lit8 binops exist for the int family only.
            int src = in.registers.get(1);
            if (family.startsWith("rsub")) {
                // dalvik rsub-int (lit8): vAA = -vBB + CC, i.e. lit - src —
                // the only subtract with the literal as the LEFT operand
                // (source.android.com dalvik-bytecode rsub-int). The JVM has
                // no reversed-sub opcode; push the literal first.
                pushInt((int) in.literal);
                load(src, k);
                mv.visitInsn(ISUB);
                store(a, k);
                regArray[a] = null;
                return;
            }
            load(src, k);
            pushInt((int) in.literal);
            mv.visitInsn(binOpcode(family, k));
            store(a, k);
            regArray[a] = null;
            return;
        }
        if (addr) {
            load(a, k);
            load(in.registers.get(1), rhsKind(family));
            // JVM opcode keys on the LHS kind: shifts carry an int rhs with
            // a wide lhs (shl-long/2addr is LSHL, not ISHL).
            mv.visitInsn(binOpcode(family, k));
            store(a, k);
            regArray[a] = null;
            return;
        }
        int b2 = in.registers.get(1);
        int c = in.registers.get(2);
        load(b2, k);
        load(c, rhsKind(family));
        // Same LHS-kind key for the 3-arg form.
        mv.visitInsn(binOpcode(family, k));
        store(a, k);
        regArray[a] = null;
    }

    /** Right-operand kind: shifts on longs take an int rhs (DEX aligns). */
    private static char rhsKind(String family) {
        String head = family.substring(0, family.indexOf('-'));
        if ((head.equals("shl") || head.equals("shr") || head.equals("ushr"))
                && family.endsWith("-long")) {
            return INT;
        }
        return familyKind(family);
    }

    /** The DEX op family minus suffixes: add-int/lit16 -> add-int. */
    private String familyOf(String op) {
        int slash = op.indexOf('/');
        if (slash >= 0) {
            return op.substring(0, slash);
        }
        return op;
    }

    private static char familyKind(String family) {
        if (family.endsWith("-int")) {
            return INT;
        }
        if (family.endsWith("-long")) {
            return LONG;
        }
        if (family.endsWith("-float")) {
            return FLOAT;
        }
        if (family.endsWith("-double")) {
            return DOUBLE;
        }
        throw new TxTranslator.TxGap("binop family " + family);
    }

    /** JVM opcode for a binop family (head + width). */
    private static int binOpcode(String family, char kind) {
        String head = family.substring(0, family.indexOf('-'));
        switch (kind) {
            case LONG:
                switch (head) {
                    case "add": return LADD;
                    case "sub": return LSUB;
                    case "mul": return LMUL;
                    case "div": return LDIV;
                    case "rem": return LREM;
                    case "and": return LAND;
                    case "or": return LOR;
                    case "xor": return LXOR;
                    case "shl": return LSHL;
                    case "shr": return LSHR;
                    case "ushr": return LUSHR;
                    default: throw new TxTranslator.TxGap("binop head " + head);
                }
            case FLOAT:
                switch (head) {
                    case "add": return FADD;
                    case "sub": return FSUB;
                    case "mul": return FMUL;
                    case "div": return FDIV;
                    case "rem": return FREM;
                    default: throw new TxTranslator.TxGap("binop head " + head);
                }
            case DOUBLE:
                switch (head) {
                    case "add": return DADD;
                    case "sub": return DSUB;
                    case "mul": return DMUL;
                    case "div": return DDIV;
                    case "rem": return DREM;
                    default: throw new TxTranslator.TxGap("binop head " + head);
                }
            default:
                switch (head) {
                    case "add": return IADD;
                    case "sub": return ISUB;
                    case "mul": return IMUL;
                    case "div": return IDIV;
                    case "rem": return IREM;
                    case "and": return IAND;
                    case "or": return IOR;
                    case "xor": return IXOR;
                    case "shl": return ISHL;
                    case "shr": return ISHR;
                    case "ushr": return IUSHR;
                    default: throw new TxTranslator.TxGap("binop head " + head);
                }
        }
    }

    /** Push a literal of the declared kind (bit pattern for float/double). */
    private void pushLiteral(long lit, char k) {
        switch (k) {
            case LONG:
                mv.visitLdcInsn(lit);
                break;
            case DOUBLE:
                mv.visitLdcInsn(Double.longBitsToDouble(lit));
                break;
            case FLOAT:
                mv.visitLdcInsn(Float.intBitsToFloat((int) lit));
                break;
            case OBJ:
                mv.visitInsn(ACONST_NULL);
                break;
            default:
                pushInt((int) lit);
        }
    }

    private void pushInt(int v) {
        if (v >= 0 && v <= 5) {
            mv.visitInsn(ICONST_0 + v);
        } else if (v == -1) {
            mv.visitInsn(ICONST_M1);
        } else if (v >= Byte.MIN_VALUE && v <= Byte.MAX_VALUE) {
            mv.visitIntInsn(BIPUSH, v);
        } else if (v >= Short.MIN_VALUE && v <= Short.MAX_VALUE) {
            mv.visitIntInsn(SIPUSH, v);
        } else {
            mv.visitLdcInsn(v);
        }
    }
}
