package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Host input events resolve to the desktop keyboard/mouse device. */
class InputDeviceTest {

    @Test
    void hostDeviceIsRegistered() {
        InputDevice device = InputDevice.getDevice(0);
        assertNotNull(device);
        assertSame(device, InputDevice.getDevice(0));
        assertEquals(0, device.getId());
        assertEquals("Tartine desktop input", device.getName());
        assertEquals(InputDevice.KEYBOARD_TYPE_ALPHABETIC,
                device.getKeyboardType());
        assertTrue(device.supportsSource(InputDevice.SOURCE_KEYBOARD));
        assertTrue(device.supportsSource(InputDevice.SOURCE_MOUSE));
        assertEquals(1, InputDevice.getDeviceIds().length);
    }

    @Test
    void unknownDevicesAreNull() {
        assertNull(InputDevice.getDevice(7));
    }

    @Test
    void keyEventsExposeTheirDevice() {
        KeyEvent event = new KeyEvent(KeyEvent.ACTION_DOWN,
                KeyEvent.KEYCODE_A);
        assertSame(InputDevice.getDevice(event.getDeviceId()),
                event.getDevice());
    }
}
