package android.view;

import android.content.Context;
import android.graphics.drawable.Drawable;

/** Tartine: the context-menu builder carrying its header metadata. */
public class ContextMenuBuilder extends MenuBuilder implements ContextMenu {

    private CharSequence mHeaderTitle;
    private Drawable mHeaderIcon;
    private View mHeaderView;
    private ContextMenu.ContextMenuInfo mMenuInfo;

    public ContextMenuBuilder(Context context) {
        super(context);
    }

    public void setMenuInfo(ContextMenu.ContextMenuInfo info) {
        mMenuInfo = info;
    }

    @Override
    public MenuItem add(int groupId, int itemId, int order,
            CharSequence title) {
        MenuItem item = super.add(groupId, itemId, order, title);
        if (item instanceof MenuItemImpl) {
            ((MenuItemImpl) item).setMenuInfo(mMenuInfo);
        }
        return item;
    }

    @Override
    public void clearHeader() {
        mHeaderTitle = null;
        mHeaderIcon = null;
        mHeaderView = null;
    }

    @Override
    public ContextMenu setHeaderIcon(Drawable icon) {
        mHeaderIcon = icon;
        return this;
    }

    @Override
    public ContextMenu setHeaderIcon(int iconRes) {
        mHeaderIcon = getContext() == null ? null
                : getContext().getDrawable(iconRes);
        return this;
    }

    @Override
    public ContextMenu setHeaderTitle(CharSequence title) {
        mHeaderTitle = title;
        return this;
    }

    @Override
    public ContextMenu setHeaderTitle(int titleRes) {
        mHeaderTitle = getContext() == null ? null
                : getContext().getText(titleRes);
        return this;
    }

    @Override
    public ContextMenu setHeaderView(View view) {
        mHeaderView = view;
        return this;
    }
}
