package android.view;

import android.graphics.Insets;
import android.graphics.Rect;
import android.util.Size;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * AOSP WindowInsets against a desktop window: the platform has no system
 * bars, IME, cutout or gesture area, so every inset edge starts at zero. The
 * window frame is still tracked so Compose can query it, and the copy /
 * consume / inset / Builder operations keep their AOSP value semantics:
 * per-type live and max insets, a visibility map, and the legacy compat
 * getters (system window = status/navigation/caption bars).
 */
    public class WindowInsets {

    public static WindowInsets CONSUMED;

    // AOSP WindowInsets.Type tags.
    private static final int STATUS_BARS = 1 << 0;
    private static final int NAVIGATION_BARS = 1 << 1;
    private static final int CAPTION_BAR = 1 << 2;
    private static final int IME = 1 << 3;
    private static final int SYSTEM_GESTURES = 1 << 4;
    private static final int MANDATORY_SYSTEM_GESTURES = 1 << 5;
    private static final int TAPPABLE_ELEMENT = 1 << 6;
    private static final int DISPLAY_CUTOUT = 1 << 7;
    private static final int WINDOW_DECOR = 1 << 8;
    private static final int SYSTEM_OVERLAYS = 1 << 9;
    private static final int FIRST = STATUS_BARS;
    private static final int LAST = SYSTEM_OVERLAYS;
    private static final int SIZE = 10;
    private static final int ALL_TYPES = (1 << SIZE) - 1;
    private static final int DEFAULT_VISIBLE = ALL_TYPES & ~IME;

    private final Insets[] typeInsets;
    private final Insets[] typeMaxInsets;
    private final boolean[] typeVisibility;
    private final Rect[][] typeBoundingRects;
    private final Rect[][] typeMaxBoundingRects;
    private final DisplayCutout displayCutout;
    private final DisplayShape displayShape;
    private final RoundedCorner[] roundedCorners;
    private final Rect privacyIndicatorBounds;
    private final int frameWidth;
    private final int frameHeight;
    private final boolean systemWindowConsumed;
    private final boolean stableConsumed;
    private final boolean round;

    static {
        CONSUMED = new WindowInsets(null, null, new boolean[SIZE], null, null,
                null, null, null, null, false, true, false, 0, 0);
    }

    /** AOSP WindowInsets(WindowInsets): a field copy. */
    public WindowInsets(WindowInsets other) {
        this(other.typeInsets, other.typeMaxInsets, other.typeVisibility,
                other.typeBoundingRects, other.typeMaxBoundingRects,
                other.displayCutout, other.displayShape, other.roundedCorners,
                other.privacyIndicatorBounds, other.systemWindowConsumed,
                other.stableConsumed, other.round, other.frameWidth,
                other.frameHeight);
    }

    private WindowInsets(Insets[] typeInsets, Insets[] typeMaxInsets,
            boolean[] typeVisibility, Rect[][] typeBoundingRects,
            Rect[][] typeMaxBoundingRects, DisplayCutout displayCutout,
            DisplayShape displayShape, RoundedCorner[] roundedCorners,
            Rect privacyIndicatorBounds, boolean systemWindowConsumed,
            boolean stableConsumed, boolean round, int frameWidth,
            int frameHeight) {
        this.systemWindowConsumed = systemWindowConsumed || typeInsets == null;
        this.typeInsets = this.systemWindowConsumed
                ? new Insets[SIZE] : typeInsets.clone();
        this.stableConsumed = stableConsumed || typeMaxInsets == null;
        this.typeMaxInsets = this.stableConsumed
                ? new Insets[SIZE] : typeMaxInsets.clone();
        this.typeVisibility = typeVisibility == null
                ? new boolean[SIZE] : typeVisibility.clone();
        this.typeBoundingRects = this.systemWindowConsumed
                || typeBoundingRects == null
                ? new Rect[SIZE][] : typeBoundingRects.clone();
        this.typeMaxBoundingRects = this.stableConsumed
                || typeMaxBoundingRects == null
                ? new Rect[SIZE][] : typeMaxBoundingRects.clone();
        this.displayCutout = displayCutout;
        this.displayShape = displayShape;
        this.roundedCorners = roundedCorners == null
                ? new RoundedCorner[SIZE] : roundedCorners.clone();
        this.privacyIndicatorBounds = privacyIndicatorBounds;
        this.round = round;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
    }

    /** The shell's desktop insets: no system decorations, full window frame. */
    static WindowInsets desktop(int width, int height) {
        Insets[] live = new Insets[SIZE];
        Insets[] max = new Insets[SIZE];
        boolean[] visible = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) {
            live[i] = Insets.NONE;
            max[i] = Insets.NONE;
            visible[i] = ((1 << i) & DEFAULT_VISIBLE) != 0;
        }
        return new WindowInsets(live, max, visible, null, null, null, null,
                null, null, false, false, false, Math.max(0, width),
                Math.max(0, height));
    }

    public WindowInsets consumeDisplayCutout() {
        return new WindowInsets(typeInsets, typeMaxInsets, typeVisibility,
                typeBoundingRects, typeMaxBoundingRects, null, displayShape,
                roundedCorners, privacyIndicatorBounds, systemWindowConsumed,
                stableConsumed, round, frameWidth, frameHeight);
    }

    /** AOSP consumeStableInsets: a no-op in the current platform. */
    public WindowInsets consumeStableInsets() {
        return this;
    }

    public WindowInsets consumeSystemWindowInsets() {
        return new WindowInsets(null, null, typeVisibility, null, null,
                displayCutout, displayShape, roundedCorners,
                privacyIndicatorBounds, true, true, round, frameWidth,
                frameHeight);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WindowInsets)) {
            return false;
        }
        WindowInsets insets = (WindowInsets) other;
        return systemWindowConsumed == insets.systemWindowConsumed
                && stableConsumed == insets.stableConsumed
                && round == insets.round
                && frameWidth == insets.frameWidth
                && frameHeight == insets.frameHeight
                && Arrays.equals(typeInsets, insets.typeInsets)
                && Arrays.equals(typeMaxInsets, insets.typeMaxInsets)
                && Arrays.equals(typeVisibility, insets.typeVisibility)
                && Arrays.deepEquals(typeBoundingRects,
                        insets.typeBoundingRects)
                && Arrays.deepEquals(typeMaxBoundingRects,
                        insets.typeMaxBoundingRects)
                && Objects.equals(displayCutout, insets.displayCutout)
                && Objects.equals(displayShape, insets.displayShape)
                && Objects.equals(privacyIndicatorBounds,
                        insets.privacyIndicatorBounds);
    }

    public List<Rect> getBoundingRects(int typeMask) {
        return getBoundingRects(typeBoundingRects, typeMask);
    }

    public List<Rect> getBoundingRectsIgnoringVisibility(int typeMask) {
        if ((typeMask & IME) != 0) {
            throw new IllegalArgumentException(
                    "Unable to query the bounding rects for IME");
        }
        return getBoundingRects(typeMaxBoundingRects, typeMask);
    }

    public DisplayCutout getDisplayCutout() {
        return displayCutout;
    }

    public DisplayShape getDisplayShape() {
        return displayShape;
    }

    public Size getFrame() {
        return new Size(frameWidth, frameHeight);
    }

    public Insets getInsets(int typeMask) {
        return collect(typeInsets, typeMask);
    }

    public Insets getInsetsIgnoringVisibility(int typeMask) {
        if ((typeMask & IME) != 0) {
            throw new IllegalArgumentException(
                    "Unable to query the maximum insets for IME");
        }
        return collect(typeMaxInsets, typeMask);
    }

    public Insets getMandatorySystemGestureInsets() {
        return collect(typeInsets, MANDATORY_SYSTEM_GESTURES);
    }

    public Rect getPrivacyIndicatorBounds() {
        return privacyIndicatorBounds;
    }

    public RoundedCorner getRoundedCorner(int position) {
        if (position < 0 || position >= roundedCorners.length) {
            return null;
        }
        return roundedCorners[position];
    }

    public int getStableInsetBottom() {
        return getStableInsets().bottom;
    }

    public int getStableInsetLeft() {
        return getStableInsets().left;
    }

    public int getStableInsetRight() {
        return getStableInsets().right;
    }

    public int getStableInsetTop() {
        return getStableInsets().top;
    }

    public Insets getStableInsets() {
        return collect(typeMaxInsets, systemBars());
    }

    public Insets getSystemGestureInsets() {
        return collect(typeInsets, SYSTEM_GESTURES);
    }

    public int getSystemWindowInsetBottom() {
        return getSystemWindowInsets().bottom;
    }

    public int getSystemWindowInsetLeft() {
        return getSystemWindowInsets().left;
    }

    public int getSystemWindowInsetRight() {
        return getSystemWindowInsets().right;
    }

    public int getSystemWindowInsetTop() {
        return getSystemWindowInsets().top;
    }

    /**
     * AOSP legacy getter: the compat type set a {@code WindowInsets} carries,
     * which for builders and platform padding is the system bars. The IME is
     * included manually when the compat policy ignores visibility.
     */
    public Insets getSystemWindowInsets() {
        return collect(typeInsets, systemBars());
    }

    public Insets getTappableElementInsets() {
        return collect(typeInsets, TAPPABLE_ELEMENT);
    }

    public boolean hasInsets() {
        return !collect(typeInsets, ALL_TYPES).equals(Insets.NONE)
                || !collect(typeMaxInsets, ALL_TYPES)
                        .equals(Insets.NONE)
                || displayCutout != null || hasRoundedCorners();
    }

    public boolean hasStableInsets() {
        return !getStableInsets().equals(Insets.NONE);
    }

    public boolean hasSystemWindowInsets() {
        return !getSystemWindowInsets().equals(Insets.NONE);
    }

    public int hashCode() {
        return Objects.hash(Arrays.hashCode(typeInsets),
                Arrays.hashCode(typeMaxInsets),
                Arrays.hashCode(typeVisibility),
                Arrays.deepHashCode(typeBoundingRects),
                Arrays.deepHashCode(typeMaxBoundingRects), displayCutout,
                displayShape, privacyIndicatorBounds, systemWindowConsumed,
                stableConsumed, round, frameWidth, frameHeight);
    }

    public WindowInsets inset(Insets insets) {
        return inset(insets.left, insets.top, insets.right, insets.bottom);
    }

    public WindowInsets inset(int left, int top, int right, int bottom) {
        return new WindowInsets(
                systemWindowConsumed
                        ? null : insetInsets(typeInsets, left, top, right,
                                bottom),
                stableConsumed
                        ? null : insetInsets(typeMaxInsets, left, top, right,
                                bottom),
                typeVisibility, typeBoundingRects, typeMaxBoundingRects,
                displayCutout, displayShape, roundedCorners,
                privacyIndicatorBounds, systemWindowConsumed, stableConsumed,
                round, Math.max(0, frameWidth - left - right),
                Math.max(0, frameHeight - top - bottom));
    }

    public boolean isConsumed() {
        return systemWindowConsumed && stableConsumed && displayCutout == null;
    }

    public boolean isRound() {
        return round;
    }

    public boolean isVisible(int typeMask) {
        for (int type = FIRST; type <= LAST; type = type << 1) {
            if ((typeMask & type) == 0) {
                continue;
            }
            if (!typeVisibility[indexOf(type)]) {
                return false;
            }
        }
        return true;
    }

    public WindowInsets replaceSystemWindowInsets(Rect insets) {
        return replaceSystemWindowInsets(insets.left, insets.top,
                insets.right, insets.bottom);
    }

    public WindowInsets replaceSystemWindowInsets(int left, int top,
            int right, int bottom) {
        if (systemWindowConsumed) {
            return this;
        }
        return new Builder(this)
                .setSystemWindowInsets(Insets.of(left, top, right, bottom))
                .build();
    }

    public String toString() {
        StringBuilder result = new StringBuilder("WindowInsets{\n    ");
        for (int i = 0; i < SIZE; i++) {
            Insets insets = typeInsets[i];
            Insets maxInsets = typeMaxInsets[i];
            boolean visible = typeVisibility[i];
            if (!Insets.NONE.equals(insets)
                    || !Insets.NONE.equals(maxInsets) || visible) {
                result.append(1 << i).append('=').append(insets)
                        .append(" max=").append(maxInsets)
                        .append(" visible=").append(visible)
                        .append("\n    ");
            }
        }
        return result.append('}').toString();
    }

    private Insets collect(Insets[] map, int typeMask) {
        Insets result = null;
        for (int type = FIRST; type <= LAST; type = type << 1) {
            if ((typeMask & type) == 0) {
                continue;
            }
            Insets insets = map[indexOf(type)];
            if (insets == null) {
                continue;
            }
            result = result == null ? insets : Insets.max(result, insets);
        }
        return result == null ? Insets.NONE : result;
    }

    private static List<Rect> getBoundingRects(Rect[][] map,
            int typeMask) {
        List<Rect> result = new ArrayList<>();
        for (int type = FIRST; type <= LAST; type = type << 1) {
            if ((typeMask & type) == 0) {
                continue;
            }
            Rect[] rects = map[indexOf(type)];
            if (rects != null) {
                Collections.addAll(result, rects);
            }
        }
        return result;
    }

    private static Insets[] insetInsets(Insets[] map, int left, int top,
            int right, int bottom) {
        Insets[] result = map.clone();
        for (int i = 0; i < SIZE; i++) {
            Insets insets = map[i];
            if (insets == null) {
                continue;
            }
            Insets reduced = Insets.of(
                    Math.max(0, insets.left - left),
                    Math.max(0, insets.top - top),
                    Math.max(0, insets.right - right),
                    Math.max(0, insets.bottom - bottom));
            result[i] = reduced;
        }
        return result;
    }

    private static void setInsets(Insets[] map, int typeMask, Insets insets) {
        for (int type = FIRST; type <= LAST; type = type << 1) {
            if ((typeMask & type) != 0) {
                map[indexOf(type)] = insets;
            }
        }
    }

    private static void assignCompatInsets(Insets[] map, Insets insets) {
        map[indexOf(STATUS_BARS)] =
                Insets.of(0, insets.top, 0, 0);
        map[indexOf(NAVIGATION_BARS)] =
                Insets.of(insets.left, 0, insets.right, insets.bottom);
    }

    private static int systemBars() {
        return STATUS_BARS | NAVIGATION_BARS | CAPTION_BAR;
    }

    private static int indexOf(int type) {
        switch (type) {
            case STATUS_BARS:
                return 0;
            case NAVIGATION_BARS:
                return 1;
            case CAPTION_BAR:
                return 2;
            case IME:
                return 3;
            case SYSTEM_GESTURES:
                return 4;
            case MANDATORY_SYSTEM_GESTURES:
                return 5;
            case TAPPABLE_ELEMENT:
                return 6;
            case DISPLAY_CUTOUT:
                return 7;
            case WINDOW_DECOR:
                return 8;
            case SYSTEM_OVERLAYS:
                return 9;
            default:
                throw new IllegalArgumentException(
                        "type needs to be >= FIRST and <= LAST, type=" + type);
        }
    }

    private boolean hasRoundedCorners() {
        for (RoundedCorner corner : roundedCorners) {
            if (corner != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * AOSP WindowInsets.Type: the bit tags consumers use to select an inset
     * group. The API exposes static accessors only, exactly like the
     * platform class.
     */
    public static final class Type {

        private Type() {
        }

        public static int statusBars() {
            return STATUS_BARS;
        }

        public static int navigationBars() {
            return NAVIGATION_BARS;
        }

        public static int captionBar() {
            return CAPTION_BAR;
        }

        public static int ime() {
            return IME;
        }

        public static int systemGestures() {
            return SYSTEM_GESTURES;
        }

        public static int mandatorySystemGestures() {
            return MANDATORY_SYSTEM_GESTURES;
        }

        public static int tappableElement() {
            return TAPPABLE_ELEMENT;
        }

        public static int displayCutout() {
            return DISPLAY_CUTOUT;
        }

        public static int systemBars() {
            return STATUS_BARS | NAVIGATION_BARS | CAPTION_BAR;
        }

        public static int systemOverlays() {
            return SYSTEM_OVERLAYS;
        }
    }

    /** AOSP WindowInsets.Builder: accumulates per-type insets and visibility. */
    public static final class Builder {

        private final Insets[] typeInsets = new Insets[SIZE];
        private final Insets[] typeMaxInsets = new Insets[SIZE];
        private final boolean[] typeVisibility = new boolean[SIZE];
        private final Rect[][] typeBoundingRects = new Rect[SIZE][];
        private final Rect[][] typeMaxBoundingRects = new Rect[SIZE][];
        private final RoundedCorner[] roundedCorners =
                new RoundedCorner[SIZE];
        private boolean systemInsetsConsumed = true;
        private boolean stableInsetsConsumed = true;
        private DisplayCutout displayCutout;
        private DisplayShape displayShape;
        private Rect privacyIndicatorBounds;
        private boolean round;
        private int frameWidth;
        private int frameHeight;

        public Builder() {
        }

        public Builder(WindowInsets insets) {
            System.arraycopy(insets.typeInsets, 0, typeInsets, 0, SIZE);
            System.arraycopy(insets.typeMaxInsets, 0, typeMaxInsets, 0, SIZE);
            System.arraycopy(insets.typeVisibility, 0, typeVisibility, 0,
                    SIZE);
            System.arraycopy(insets.typeBoundingRects, 0, typeBoundingRects, 0,
                    SIZE);
            System.arraycopy(insets.typeMaxBoundingRects, 0,
                    typeMaxBoundingRects, 0, SIZE);
            System.arraycopy(insets.roundedCorners, 0, roundedCorners, 0,
                    SIZE);
            systemInsetsConsumed = insets.systemWindowConsumed;
            stableInsetsConsumed = insets.stableConsumed;
            displayCutout = insets.displayCutout;
            displayShape = insets.displayShape;
            privacyIndicatorBounds = insets.privacyIndicatorBounds;
            round = insets.round;
            frameWidth = insets.frameWidth;
            frameHeight = insets.frameHeight;
        }

        public WindowInsets build() {
            return new WindowInsets(
                    systemInsetsConsumed ? null : typeInsets,
                    stableInsetsConsumed ? null : typeMaxInsets,
                    typeVisibility, typeBoundingRects, typeMaxBoundingRects,
                    displayCutout, displayShape, roundedCorners,
                    privacyIndicatorBounds, systemInsetsConsumed,
                    stableInsetsConsumed, round, frameWidth, frameHeight);
        }

        public Builder setBoundingRects(int typeMask, List<Rect> rects) {
            for (int type = FIRST; type <= LAST; type = type << 1) {
                if ((typeMask & type) != 0) {
                    typeBoundingRects[indexOf(type)] =
                            rects.toArray(new Rect[0]);
                }
            }
            systemInsetsConsumed = false;
            return this;
        }

        public Builder setBoundingRectsIgnoringVisibility(int typeMask,
                List<Rect> rects) {
            if (typeMask == IME) {
                throw new IllegalArgumentException(
                        "Maximum bounding rects not available for IME");
            }
            for (int type = FIRST; type <= LAST; type = type << 1) {
                if ((typeMask & type) != 0) {
                    typeMaxBoundingRects[indexOf(type)] =
                            rects.toArray(new Rect[0]);
                }
            }
            stableInsetsConsumed = false;
            return this;
        }

        public Builder setDisplayCutout(DisplayCutout cutout) {
            displayCutout = cutout;
            return this;
        }

        public Builder setDisplayShape(DisplayShape shape) {
            displayShape = shape;
            return this;
        }

        public Builder setFrame(int width, int height) {
            frameWidth = width;
            frameHeight = height;
            return this;
        }

        public Builder setInsets(int typeMask, Insets insets) {
            if (insets == null) {
                throw new NullPointerException("insets");
            }
            WindowInsets.setInsets(typeInsets, typeMask, insets);
            systemInsetsConsumed = false;
            return this;
        }

        public Builder setInsetsIgnoringVisibility(int typeMask,
                Insets insets) {
            if (typeMask == IME) {
                throw new IllegalArgumentException(
                        "Maximum inset not available for IME");
            }
            if (insets == null) {
                throw new NullPointerException("insets");
            }
            WindowInsets.setInsets(typeMaxInsets, typeMask, insets);
            stableInsetsConsumed = false;
            return this;
        }

        public Builder setMandatorySystemGestureInsets(Insets insets) {
            WindowInsets.setInsets(typeInsets, MANDATORY_SYSTEM_GESTURES, insets);
            return this;
        }

        public Builder setPrivacyIndicatorBounds(Rect bounds) {
            privacyIndicatorBounds = bounds;
            return this;
        }

        public Builder setRoundedCorner(int position, RoundedCorner corner) {
            if (position < 0 || position >= roundedCorners.length) {
                throw new IllegalArgumentException(
                        "position must be a valid corner position");
            }
            roundedCorners[position] = corner;
            return this;
        }

        public Builder setStableInsets(Insets insets) {
            if (insets == null) {
                throw new NullPointerException("stableInsets");
            }
            assignCompatInsets(typeMaxInsets, insets);
            stableInsetsConsumed = false;
            return this;
        }

        public Builder setSystemGestureInsets(Insets insets) {
            WindowInsets.setInsets(typeInsets, SYSTEM_GESTURES, insets);
            return this;
        }

        public Builder setSystemWindowInsets(Insets insets) {
            if (insets == null) {
                throw new NullPointerException("systemWindowInsets");
            }
            assignCompatInsets(typeInsets, insets);
            systemInsetsConsumed = false;
            return this;
        }

        public Builder setTappableElementInsets(Insets insets) {
            WindowInsets.setInsets(typeInsets, TAPPABLE_ELEMENT, insets);
            return this;
        }

        public Builder setVisible(int typeMask, boolean visible) {
            for (int type = FIRST; type <= LAST; type = type << 1) {
                if ((typeMask & type) != 0) {
                    typeVisibility[indexOf(type)] = visible;
                }
            }
            return this;
        }
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public WindowInsets() {
            this(null, null, new boolean[SIZE], null, null, null, null,
                    null, null, false, false, false, 0, 0);
        }
    }
