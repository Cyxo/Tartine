package android.view;

import android.content.Context;
import android.graphics.drawable.Drawable;

/** Tartine: submenu implementation; the header is metadata only. */
public class SubMenuBuilder extends MenuBuilder implements SubMenu {

    private final MenuItemImpl mItem;
    private CharSequence mHeaderTitle;
    private Drawable mHeaderIcon;
    private View mHeaderView;

    SubMenuBuilder(Context context, MenuItemImpl item) {
        super(context);
        mItem = item;
    }

    @Override
    public MenuItem getItem() {
        return mItem;
    }

    @Override
    public void clearHeader() {
        mHeaderTitle = null;
        mHeaderIcon = null;
        mHeaderView = null;
    }

    @Override
    public SubMenu setHeaderIcon(Drawable icon) {
        mHeaderIcon = icon;
        return this;
    }

    @Override
    public SubMenu setHeaderIcon(int iconRes) {
        mHeaderIcon = getContext() == null ? null
                : getContext().getDrawable(iconRes);
        return this;
    }

    @Override
    public SubMenu setHeaderTitle(CharSequence title) {
        mHeaderTitle = title;
        return this;
    }

    @Override
    public SubMenu setHeaderTitle(int titleRes) {
        mHeaderTitle = getContext() == null ? null
                : getContext().getText(titleRes);
        return this;
    }

    @Override
    public SubMenu setHeaderView(View view) {
        mHeaderView = view;
        return this;
    }

    @Override
    public SubMenu setIcon(Drawable icon) {
        mItem.setIcon(icon);
        return this;
    }

    @Override
    public SubMenu setIcon(int iconRes) {
        mItem.setIcon(iconRes);
        return this;
    }
}
