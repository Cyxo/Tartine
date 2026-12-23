package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TaskDescriptionTest {

    @Test
    void constructorsPreserveLabelIconAndColors() {
        ActivityManager.TaskDescription description =
                new ActivityManager.TaskDescription("Tricount", null,
                        0xFF112233);

        assertEquals("Tricount", description.getLabel());
        assertNull(description.getIcon());
        assertEquals(0xFF112233, description.getPrimaryColor());

        ActivityManager.TaskDescription secondary =
                new ActivityManager.TaskDescription("Tricount",
                        0xFF112233, 0xFF445566);
        assertEquals(0xFF445566, secondary.getBackgroundColor());
        assertEquals(secondary, new ActivityManager.TaskDescription(secondary));
        assertTrue(secondary.toString().contains("Tricount"));
    }

    @Test
    void activityAcceptsTaskDescription() {
        new Activity().setTaskDescription(
                new ActivityManager.TaskDescription("Tricount"));
    }
}
