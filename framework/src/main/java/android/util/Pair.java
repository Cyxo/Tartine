package android.util;

import java.util.Objects;

/** AOSP Pair: an immutable two-value tuple. */
    public class Pair<F, S> {

    public final F first;
    public final S second;

    public Pair(F arg0, S arg1) {
        first = arg0;
        second = arg1;
    }

    public static <A, B> Pair<A, B> create(A arg0, B arg1) {
        return new Pair<>(arg0, arg1);
    }

    public boolean equals(Object arg0) {
        if (!(arg0 instanceof Pair)) {
            return false;
        }
        Pair<?, ?> other = (Pair<?, ?>) arg0;
        return Objects.equals(first, other.first)
                && Objects.equals(second, other.second);
    }

    public int hashCode() {
        return Objects.hashCode(first) * 31 + Objects.hashCode(second);
    }

    public String toString() {
        return "Pair{" + first + ", " + second + '}';
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public Pair() {
            this(null, null);
        }
    }
