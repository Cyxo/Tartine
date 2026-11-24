package android.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AOSP {@code android.view.VelocityTracker}: estimates the velocity of a
 * pointer from the motion events it receives so callers can implement flinging
 * and other gesture calculations.
 *
 * <p>On a device the estimator lives in native code
 * ({@code frameworks/native/libs/input/VelocityTracker.cpp}, reached through
 * {@code core/jni/android_view_VelocityTracker.cpp}); the shell has no native
 * layer, so this class re-embodies the Java holder <em>and</em> ports the
 * estimator to Java. The per-axis strategy selection, the movement ring
 * buffer, the pointer-stop and liftoff rules, the impulse model and the
 * least-squares polynomial fit are the AOSP algorithms, so a velocity computed
 * here matches a device's for the same event stream.
 *
 * <p>Two shell adaptations are documented where they appear: the current
 * sample is read explicitly because this framework's {@link MotionEvent} keeps
 * only prior samples in its history list (AOSP stores the current sample at
 * index {@code historySize}), and event resampling is not modelled. Instance
 * pooling is folded to a small free list; {@link #recycle} still clears.
 */
public final class VelocityTracker {

    /** core/jni/android_view_VelocityTracker.cpp#ACTIVE_POINTER_ID. */
    private static final int ACTIVE_POINTER_ID = -1;

    // Strategy ids, mirrors of frameworks/native/libs/input/android/os/
    // IInputConstants.aidl.
    private static final int STRATEGY_DEFAULT = -1;
    private static final int STRATEGY_IMPULSE = 0;
    private static final int STRATEGY_LSQ1 = 1;
    private static final int STRATEGY_LSQ2 = 2;
    private static final int STRATEGY_LSQ3 = 3;
    private static final int STRATEGY_WLSQ2_DELTA = 4;
    private static final int STRATEGY_WLSQ2_CENTRAL = 5;
    private static final int STRATEGY_WLSQ2_RECENT = 6;
    private static final int STRATEGY_INT1 = 7;
    private static final int STRATEGY_INT2 = 8;
    private static final int STRATEGY_LEGACY = 9;

    // Least-squares weighting schemes (Weighting enum).
    private static final int WEIGHTING_NONE = 0;
    private static final int WEIGHTING_DELTA = 1;
    private static final int WEIGHTING_CENTRAL = 2;
    private static final int WEIGHTING_RECENT = 3;

    /** include/input/Input.h#MAX_POINTER_ID. */
    private static final int MAX_POINTER_ID = 31;
    /** VelocityTracker.h#AccumulatingVelocityTrackerStrategy::HISTORY_SIZE. */
    private static final int HISTORY_SIZE = 20;
    /** VelocityTracker.cpp#ASSUME_POINTER_STOPPED_TIME (40 ms). */
    private static final long ASSUME_POINTER_STOPPED_TIME = 40L * 1_000_000L;
    private static final long NANOS_PER_MS = 1_000_000L;
    private static final float SECONDS_PER_NANO = 1e-9f;
    /** VelocityTracker.h#LeastSquaresVelocityTrackerStrategy::HORIZON (100 ms). */
    private static final long LSQ_HORIZON = 100L * NANOS_PER_MS;
    /** VelocityTracker.h#ImpulseVelocityTrackerStrategy::HORIZON (100 ms). */
    private static final long IMPULSE_HORIZON = 100L * NANOS_PER_MS;
    /** VelocityTracker.h#LegacyVelocityTrackerStrategy::HORIZON (200 ms). */
    private static final long LEGACY_HORIZON = 200L * NANOS_PER_MS;
    /** VelocityTracker.h#LegacyVelocityTrackerStrategy::MIN_DURATION (10 ms). */
    private static final long MIN_DURATION = 10L * NANOS_PER_MS;

    // AOSP VelocityTracker.java#sPool is a SynchronizedPool of capacity 2;
    // the shell keeps the same small free list.
    private static final int POOL_SIZE = 2;
    private static final List<VelocityTracker> POOL = new ArrayList<>(POOL_SIZE);

    /**
     * AOSP VelocityTracker.java#obtain: acquire from the pool, else create a
     * default-strategy tracker.
     */
    public static VelocityTracker obtain() {
        synchronized (POOL) {
            if (!POOL.isEmpty()) {
                return POOL.remove(POOL.size() - 1);
            }
        }
        return new VelocityTracker(STRATEGY_DEFAULT);
    }

    /** AOSP VelocityTracker.java#obtain(int): a non-default strategy tracker. */
    public static VelocityTracker obtain(int strategy) {
        if (strategy == STRATEGY_DEFAULT) {
            return obtain();
        }
        return new VelocityTracker(strategy);
    }

    /**
     * AOSP VelocityTracker.java#obtain(String): resolves a strategy by its
     * lower-case name ("impulse", "lsq2", ...); an unknown name is the
     * default. Deprecated upstream in favour of {@link #obtain(int)}.
     */
    @Deprecated
    public static VelocityTracker obtain(String strategy) {
        if (strategy == null) {
            return obtain();
        }
        return new VelocityTracker(strategyIdFromName(strategy));
    }

    /**
     * AOSP VelocityTracker.java#recycle: a default tracker is cleared and
     * returned to the pool; an explicit-strategy tracker is left untouched.
     */
    public void recycle() {
        if (mStrategy == STRATEGY_DEFAULT) {
            clear();
            synchronized (POOL) {
                if (POOL.size() < POOL_SIZE) {
                    POOL.add(this);
                }
            }
        }
    }

    /** AOSP VelocityTracker.java#getStrategyId. */
    public int getStrategyId() {
        return mStrategy;
    }

    /**
     * AOSP VelocityTracker.java#isAxisSupported: X and Y have been tracked
     * since the class existed; SCROLL since UPSIDE_DOWN_CAKE.
     */
    public boolean isAxisSupported(int axis) {
        return axis == MotionEvent.AXIS_X
                || axis == MotionEvent.AXIS_Y
                || axis == MotionEvent.AXIS_SCROLL;
    }

    private final int mStrategy;
    private final Map<Integer, MotionStrategy> mConfiguredStrategies = new HashMap<>();

    private long mLastEventTime;
    private int mCurrentPointerIdBits;
    private Integer mActivePointerId;
    private Map<Integer, Map<Integer, Float>> mComputedVelocity = new HashMap<>();

    private VelocityTracker(int strategy) {
        mStrategy = strategy;
    }

    /** AOSP VelocityTracker.cpp#clear. */
    public void clear() {
        mCurrentPointerIdBits = 0;
        mActivePointerId = null;
        mConfiguredStrategies.clear();
    }

    /** AOSP VelocityTracker.cpp#clearPointer. */
    private void clearPointer(int pointerId) {
        mCurrentPointerIdBits &= ~(1 << pointerId);

        if (mActivePointerId != null && mActivePointerId.intValue() == pointerId) {
            // The active pointer id is being removed. Mark it invalid and
            // adopt the first remaining pointer, if any.
            mActivePointerId = null;
            if (mCurrentPointerIdBits != 0) {
                mActivePointerId = Integer.numberOfTrailingZeros(mCurrentPointerIdBits);
            }
        }
        for (MotionStrategy strategy : mConfiguredStrategies.values()) {
            strategy.clearPointer(pointerId);
        }
    }

    /**
     * AOSP VelocityTracker.cpp#addMovement(nsecs_t, int, int, float): the
     * per-axis, per-pointer entry point used by {@link #addMovement(MotionEvent)}.
     */
    private void addMovement(long eventTime, int pointerId, int axis, float position) {
        if ((mCurrentPointerIdBits & (1 << pointerId)) != 0
                && eventTime - mLastEventTime > ASSUME_POINTER_STOPPED_TIME) {
            // No movements for too long: assume every pointer has stopped.
            mConfiguredStrategies.clear();
        }
        mLastEventTime = eventTime;

        mCurrentPointerIdBits |= (1 << pointerId);
        if (mActivePointerId == null) {
            mActivePointerId = pointerId;
        }

        MotionStrategy strategy = mConfiguredStrategies.get(axis);
        if (strategy == null) {
            configureStrategy(axis);
            strategy = mConfiguredStrategies.get(axis);
        }
        strategy.addMovement(eventTime, pointerId, position);
    }

    /**
     * AOSP VelocityTracker.cpp#addMovement(const MotionEvent&): each action
     * selects the axes to feed and the pointer bookkeeping to perform, then
     * every historical sample is added.
     */
    public void addMovement(MotionEvent event) {
        int actionMasked = event.getActionMasked();
        boolean planar = false;
        boolean scroll = false;
        switch (actionMasked) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_HOVER_ENTER:
                // Clear all pointers on down before adding the new movement.
                clear();
                planar = true;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                // Start a new trace for the pointer that just went down; the
                // client may still want the final velocity of one going up.
                clearPointer(event.getPointerId(event.getActionIndex()));
                planar = true;
                break;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_HOVER_MOVE:
                planar = true;
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if ((event.getFlags() & MotionEvent.FLAG_CANCELED) != 0) {
                    clearPointer(event.getPointerId(event.getActionIndex()));
                    return;
                }
                // AOSP falls through to ACTION_UP; the shared stop check below
                // is the same handling without a fall-through case.
                onPointerLifted(event);
                return;
            case MotionEvent.ACTION_UP:
                onPointerLifted(event);
                return;
            case MotionEvent.ACTION_SCROLL:
                scroll = true;
                break;
            case MotionEvent.ACTION_CANCEL:
                clear();
                return;
            default:
                // Ignore all other actions.
                return;
        }

        int historySize = event.getHistorySize();
        for (int h = 0; h <= historySize; h++) {
            long eventTime = sampleTimeNanos(event, h, historySize);
            for (int i = 0; i < event.getPointerCount(); i++) {
                int pointerId = event.getPointerId(i);
                if (planar) {
                    addMovement(eventTime, pointerId, MotionEvent.AXIS_X,
                            sampleAxisValue(event, MotionEvent.AXIS_X, i, h, historySize));
                    addMovement(eventTime, pointerId, MotionEvent.AXIS_Y,
                            sampleAxisValue(event, MotionEvent.AXIS_Y, i, h, historySize));
                }
                if (scroll) {
                    addMovement(eventTime, pointerId, MotionEvent.AXIS_SCROLL,
                            sampleAxisValue(event, MotionEvent.AXIS_SCROLL, i, h, historySize));
                }
            }
        }
    }

    /**
     * AOSP VelocityTracker.cpp#addMovement(const MotionEvent&), ACTION_UP /
     * ACTION_POINTER_UP arm: a liftoff after a stall discards the planar
     * traces so the pointer does not fling from stale data; the up position
     * itself is not added.
     */
    private void onPointerLifted(MotionEvent event) {
        if (event.getEventTimeNanos() - mLastEventTime > ASSUME_POINTER_STOPPED_TIME) {
            // We have not received any movements for too long. Assume every
            // pointer has stopped.
            mConfiguredStrategies.remove(MotionEvent.AXIS_X);
            mConfiguredStrategies.remove(MotionEvent.AXIS_Y);
        }
    }

    /**
     * Compute the current velocity in the given units. Only call this when
     * the velocity is actually needed, as it is relatively expensive.
     */
    public void computeCurrentVelocity(int units) {
        computeCurrentVelocity(units, Float.MAX_VALUE);
    }

    /**
     * AOSP VelocityTracker.cpp#getComputedVelocity: a per-axis, per-pointer
     * snapshot, each value scaled to {@code units} and clamped to
     * {@code [-maxVelocity, maxVelocity]}.
     */
    public void computeCurrentVelocity(int units, float maxVelocity) {
        Map<Integer, Map<Integer, Float>> computedVelocity = new HashMap<>();
        for (Map.Entry<Integer, MotionStrategy> entry : mConfiguredStrategies.entrySet()) {
            int axis = entry.getKey();
            int pointerBits = mCurrentPointerIdBits;
            while (pointerBits != 0) {
                int pointerId = Integer.numberOfTrailingZeros(pointerBits);
                pointerBits &= pointerBits - 1;
                Float velocity = getStrategyVelocity(axis, pointerId);
                if (velocity != null) {
                    float adjusted = velocity * units / 1000f;
                    adjusted = Math.max(-maxVelocity, Math.min(maxVelocity, adjusted));
                    computedVelocity.computeIfAbsent(axis, key -> new HashMap<>())
                            .put(pointerId, adjusted);
                }
            }
        }
        mComputedVelocity = computedVelocity;
    }

    /** AOSP VelocityTracker.java#getXVelocity(). */
    public float getXVelocity() {
        return getXVelocity(ACTIVE_POINTER_ID);
    }

    /** AOSP VelocityTracker.java#getYVelocity(). */
    public float getYVelocity() {
        return getYVelocity(ACTIVE_POINTER_ID);
    }

    /** AOSP VelocityTracker.java#getXVelocity(int). */
    public float getXVelocity(int id) {
        return getComputedVelocity(MotionEvent.AXIS_X, id);
    }

    /** AOSP VelocityTracker.java#getYVelocity(int). */
    public float getYVelocity(int id) {
        return getComputedVelocity(MotionEvent.AXIS_Y, id);
    }

    /** AOSP VelocityTracker.java#getAxisVelocity(int, int). */
    public float getAxisVelocity(int axis, int id) {
        return getComputedVelocity(axis, id);
    }

    /** AOSP VelocityTracker.java#getAxisVelocity(int). */
    public float getAxisVelocity(int axis) {
        return getComputedVelocity(axis, ACTIVE_POINTER_ID);
    }

    /**
     * core/jni/android_view_VelocityTracker.cpp#getVelocity: resolve the
     * active pointer for {@link #ACTIVE_POINTER_ID}, then read the last
     * computed snapshot; absent data reads as 0.
     */
    private float getComputedVelocity(int axis, int id) {
        if (id == ACTIVE_POINTER_ID && mActivePointerId != null) {
            id = mActivePointerId.intValue();
        }
        Map<Integer, Float> axisVelocities = mComputedVelocity.get(axis);
        if (axisVelocities == null) {
            return 0f;
        }
        Float velocity = axisVelocities.get(id);
        return velocity != null ? velocity : 0f;
    }

    /** AOSP VelocityTracker.cpp#getVelocity(axis, pointerId). */
    private Float getStrategyVelocity(int axis, int pointerId) {
        MotionStrategy strategy = mConfiguredStrategies.get(axis);
        if (strategy == null) {
            return null;
        }
        return strategy.getVelocity(pointerId);
    }

    /** AOSP VelocityTracker.cpp#configureStrategy. */
    private void configureStrategy(int axis) {
        boolean differential = axis == MotionEvent.AXIS_SCROLL;
        if (differential || mStrategy == STRATEGY_DEFAULT) {
            mConfiguredStrategies.put(
                    axis, createStrategy(defaultStrategyForAxis(axis), differential));
        } else {
            mConfiguredStrategies.put(axis, createStrategy(mStrategy, false));
        }
    }

    /** AOSP VelocityTracker.cpp#DEFAULT_STRATEGY_BY_AXIS. */
    private static int defaultStrategyForAxis(int axis) {
        switch (axis) {
            case MotionEvent.AXIS_X:
            case MotionEvent.AXIS_Y:
                return STRATEGY_LSQ2;
            case MotionEvent.AXIS_SCROLL:
                return STRATEGY_IMPULSE;
            default:
                throw new IllegalArgumentException("Unsupported velocity axis " + axis);
        }
    }

    /** AOSP VelocityTracker.cpp#createStrategy. */
    private static MotionStrategy createStrategy(int strategy, boolean deltaValues) {
        switch (strategy) {
            case STRATEGY_IMPULSE:
                return new ImpulseStrategy(deltaValues);
            case STRATEGY_LSQ1:
                return new LeastSquaresStrategy(1, WEIGHTING_NONE);
            case STRATEGY_LSQ2:
                return new LeastSquaresStrategy(2, WEIGHTING_NONE);
            case STRATEGY_LSQ3:
                return new LeastSquaresStrategy(3, WEIGHTING_NONE);
            case STRATEGY_WLSQ2_DELTA:
                return new LeastSquaresStrategy(2, WEIGHTING_DELTA);
            case STRATEGY_WLSQ2_CENTRAL:
                return new LeastSquaresStrategy(2, WEIGHTING_CENTRAL);
            case STRATEGY_WLSQ2_RECENT:
                return new LeastSquaresStrategy(2, WEIGHTING_RECENT);
            case STRATEGY_INT1:
                return new IntegratingStrategy(1);
            case STRATEGY_INT2:
                return new IntegratingStrategy(2);
            case STRATEGY_LEGACY:
                return new LegacyStrategy();
            default:
                throw new IllegalArgumentException("Invalid velocity strategy " + strategy);
        }
    }

    /** AOSP VelocityTracker.java#toStrategyId. */
    private static int strategyIdFromName(String strategy) {
        switch (strategy) {
            case "impulse":
                return STRATEGY_IMPULSE;
            case "lsq1":
                return STRATEGY_LSQ1;
            case "lsq2":
                return STRATEGY_LSQ2;
            case "lsq3":
                return STRATEGY_LSQ3;
            case "wlsq2-delta":
                return STRATEGY_WLSQ2_DELTA;
            case "wlsq2-central":
                return STRATEGY_WLSQ2_CENTRAL;
            case "wlsq2-recent":
                return STRATEGY_WLSQ2_RECENT;
            case "int1":
                return STRATEGY_INT1;
            case "int2":
                return STRATEGY_INT2;
            case "legacy":
                return STRATEGY_LEGACY;
            default:
                return STRATEGY_DEFAULT;
        }
    }

    /**
     * AOSP's native MotionEvent stores the current sample at index
     * {@code historySize}; this framework keeps prior samples only in
     * {@link MotionEvent#getHistorySize} and the current one separately, so
     * the last index reads the live sample. AOSP event times are nanoseconds
     * and every tracker constant is expressed in them, but this framework's
     * {@link MotionEvent} carries milliseconds, so the value is widened here.
     */
    private static long sampleTimeNanos(MotionEvent event, int historyPos, int historySize) {
        return historyPos < historySize
                ? event.getHistoricalEventTimeNanos(historyPos)
                : event.getEventTimeNanos();
    }

    /** Companion to {@link #sampleTimeNanos} for a per-pointer axis value. */
    private static float sampleAxisValue(
            MotionEvent event, int axis, int pointerIndex, int historyPos, int historySize) {
        // Event resampling is not modelled by the shell, so no sample is
        // skipped here (AOSP drops resampled ones).
        if (historyPos < historySize) {
            return event.getHistoricalAxisValue(axis, pointerIndex, historyPos);
        }
        return event.getAxisValue(axis, pointerIndex);
    }

    /** One movement sample: an event time and a position on one axis. */
    private static final class Movement {
        final long eventTime;
        final float position;

        Movement(long eventTime, float position) {
            this.eventTime = eventTime;
            this.position = position;
        }
    }

    /**
     * VelocityTracker.h#RingBuffer&lt;Movement&gt; at
     * {@code HISTORY_SIZE}: index 0 is the oldest sample, and pushing onto a
     * full buffer evicts the front. Backed by a list because the LSQ fit
     * reads samples by index.
     */
    private static final class Movements {
        private final List<Movement> samples = new ArrayList<>(HISTORY_SIZE);

        int size() {
            return samples.size();
        }

        Movement get(int index) {
            return samples.get(index);
        }

        Movement front() {
            return samples.get(0);
        }

        Movement back() {
            return samples.get(samples.size() - 1);
        }

        void popFront() {
            samples.remove(0);
        }

        void popBack() {
            samples.remove(samples.size() - 1);
        }

        void pushBack(Movement movement) {
            if (samples.size() == HISTORY_SIZE) {
                samples.remove(0);
            }
            samples.add(movement);
        }
    }

    /** VelocityTracker.h#VelocityTrackerStrategy: one algorithm per axis. */
    private interface MotionStrategy {
        void clearPointer(int pointerId);

        void addMovement(long eventTime, int pointerId, float position);

        /** Null when there is no data for the pointer, mirroring std::optional. */
        Float getVelocity(int pointerId);
    }

    /** VelocityTracker.h#AccumulatingVelocityTrackerStrategy. */
    private abstract static class AccumulatingStrategy implements MotionStrategy {
        private final Map<Integer, Movements> movementsByPointer = new HashMap<>();
        private final long horizonNanos;
        private final boolean maintainHorizonDuringAdd;

        AccumulatingStrategy(long horizonNanos, boolean maintainHorizonDuringAdd) {
            this.horizonNanos = horizonNanos;
            this.maintainHorizonDuringAdd = maintainHorizonDuringAdd;
        }

        @Override
        public void clearPointer(int pointerId) {
            movementsByPointer.remove(pointerId);
        }

        @Override
        public void addMovement(long eventTime, int pointerId, float position) {
            Movements movements = movementsByPointer.computeIfAbsent(
                    pointerId, key -> new Movements());
            int size = movements.size();

            if (size != 0 && movements.back().eventTime == eventTime) {
                // ACTION_POINTER_DOWN can arrive at the same event time as the
                // ACTION_MOVE that carried the updated coordinates; keep the
                // later sample only.
                movements.popBack();
            }
            movements.pushBack(new Movement(eventTime, position));

            if (maintainHorizonDuringAdd) {
                while (eventTime - movements.front().eventTime > horizonNanos) {
                    movements.popFront();
                }
            }
        }

        final Movements movementsFor(int pointerId) {
            return movementsByPointer.get(pointerId);
        }
    }

    /**
     * VelocityTracker.h#LeastSquaresVelocityTrackerStrategy: fits a
     * polynomial of {@code mDegree} to the samples within the horizon and
     * returns its slope. Degree 2 with no weighting takes the specialized fit
     * AOSP also uses for the default X/Y strategy.
     */
    private static final class LeastSquaresStrategy extends AccumulatingStrategy {
        private final int degree;
        private final int weighting;

        LeastSquaresStrategy(int degree, int weighting) {
            super(LSQ_HORIZON, true);
            this.degree = degree;
            this.weighting = weighting;
        }

        @Override
        public Float getVelocity(int pointerId) {
            Movements movements = movementsFor(pointerId);
            if (movements == null) {
                return null;
            }
            int size = movements.size();
            if (size == 0) {
                return null;
            }

            int fitDegree = Math.min(degree, size - 1);
            if (fitDegree <= 0) {
                return null;
            }
            if (fitDegree == 2 && weighting == WEIGHTING_NONE) {
                return solveUnweightedLeastSquaresDeg2(movements);
            }

            // General case: samples in reverse time order (time is negative
            // age in seconds) fitted by an Nth degree polynomial.
            float[] positions = new float[size];
            float[] weights = new float[size];
            float[] time = new float[size];
            Movement newest = movements.back();
            int index = 0;
            for (int i = size - 1; i >= 0; i--) {
                Movement movement = movements.get(i);
                long age = newest.eventTime - movement.eventTime;
                positions[index] = movement.position;
                weights[index] = chooseWeight(movements, i);
                time[index] = -age * SECONDS_PER_NANO;
                index++;
            }
            return solveLeastSquares(time, positions, weights, fitDegree + 1);
        }

        /** VelocityTracker.cpp#solveUnweightedLeastSquaresDeg2. */
        private static Float solveUnweightedLeastSquaresDeg2(Movements movements) {
            float sumsX = 0;
            float sumsXY = 0;
            float sumsY = 0;
            float sumsX2 = 0;
            float sumsX3 = 0;
            float sumsX2Y = 0;
            float sumsX4 = 0;

            int count = movements.size();
            Movement newest = movements.back();
            for (int i = 0; i < count; i++) {
                Movement movement = movements.get(i);
                long age = newest.eventTime - movement.eventTime;
                float x = -age * SECONDS_PER_NANO;
                float y = movement.position;
                float x2 = x * x;
                float x3 = x2 * x;
                float x4 = x3 * x;
                sumsX += x;
                sumsX2 += x2;
                sumsXY += x * y;
                sumsX2Y += x2 * y;
                sumsY += y;
                sumsX3 += x3;
                sumsX4 += x4;
            }

            float sxx = sumsX2 - sumsX * sumsX / count;
            float sxy = sumsXY - sumsX * sumsY / count;
            float sxx2 = sumsX3 - sumsX * sumsX2 / count;
            float sx2y = sumsX2Y - sumsX2 * sumsY / count;
            float sx2x2 = sumsX4 - sumsX2 * sumsX2 / count;

            float denominator = sxx * sx2x2 - sxx2 * sxx2;
            if (Float.compare(denominator, 0f) == 0) {
                // Degenerate data: no velocity estimate.
                return null;
            }
            return (sxy * sx2x2 - sx2y * sxx2) / denominator;
        }

        /**
         * VelocityTracker.cpp#solveLeastSquares: QR-decomposition solution of
         * a weighted polynomial fit; returns the linear coefficient (the
         * velocity) or null when the basis is rank-deficient.
         */
        private static Float solveLeastSquares(float[] x, float[] y, float[] w, int n) {
            int m = x.length;

            // Expand the X vector to a weighted matrix A, column-major.
            float[][] a = new float[n][m];
            for (int h = 0; h < m; h++) {
                a[0][h] = w[h];
                for (int i = 1; i < n; i++) {
                    a[i][h] = a[i - 1][h] * x[h];
                }
            }

            // Gram-Schmidt process: A = QR.
            float[][] q = new float[n][m];
            float[][] r = new float[n][n];
            for (int j = 0; j < n; j++) {
                for (int h = 0; h < m; h++) {
                    q[j][h] = a[j][h];
                }
                for (int i = 0; i < j; i++) {
                    float dot = vectorDot(q[j], q[i], m);
                    for (int h = 0; h < m; h++) {
                        q[j][h] -= dot * q[i][h];
                    }
                }
                float norm = vectorNorm(q[j], m);
                if (norm < 0.000001f) {
                    // Vectors are linearly dependent: no solution.
                    return null;
                }
                float invNorm = 1.0f / norm;
                for (int h = 0; h < m; h++) {
                    q[j][h] *= invNorm;
                }
                for (int i = 0; i < n; i++) {
                    r[j][i] = i < j ? 0 : vectorDot(q[j], a[i], m);
                }
            }

            // Solve R B = Qt W Y for B, back-substituting the triangular R.
            float[] wy = new float[m];
            for (int h = 0; h < m; h++) {
                wy[h] = y[h] * w[h];
            }
            float[] b = new float[n];
            for (int i = n; i != 0; ) {
                i--;
                b[i] = vectorDot(q[i], wy, m);
                for (int j = n - 1; j > i; j--) {
                    b[i] -= r[i][j] * b[j];
                }
                b[i] /= r[i][i];
            }
            return b[1];
        }

        /** VelocityTracker.cpp#chooseWeight. */
        private float chooseWeight(Movements movements, int index) {
            int size = movements.size();
            switch (weighting) {
                case WEIGHTING_DELTA: {
                    // Weight points that "cover" a shorter time span less.
                    if (index == size - 1) {
                        return 1.0f;
                    }
                    float deltaMillis =
                            (movements.get(index + 1).eventTime - movements.get(index).eventTime)
                                    * 0.000001f;
                    if (deltaMillis < 0) {
                        return 0.5f;
                    }
                    if (deltaMillis < 10) {
                        return 0.5f + deltaMillis * 0.05f;
                    }
                    return 1.0f;
                }
                case WEIGHTING_CENTRAL: {
                    // Weigh very recent and very old points less.
                    float ageMillis = (movements.back().eventTime - movements.get(index).eventTime)
                            * 0.000001f;
                    if (ageMillis < 0) {
                        return 0.5f;
                    }
                    if (ageMillis < 10) {
                        return 0.5f + ageMillis * 0.05f;
                    }
                    if (ageMillis < 50) {
                        return 1.0f;
                    }
                    if (ageMillis < 60) {
                        return 0.5f + (60 - ageMillis) * 0.05f;
                    }
                    return 0.5f;
                }
                case WEIGHTING_RECENT: {
                    // Weigh older points less.
                    float ageMillis = (movements.back().eventTime - movements.get(index).eventTime)
                            * 0.000001f;
                    if (ageMillis < 50) {
                        return 1.0f;
                    }
                    if (ageMillis < 100) {
                        return 0.5f + (100 - ageMillis) * 0.01f;
                    }
                    return 0.5f;
                }
                case WEIGHTING_NONE:
                default:
                    return 1.0f;
            }
        }

        private static float vectorDot(float[] a, float[] b, int m) {
            float result = 0;
            for (int i = 0; i < m; i++) {
                result += a[i] * b[i];
            }
            return result;
        }

        private static float vectorNorm(float[] a, int m) {
            float result = 0;
            for (int i = 0; i < m; i++) {
                result += a[i] * a[i];
            }
            return (float) Math.sqrt(result);
        }
    }

    /**
     * VelocityTracker.h#IntegratingVelocityTrackerStrategy: an integrating
     * (alpha-beta style) filter over the running position estimate.
     */
    private static final class IntegratingStrategy implements MotionStrategy {
        private final State[] pointerState = new State[MAX_POINTER_ID + 1];
        private final int degree;
        private int pointerIdBits;

        IntegratingStrategy(int degree) {
            this.degree = degree;
            for (int i = 0; i < pointerState.length; i++) {
                pointerState[i] = new State();
            }
        }

        @Override
        public void clearPointer(int pointerId) {
            pointerIdBits &= ~(1 << pointerId);
        }

        @Override
        public void addMovement(long eventTime, int pointerId, float position) {
            State state = pointerState[pointerId];
            if ((pointerIdBits & (1 << pointerId)) != 0) {
                updateState(state, eventTime, position);
            } else {
                initState(state, eventTime, position);
            }
            pointerIdBits |= 1 << pointerId;
        }

        @Override
        public Float getVelocity(int pointerId) {
            if ((pointerIdBits & (1 << pointerId)) != 0) {
                return pointerState[pointerId].velocity;
            }
            return null;
        }

        private static void initState(State state, long eventTime, float position) {
            state.updateTime = eventTime;
            state.degree = 0;
            state.position = position;
            state.accel = 0;
            state.velocity = 0;
        }

        private void updateState(State state, long eventTime, float position) {
            long minTimeDelta = 2 * NANOS_PER_MS;
            float filterTimeConstant = 0.010f;
            if (eventTime <= state.updateTime + minTimeDelta) {
                return;
            }

            float dt = (eventTime - state.updateTime) * 1e-9f;
            state.updateTime = eventTime;

            float velocity = (position - state.position) / dt;
            if (state.degree == 0) {
                state.velocity = velocity;
                state.degree = 1;
            } else {
                float alpha = dt / (filterTimeConstant + dt);
                if (degree == 1) {
                    state.velocity += (velocity - state.velocity) * alpha;
                } else {
                    float accel = (velocity - state.velocity) / dt;
                    if (state.degree == 1) {
                        state.accel = accel;
                        state.degree = 2;
                    } else {
                        state.accel += (accel - state.accel) * alpha;
                    }
                    state.velocity += (state.accel * dt) * alpha;
                }
            }
            state.position = position;
        }

        /** Per-pointer filter state (VelocityTracker.h#State). */
        private static final class State {
            long updateTime;
            int degree;
            float position;
            float accel;
            float velocity;
        }
    }

    /**
     * VelocityTracker.h#LegacyVelocityTrackerStrategy: an exponentially
     * weighted average over samples no older than the horizon, keeping the
     * first sample older than the horizon as the reference.
     */
    private static final class LegacyStrategy extends AccumulatingStrategy {
        LegacyStrategy() {
            super(LEGACY_HORIZON, false);
        }

        @Override
        public Float getVelocity(int pointerId) {
            Movements movements = movementsFor(pointerId);
            if (movements == null) {
                return null;
            }
            int size = movements.size();
            if (size == 0) {
                return null;
            }

            Movement newest = movements.back();
            long minTime = newest.eventTime - LEGACY_HORIZON;
            int oldestIndex = size - 1;
            for (int i = size - 1; i >= 0; i--) {
                if (movements.get(i).eventTime < minTime) {
                    break;
                }
                oldestIndex = i;
            }

            float accumVelocity = 0;
            int samplesUsed = 0;
            Movement oldest = movements.get(oldestIndex);
            float oldestPosition = oldest.position;
            long lastDuration = 0;
            for (int i = oldestIndex; i < size; i++) {
                Movement movement = movements.get(i);
                long duration = movement.eventTime - oldest.eventTime;
                // A short gap can overestimate the velocity; require a
                // minimum duration between samples.
                if (duration >= MIN_DURATION) {
                    float scale = 1000000000.0f / duration;
                    float velocity = (movement.position - oldestPosition) * scale;
                    accumVelocity =
                            (accumVelocity * lastDuration + velocity * duration)
                                    / (duration + lastDuration);
                    lastDuration = duration;
                    samplesUsed++;
                }
            }

            if (samplesUsed != 0) {
                return accumVelocity;
            }
            return null;
        }
    }

    /**
     * VelocityTracker.h#ImpulseVelocityTrackerStrategy: models the
     * touchscreen as a physical object and converts the work done on it into
     * a final velocity.
     */
    private static final class ImpulseStrategy extends AccumulatingStrategy {
        private final boolean deltaValues;

        ImpulseStrategy(boolean deltaValues) {
            super(IMPULSE_HORIZON, true);
            this.deltaValues = deltaValues;
        }

        @Override
        public Float getVelocity(int pointerId) {
            Movements movements = movementsFor(pointerId);
            if (movements == null) {
                return null;
            }
            int size = movements.size();
            if (size == 0) {
                return null;
            }

            float work = 0;
            for (int i = 0; i < size - 1; i++) {
                Movement movement = movements.get(i);
                Movement nextMovement = movements.get(i + 1);
                float previousVelocity = kineticEnergyToVelocity(work);
                float delta = deltaValues
                        ? nextMovement.position
                        : nextMovement.position - movement.position;
                float currentVelocity =
                        delta / (SECONDS_PER_NANO * (nextMovement.eventTime - movement.eventTime));
                work += (currentVelocity - previousVelocity) * Math.abs(currentVelocity);
                if (i == 0) {
                    // Initial condition: the surface is already moving at the
                    // oldest sample's velocity.
                    work *= 0.5f;
                }
            }
            return kineticEnergyToVelocity(work);
        }

        private static float kineticEnergyToVelocity(float work) {
            final float sqrt2 = 1.41421356237f;
            return (work < 0 ? -1.0f : 1.0f) * (float) Math.sqrt(Math.abs(work)) * sqrt2;
        }
    }
}
