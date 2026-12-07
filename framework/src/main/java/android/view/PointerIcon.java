package android.view;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AOSP {@code android.view.PointerIcon}: the cursor a view wants while it is
 * hovered. The desktop shell keeps the host cursor itself, but the icon must
 * be a real value: Compose resolves a system icon for every hover target and
 * stores it back through {@link View#setPointerIcon}.
 *
 * <p>Deviation: the resolved icon is modelled and retained, but the host
 * window does not yet swap its GLFW cursor shape.
 */
public final class PointerIcon implements Parcelable {

    /** AOSP's hidden custom-icon type (bitmap plus hotspot). */
    private static final int TYPE_CUSTOM = 1;

    /** AOSP caches system icons per context; immutable here, so one cache. */
    private static final ConcurrentHashMap<Integer, PointerIcon> SYSTEM_ICONS =
            new ConcurrentHashMap<>();

    private final int type;
    private final Bitmap bitmap;
    private final float hotSpotX;
    private final float hotSpotY;

    private PointerIcon(int type, Bitmap bitmap, float hotSpotX,
            float hotSpotY) {
        this.type = type;
        this.bitmap = bitmap;
        this.hotSpotX = hotSpotX;
        this.hotSpotY = hotSpotY;
    }

    /** AOSP create: a custom bitmap icon and its hotspot. */
    public static PointerIcon create(Bitmap bitmap, float hotSpotX,
            float hotSpotY) {
        if (bitmap == null) {
            throw new IllegalArgumentException("bitmap must not be null");
        }
        return new PointerIcon(TYPE_CUSTOM, bitmap, hotSpotX, hotSpotY);
    }

    /**
     * AOSP getSystemIcon: a shared instance per type; TYPE_NULL clears the
     * pointer icon.
     */
    public static PointerIcon getSystemIcon(Context context, int type) {
        if (type == TYPE_NULL) {
            return null;
        }
        if (type < TYPE_DEFAULT || type > TYPE_HANDWRITING) {
            throw new IllegalArgumentException("Invalid pointer icon type "
                    + type);
        }
        return SYSTEM_ICONS.computeIfAbsent(type,
                value -> new PointerIcon(value, null, 0.0f, 0.0f));
    }

    public int getType() {
        return type;
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public float getHotSpotX() {
        return hotSpotX;
    }

    public float getHotSpotY() {
        return hotSpotY;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PointerIcon icon) || type != icon.type) {
            return false;
        }
        return type != TYPE_CUSTOM || bitmap == icon.bitmap
                && hotSpotX == icon.hotSpotX && hotSpotY == icon.hotSpotY;
    }

    @Override
    public int hashCode() {
        return 31 * type + (bitmap == null ? 0 : bitmap.hashCode());
    }

    @Override
    public String toString() {
        return "PointerIcon(type=" + type + ", bitmap=" + bitmap
                + ", hotSpotX=" + hotSpotX + ", hotSpotY=" + hotSpotY + ")";
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel destination, int flags) {
        destination.writeInt(type);
        if (type == TYPE_CUSTOM) {
            destination.writeParcelable(bitmap, flags);
            destination.writeFloat(hotSpotX);
            destination.writeFloat(hotSpotY);
        }
    }

    public static final Parcelable.Creator<PointerIcon> CREATOR =
            new Parcelable.Creator<PointerIcon>() {
                @Override
                public PointerIcon createFromParcel(Parcel source) {
                    int type = source.readInt();
                    if (type != TYPE_CUSTOM) {
                        return getSystemIcon(null, type);
                    }
                    return new PointerIcon(type,
                            source.readParcelable(Bitmap.class.getClassLoader()),
                            source.readFloat(), source.readFloat());
                }

                @Override
                public PointerIcon[] newArray(int size) {
                    return new PointerIcon[size];
                }
            };

    public static PointerIcon load(Resources arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/PointerIcon;->load(Landroid/content/res/Resources;I)Landroid/view/PointerIcon;");
    }

    // AOSP type constants.
    public static final int TYPE_ALIAS = 1010;
    public static final int TYPE_ALL_SCROLL = 1013;
    public static final int TYPE_ARROW = 1000;
    public static final int TYPE_CELL = 1006;
    public static final int TYPE_CONTEXT_MENU = 1001;
    public static final int TYPE_COPY = 1011;
    public static final int TYPE_CROSSHAIR = 1007;
    public static final int TYPE_DEFAULT = 1000;
    public static final int TYPE_GRAB = 1020;
    public static final int TYPE_GRABBING = 1021;
    public static final int TYPE_HAND = 1002;
    public static final int TYPE_HANDWRITING = 1022;
    public static final int TYPE_HELP = 1003;
    public static final int TYPE_HORIZONTAL_DOUBLE_ARROW = 1014;
    public static final int TYPE_NO_DROP = 1012;
    public static final int TYPE_NULL = 0;
    public static final int TYPE_TEXT = 1008;
    public static final int TYPE_TOP_LEFT_DIAGONAL_DOUBLE_ARROW = 1017;
    public static final int TYPE_TOP_RIGHT_DIAGONAL_DOUBLE_ARROW = 1016;
    public static final int TYPE_VERTICAL_DOUBLE_ARROW = 1015;
    public static final int TYPE_VERTICAL_TEXT = 1009;
    public static final int TYPE_WAIT = 1004;
    public static final int TYPE_ZOOM_IN = 1018;
    public static final int TYPE_ZOOM_OUT = 1019;
}
