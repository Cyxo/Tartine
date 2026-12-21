package android.view;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.List;

/** Tartine: in-memory menu model used by options and context menus. */
public class MenuBuilder implements Menu {

    private final Context mContext;
    private final List<MenuItemImpl> mItems = new ArrayList<>();
    private boolean mQwertyMode;

    public MenuBuilder(Context context) {
        mContext = context;
    }

    public Context getContext() {
        return mContext;
    }

    @Override
    public MenuItem add(CharSequence title) {
        return add(0, 0, 0, title);
    }

    @Override
    public MenuItem add(int titleRes) {
        return add(0, 0, 0, titleRes);
    }

    @Override
    public MenuItem add(int groupId, int itemId, int order, int titleRes) {
        CharSequence title = mContext == null ? null
                : mContext.getText(titleRes);
        return add(groupId, itemId, order, title);
    }

    @Override
    public MenuItem add(int groupId, int itemId, int order,
            CharSequence title) {
        MenuItemImpl item = new MenuItemImpl(this, groupId, itemId, order,
                title);
        mItems.add(item);
        return item;
    }

    @Override
    public int addIntentOptions(int groupId, int itemId, int order,
            ComponentName caller, Intent[] specifics, Intent intent, int flags,
            MenuItem[] outSpecificItems) {
        return 0;
    }

    @Override
    public SubMenu addSubMenu(CharSequence title) {
        return addSubMenu(0, 0, 0, title);
    }

    @Override
    public SubMenu addSubMenu(int titleRes) {
        return addSubMenu(0, 0, 0, titleRes);
    }

    @Override
    public SubMenu addSubMenu(int groupId, int itemId, int order, int titleRes) {
        CharSequence title = mContext == null ? null
                : mContext.getText(titleRes);
        return addSubMenu(groupId, itemId, order, title);
    }

    @Override
    public SubMenu addSubMenu(int groupId, int itemId, int order,
            CharSequence title) {
        MenuItemImpl item = (MenuItemImpl) add(groupId, itemId, order, title);
        SubMenuBuilder subMenu = new SubMenuBuilder(mContext, item);
        item.setSubMenu(subMenu);
        return subMenu;
    }

    @Override
    public void clear() {
        mItems.clear();
    }

    @Override
    public void close() {
    }

    @Override
    public MenuItem findItem(int id) {
        for (MenuItemImpl item : mItems) {
            if (item.getItemId() == id) {
                return item;
            }
        }
        return null;
    }

    @Override
    public MenuItem getItem(int index) {
        return index < 0 || index >= mItems.size() ? null : mItems.get(index);
    }

    @Override
    public boolean hasVisibleItems() {
        for (MenuItemImpl item : mItems) {
            if (item.isVisible()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isShortcutKey(int keyCode, KeyEvent event) {
        return false;
    }

    @Override
    public boolean performIdentifierAction(int id, int flags) {
        MenuItemImpl item = (MenuItemImpl) findItem(id);
        return item != null && item.isEnabled() && item.invoke();
    }

    @Override
    public boolean performShortcut(int keyCode, KeyEvent event, int flags) {
        return false;
    }

    @Override
    public void removeGroup(int groupId) {
        mItems.removeIf(item -> item.getGroupId() == groupId);
    }

    @Override
    public void removeItem(int id) {
        mItems.removeIf(item -> item.getItemId() == id);
    }

    @Override
    public void setGroupCheckable(int group, boolean checkable,
            boolean exclusive) {
        for (MenuItemImpl item : mItems) {
            if (item.getGroupId() == group) {
                item.setCheckable(checkable);
            }
        }
    }

    @Override
    public void setGroupEnabled(int group, boolean enabled) {
        for (MenuItemImpl item : mItems) {
            if (item.getGroupId() == group) {
                item.setEnabled(enabled);
            }
        }
    }

    @Override
    public void setGroupVisible(int group, boolean visible) {
        for (MenuItemImpl item : mItems) {
            if (item.getGroupId() == group) {
                item.setVisible(visible);
            }
        }
    }

    @Override
    public void setQwertyMode(boolean qwerty) {
        mQwertyMode = qwerty;
    }

    @Override
    public int size() {
        return mItems.size();
    }

    List<MenuItemImpl> items() {
        return mItems;
    }
}
