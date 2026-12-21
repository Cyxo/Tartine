package android.view;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;

/** Tartine: the concrete menu item backed by a {@link MenuBuilder}. */
public class MenuItemImpl implements MenuItem {

    private final MenuBuilder mMenu;
    private final int mGroupId;
    private final int mItemId;
    private final int mOrder;
    private CharSequence mTitle;
    private CharSequence mTitleCondensed;
    private Drawable mIcon;
    private int mIconResId;
    private Intent mIntent;
    private boolean mVisible = true;
    private boolean mEnabled = true;
    private boolean mCheckable;
    private boolean mChecked;
    private char mAlphabeticShortcut;
    private char mNumericShortcut;
    private int mShowAsAction;
    private View mActionView;
    private ActionProvider mActionProvider;
    private SubMenu mSubMenu;
    private OnMenuItemClickListener mOnMenuItemClickListener;
    private ContextMenu.ContextMenuInfo mMenuInfo;

    MenuItemImpl(MenuBuilder menu, int groupId, int itemId, int order,
            CharSequence title) {
        mMenu = menu;
        mGroupId = groupId;
        mItemId = itemId;
        mOrder = order;
        mTitle = title;
    }

    private Context context() {
        return mMenu.getContext();
    }

    @Override
    public boolean collapseActionView() {
        return false;
    }

    @Override
    public boolean expandActionView() {
        return false;
    }

    @Override
    public ActionProvider getActionProvider() {
        return mActionProvider;
    }

    @Override
    public View getActionView() {
        return mActionView;
    }

    @Override
    public char getAlphabeticShortcut() {
        return mAlphabeticShortcut;
    }

    @Override
    public int getGroupId() {
        return mGroupId;
    }

    @Override
    public Drawable getIcon() {
        if (mIcon == null && mIconResId != 0 && context() != null) {
            try {
                mIcon = context().getDrawable(mIconResId);
            } catch (RuntimeException ignored) {
            }
        }
        return mIcon;
    }

    @Override
    public Intent getIntent() {
        return mIntent;
    }

    @Override
    public int getItemId() {
        return mItemId;
    }

    @Override
    public ContextMenu.ContextMenuInfo getMenuInfo() {
        return mMenuInfo;
    }

    void setMenuInfo(ContextMenu.ContextMenuInfo menuInfo) {
        mMenuInfo = menuInfo;
    }

    @Override
    public char getNumericShortcut() {
        return mNumericShortcut;
    }

    @Override
    public int getOrder() {
        return mOrder;
    }

    @Override
    public SubMenu getSubMenu() {
        return mSubMenu;
    }

    @Override
    public CharSequence getTitle() {
        return mTitle;
    }

    @Override
    public CharSequence getTitleCondensed() {
        return mTitleCondensed == null ? mTitle : mTitleCondensed;
    }

    @Override
    public boolean hasSubMenu() {
        return mSubMenu != null;
    }

    @Override
    public boolean isActionViewExpanded() {
        return false;
    }

    @Override
    public boolean isCheckable() {
        return mCheckable;
    }

    @Override
    public boolean isChecked() {
        return mChecked;
    }

    @Override
    public boolean isEnabled() {
        return mEnabled;
    }

    @Override
    public boolean isVisible() {
        return mVisible;
    }

    @Override
    public MenuItem setActionProvider(ActionProvider provider) {
        mActionProvider = provider;
        return this;
    }

    @Override
    public MenuItem setActionView(View view) {
        mActionView = view;
        return this;
    }

    @Override
    public MenuItem setActionView(int resId) {
        if (context() != null) {
            mActionView = LayoutInflater.from(context()).inflate(resId, null);
        }
        return this;
    }

    @Override
    public MenuItem setAlphabeticShortcut(char c) {
        mAlphabeticShortcut = c;
        return this;
    }

    @Override
    public MenuItem setCheckable(boolean checkable) {
        mCheckable = checkable;
        return this;
    }

    @Override
    public MenuItem setChecked(boolean checked) {
        mChecked = checked;
        return this;
    }

    @Override
    public MenuItem setEnabled(boolean enabled) {
        mEnabled = enabled;
        return this;
    }

    @Override
    public MenuItem setIcon(Drawable icon) {
        mIcon = icon;
        mIconResId = 0;
        return this;
    }

    @Override
    public MenuItem setIcon(int resId) {
        mIconResId = resId;
        mIcon = null;
        return this;
    }

    @Override
    public MenuItem setIntent(Intent intent) {
        mIntent = intent;
        return this;
    }

    @Override
    public MenuItem setNumericShortcut(char c) {
        mNumericShortcut = c;
        return this;
    }

    @Override
    public MenuItem setOnActionExpandListener(
            OnActionExpandListener listener) {
        return this;
    }

    @Override
    public MenuItem setOnMenuItemClickListener(OnMenuItemClickListener listener) {
        mOnMenuItemClickListener = listener;
        return this;
    }

    @Override
    public MenuItem setShortcut(char numericChar, char alphaChar) {
        mNumericShortcut = numericChar;
        mAlphabeticShortcut = alphaChar;
        return this;
    }

    @Override
    public void setShowAsAction(int showAsAction) {
        mShowAsAction = showAsAction;
    }

    @Override
    public MenuItem setShowAsActionFlags(int showAsAction) {
        mShowAsAction = showAsAction;
        return this;
    }

    @Override
    public MenuItem setTitle(int title) {
        if (context() != null) {
            mTitle = context().getText(title);
        }
        return this;
    }

    @Override
    public MenuItem setTitle(CharSequence title) {
        mTitle = title;
        return this;
    }

    @Override
    public MenuItem setTitleCondensed(CharSequence titleCondensed) {
        mTitleCondensed = titleCondensed;
        return this;
    }

    @Override
    public MenuItem setVisible(boolean visible) {
        mVisible = visible;
        return this;
    }

    public int getShowAsAction() {
        return mShowAsAction;
    }

    MenuItemImpl setSubMenu(SubMenu subMenu) {
        mSubMenu = subMenu;
        return this;
    }

    /** Invokes this item's click listener, if one was installed. */
    public boolean invoke() {
        return mOnMenuItemClickListener != null
                && mOnMenuItemClickListener.onMenuItemClick(this);
    }

    @Override
    public String toString() {
        return mTitle == null ? "" : mTitle.toString();
    }
}
