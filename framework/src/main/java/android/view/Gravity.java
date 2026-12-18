package android.view;

import android.graphics.Rect;

/**
 * AOSP {@code android.view.Gravity}: the relative/absolute gravity bit model
 * and the rectangle placement helpers widgets use for layout.
 */
public class Gravity {

    public static final int NO_GRAVITY = 0x0000;
    public static final int AXIS_SPECIFIED = 0x0001;
    public static final int AXIS_PULL_BEFORE = 0x0002;
    public static final int AXIS_PULL_AFTER = 0x0004;
    public static final int AXIS_CLIP = 0x0008;
    public static final int AXIS_X_SHIFT = 0;
    public static final int AXIS_Y_SHIFT = 4;

    public static final int TOP = 0x30;
    public static final int BOTTOM = 0x50;
    public static final int LEFT = 0x03;
    public static final int RIGHT = 0x05;
    public static final int CENTER_VERTICAL = 0x10;
    public static final int FILL_VERTICAL = 0x70;
    public static final int CENTER_HORIZONTAL = 0x01;
    public static final int FILL_HORIZONTAL = 0x07;
    public static final int CENTER = 0x11;
    public static final int FILL = 0x77;
    public static final int CLIP_HORIZONTAL = 0x08;
    public static final int CLIP_VERTICAL = 0x80;
    public static final int RELATIVE_LAYOUT_DIRECTION = 0x00800000;
    public static final int HORIZONTAL_GRAVITY_MASK = 0x07;
    public static final int VERTICAL_GRAVITY_MASK = 0x70;
    public static final int DISPLAY_CLIP_VERTICAL = 0x10000000;
    public static final int DISPLAY_CLIP_HORIZONTAL = 0x01000000;

    public static final int START = 0x00800003;
    public static final int END = 0x00800005;
    public static final int RELATIVE_HORIZONTAL_GRAVITY_MASK = START | END;

    public Gravity() {
    }

    /**
     * AOSP Gravity.getAbsoluteGravity: resolves START/END against the layout
     * direction and clears the relative bit. The desktop shell is LTR-only,
     * but callers pass the direction explicitly.
     */
    public static int getAbsoluteGravity(int gravity, int layoutDirection) {
        if ((gravity & RELATIVE_LAYOUT_DIRECTION) == 0) {
            return gravity;
        }
        final boolean rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL;
        int result = gravity & ~RELATIVE_LAYOUT_DIRECTION;
        if ((gravity & START) == START) {
            result = (gravity & ~START) | (rtl ? RIGHT : LEFT);
        } else if ((gravity & END) == END) {
            result = (gravity & ~END) | (rtl ? LEFT : RIGHT);
        }
        return result;
    }

    /** AOSP Gravity.apply: place a w×h rectangle in {@code container}. */
    public static void apply(int gravity, int w, int h, Rect container,
            Rect outRect, int layoutDirection) {
        apply(gravity, w, h, container, outRect, layoutDirection, 0, 0);
    }

    /**
     * AOSP {@code Gravity#apply}: places a {@code w}x{@code h} object in
     * {@code container}. The raw {@code AXIS_PULL_BEFORE}/{@code
     * AXIS_PULL_AFTER} bits select the axis placement: neither centres,
     * one pulls to that edge, both (the {@code FILL} pairing) stretches the
     * object across the container.
     */
    public static void apply(int gravity, int w, int h, Rect container,
            Rect outRect, int layoutDirection, int xAdj, int yAdj) {
        int absGravity = getAbsoluteGravity(gravity, layoutDirection);
        boolean clipH = (absGravity & (AXIS_CLIP << AXIS_X_SHIFT))
                == (AXIS_CLIP << AXIS_X_SHIFT);
        boolean clipV = (absGravity & (AXIS_CLIP << AXIS_Y_SHIFT))
                == (AXIS_CLIP << AXIS_Y_SHIFT);
        switch (absGravity
                & ((AXIS_PULL_BEFORE | AXIS_PULL_AFTER) << AXIS_X_SHIFT)) {
            case AXIS_PULL_BEFORE << AXIS_X_SHIFT:
                outRect.left = container.left + xAdj;
                outRect.right = outRect.left + w;
                if (clipH && outRect.right > container.right) {
                    outRect.right = container.right;
                }
                break;
            case AXIS_PULL_AFTER << AXIS_X_SHIFT:
                outRect.right = container.right - xAdj;
                outRect.left = outRect.right - w;
                if (clipH && outRect.left < container.left) {
                    outRect.left = container.left;
                }
                break;
            case AXIS_PULL_BEFORE << AXIS_X_SHIFT | AXIS_PULL_AFTER << AXIS_X_SHIFT:
                outRect.left = container.left + xAdj;
                outRect.right = container.right + xAdj;
                break;
            default:
                outRect.left = container.left
                        + ((container.right - container.left - w) / 2) + xAdj;
                outRect.right = outRect.left + w;
                if (clipH) {
                    if (outRect.left < container.left) {
                        outRect.left = container.left;
                    }
                    if (outRect.right > container.right) {
                        outRect.right = container.right;
                    }
                }
                break;
        }
        switch (absGravity
                & ((AXIS_PULL_BEFORE | AXIS_PULL_AFTER) << AXIS_Y_SHIFT)) {
            case AXIS_PULL_BEFORE << AXIS_Y_SHIFT:
                outRect.top = container.top + yAdj;
                outRect.bottom = outRect.top + h;
                if (clipV && outRect.bottom > container.bottom) {
                    outRect.bottom = container.bottom;
                }
                break;
            case AXIS_PULL_AFTER << AXIS_Y_SHIFT:
                outRect.bottom = container.bottom - yAdj;
                outRect.top = outRect.bottom - h;
                if (clipV && outRect.top < container.top) {
                    outRect.top = container.top;
                }
                break;
            case AXIS_PULL_BEFORE << AXIS_Y_SHIFT | AXIS_PULL_AFTER << AXIS_Y_SHIFT:
                outRect.top = container.top + yAdj;
                outRect.bottom = container.bottom + yAdj;
                break;
            default:
                outRect.top = container.top
                        + ((container.bottom - container.top - h) / 2) + yAdj;
                outRect.bottom = outRect.top + h;
                if (clipV) {
                    if (outRect.top < container.top) {
                        outRect.top = container.top;
                    }
                    if (outRect.bottom > container.bottom) {
                        outRect.bottom = container.bottom;
                    }
                }
                break;
        }
    }

    /** AOSP Gravity.applyDisplay: clamps a placed rect inside the display. */
    public static void applyDisplay(int gravity, Rect display, Rect inout,
            int layoutDirection) {
        if ((gravity & DISPLAY_CLIP_VERTICAL) != 0) {
            if (inout.top < display.top) {
                inout.top = display.top;
            }
            if (inout.bottom > display.bottom) {
                inout.bottom = display.bottom;
            }
        } else {
            if (inout.top < display.top) {
                inout.offset(0, display.top - inout.top);
            }
            if (inout.bottom > display.bottom) {
                inout.offset(0, display.bottom - inout.bottom);
            }
        }
        if ((gravity & DISPLAY_CLIP_HORIZONTAL) != 0) {
            if (inout.left < display.left) {
                inout.left = display.left;
            }
            if (inout.right > display.right) {
                inout.right = display.right;
            }
        } else {
            if (inout.left < display.left) {
                inout.offset(display.left - inout.left, 0);
            }
            if (inout.right > display.right) {
                inout.offset(display.right - inout.right, 0);
            }
        }
    }

    public static boolean isVertical(int gravity) {
        return gravity > 0 && (gravity & VERTICAL_GRAVITY_MASK) != 0;
    }

    public static boolean isHorizontal(int gravity) {
        return gravity > 0
                && (gravity & RELATIVE_HORIZONTAL_GRAVITY_MASK) != 0;
    }

    public static boolean isStart(int gravity) {
        return (gravity & RELATIVE_LAYOUT_DIRECTION) != 0
                && (gravity & START) == START;
    }

    public static boolean isEnd(int gravity) {
        return (gravity & RELATIVE_LAYOUT_DIRECTION) != 0
                && (gravity & END) == END;
    }

    public static String toString(int gravity) {
        return "Gravity: 0x" + Integer.toHexString(gravity);
    }
}
