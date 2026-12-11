package tartine.apk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import tartine.fw.ResValue;
import tartine.fw.XmlNode;

/** Loads the committed compiled framework resource archive end to end. */
class FrameworkResourceHostTest {

    private static final int IC_MENU_EDIT = 0x0108003E;
    private static final int IC_MENU_SEARCH_MATERIAL = 0x01080572;
    private static final int COLOR_WHITE = 0x0106000B;

    @Test
    void loadsArchiveAndResolvesBitmapsXmlAndColors() {
        FrameworkResourceHost host = FrameworkResourceHost.load();
        assertNotNull(host, "committed framework resource archive must load");

        ResValue bitmap = host.value(IC_MENU_EDIT);
        assertNotNull(bitmap, "bitmap id delegates to the SystemBitmaps catalog");

        ResValue vector = host.value(IC_MENU_SEARCH_MATERIAL);
        assertNotNull(vector);
        assertTrue(vector.string.endsWith(".xml"), String.valueOf(vector.string));

        XmlNode vectorNode = host.xml(IC_MENU_SEARCH_MATERIAL);
        assertNotNull(vectorNode);
        assertNotNull(vectorNode.name);

        ResValue white = host.value(COLOR_WHITE);
        assertNotNull(white);
        assertEquals(0xFFFFFFFF, white.data);
    }
}
