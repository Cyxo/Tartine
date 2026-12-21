package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class MenuBuilderTest {

    @Test
    void addsFindsAndInvokesMenuItems() {
        MenuBuilder menu = new MenuBuilder(new Context());
        MenuItem item = menu.add(1, 42, 0, "Preferences");

        assertEquals(1, menu.size());
        assertEquals(item, menu.findItem(42));
        assertTrue(menu.hasVisibleItems());
        item.setVisible(false);
        assertFalse(menu.hasVisibleItems());
        item.setVisible(true);

        AtomicBoolean clicked = new AtomicBoolean();
        item.setOnMenuItemClickListener(selected -> {
            clicked.set(true);
            return true;
        });
        assertTrue(menu.performIdentifierAction(42, 0));
        assertTrue(clicked.get());
    }

    @Test
    void contextMenuItemsCarryTheirRowInfo() {
        ContextMenuBuilder menu = new ContextMenuBuilder(new Context());
        ContextMenu.ContextMenuInfo info = new ContextMenu.ContextMenuInfo() {
        };
        menu.setMenuInfo(info);
        MenuItem item = menu.add(1, 9, 0, "Delete");

        assertEquals(info, item.getMenuInfo());
    }

    @Test
    void subMenuCarriesItsItem() {
        MenuBuilder menu = new MenuBuilder(new Context());
        SubMenu subMenu = menu.addSubMenu(0, 7, 0, "More");
        MenuItem item = menu.findItem(7);

        assertNotNull(item);
        assertTrue(item.hasSubMenu());
        assertEquals(item, subMenu.getItem());
    }
}
