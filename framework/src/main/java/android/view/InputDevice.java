package android.view;

import android.hardware.BatteryState;
import android.hardware.SensorManager;
import android.hardware.lights.LightsManager;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Vibrator;
import android.os.VibratorManager;
import java.util.List;

    public class InputDevice implements Parcelable {

    private final int id;
    private final String name;
    private final String descriptor;
    private final int sources;

    private InputDevice(int id, String name, String descriptor, int sources) {
        this.id = id;
        this.name = name;
        this.descriptor = descriptor;
        this.sources = sources;
    }

    public static Parcelable.Creator CREATOR;
    public static final int KEYBOARD_TYPE_ALPHABETIC = 2;
    public static final int KEYBOARD_TYPE_NONE = 0;
    public static final int KEYBOARD_TYPE_NON_ALPHABETIC = 1;
    public static final int MOTION_RANGE_ORIENTATION = 8;
    public static final int MOTION_RANGE_PRESSURE = 2;
    public static final int MOTION_RANGE_SIZE = 3;
    public static final int MOTION_RANGE_TOOL_MAJOR = 6;
    public static final int MOTION_RANGE_TOOL_MINOR = 7;
    public static final int MOTION_RANGE_TOUCH_MAJOR = 4;
    public static final int MOTION_RANGE_TOUCH_MINOR = 5;
    public static final int MOTION_RANGE_X = 0;
    public static final int MOTION_RANGE_Y = 1;
    public static final int SOURCE_ANY = -256;
    public static final int SOURCE_BLUETOOTH_STYLUS = 49154;
    public static final int SOURCE_CLASS_BUTTON = 1;
    public static final int SOURCE_CLASS_JOYSTICK = 16;
    public static final int SOURCE_CLASS_MASK = 255;
    public static final int SOURCE_CLASS_NONE = 0;
    public static final int SOURCE_CLASS_POINTER = 2;
    public static final int SOURCE_CLASS_POSITION = 8;
    public static final int SOURCE_CLASS_TRACKBALL = 4;
    public static final int SOURCE_DPAD = 513;
    public static final int SOURCE_GAMEPAD = 1025;
    public static final int SOURCE_HDMI = 33554433;
    public static final int SOURCE_JOYSTICK = 16777232;
    public static final int SOURCE_KEYBOARD = 257;
    public static final int SOURCE_MOUSE = 8194;
    public static final int SOURCE_MOUSE_RELATIVE = 131076;
    public static final int SOURCE_ROTARY_ENCODER = 4194304;
    public static final int SOURCE_SENSOR = 67108864;
    public static final int SOURCE_STYLUS = 16386;
    public static final int SOURCE_TOUCHPAD = 1048584;
    public static final int SOURCE_TOUCHSCREEN = 4098;
    public static final int SOURCE_TOUCH_NAVIGATION = 2097152;
    public static final int SOURCE_TRACKBALL = 65540;
    public static final int SOURCE_UNKNOWN = 0;

    /** The host keyboard/mouse pair, shared by every host input event. */
    private static final int HOST_DEVICE_ID = 0;
    private static final InputDevice HOST_DEVICE = new InputDevice(
            HOST_DEVICE_ID, "Tartine desktop input", "tartine:desktop",
            SOURCE_KEYBOARD | SOURCE_MOUSE);

    public int describeContents() {
        return 0;
    }

    public BatteryState getBatteryState() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getBatteryState()Landroid/hardware/BatteryState;");
    }

    /** AOSP: host keyboard/mouse has no game-controller number. */
    public int getControllerNumber() {
        return 0;
    }

    /** AOSP: the stable descriptor identifying this device. */
    public String getDescriptor() {
        return descriptor;
    }

    /** AOSP: the host device, or null for an unknown id. */
    public static InputDevice getDevice(int id) {
        return id == HOST_DEVICE_ID ? HOST_DEVICE : null;
    }

    /** AOSP: the ids of the devices the input system knows. */
    public static int[] getDeviceIds() {
        return new int[] {HOST_DEVICE_ID};
    }

    public int getId() {
        return id;
    }

    public KeyCharacterMap getKeyCharacterMap() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getKeyCharacterMap()Landroid/view/KeyCharacterMap;");
    }

    public int getKeyCodeForKeyLocation(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getKeyCodeForKeyLocation(I)I");
    }

    /** AOSP: the desktop keyboard types characters directly. */
    public int getKeyboardType() {
        return KEYBOARD_TYPE_ALPHABETIC;
    }

    public LightsManager getLightsManager() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getLightsManager()Landroid/hardware/lights/LightsManager;");
    }

    public InputDevice.MotionRange getMotionRange(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getMotionRange(I)Landroid/view/InputDevice$MotionRange;");
    }

    public InputDevice.MotionRange getMotionRange(int arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getMotionRange(II)Landroid/view/InputDevice$MotionRange;");
    }

    public List<InputDevice.MotionRange> getMotionRanges() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getMotionRanges()Ljava/util/List;");
    }

    public String getName() {
        return name;
    }

    /** AOSP: host devices carry no USB product id. */
    public int getProductId() {
        return 0;
    }

    public SensorManager getSensorManager() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getSensorManager()Landroid/hardware/SensorManager;");
    }

    public int getSources() {
        return sources;
    }

    /** AOSP: host devices carry no USB vendor id. */
    public int getVendorId() {
        return 0;
    }

    public Vibrator getVibrator() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getVibrator()Landroid/os/Vibrator;");
    }

    public VibratorManager getVibratorManager() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->getVibratorManager()Landroid/os/VibratorManager;");
    }

    /** AOSP: the desktop keyboard can produce every key the host sends. */
    public boolean[] hasKeys(int[] keyCodes) {
        boolean[] result = new boolean[keyCodes.length];
        java.util.Arrays.fill(result, true);
        return result;
    }

    /** AOSP: the desktop input device has no microphone. */
    public boolean hasMicrophone() {
        return false;
    }

    public boolean isEnabled() {
        return true;
    }

    /** AOSP: the host keyboard/mouse is built in, not external. */
    public boolean isExternal() {
        return false;
    }

    /** AOSP: this is a real host device, not a virtual input device. */
    public boolean isVirtual() {
        return false;
    }

    /** AOSP: all of the source's bits must be present. */
    public boolean supportsSource(int source) {
        return (sources & source) == source;
    }

    public String toString() {
        return "InputDevice(id=" + id + ", name=" + name + ", sources=0x"
                + Integer.toHexString(sources) + ")";
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice;->writeToParcel(Landroid/os/Parcel;I)V");
    }
        public static class MotionRange {

        public int getAxis() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getAxis()I");
        }

        public float getFlat() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getFlat()F");
        }

        public float getFuzz() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getFuzz()F");
        }

        public float getMax() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getMax()F");
        }

        public float getMin() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getMin()F");
        }

        public float getRange() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getRange()F");
        }

        public float getResolution() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getResolution()F");
        }

        public int getSource() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->getSource()I");
        }

        public boolean isFromSource(int arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/InputDevice$MotionRange;->isFromSource(I)Z");
        }
        }
    }
