package android.widget;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Tartine: legacy tab host, mirroring the AOSP split between the tab strip
 * and the content frame. Tab content is a layout resource, an existing view,
 * or an intent placeholder.
 */
public class TabHost extends FrameLayout {

    /** android.R.id.tabhost. */
    private static final int TAB_HOST_ID = 0x01020012;
    /** android.R.id.tabs. */
    private static final int TABS_ID = 0x01020013;
    /** android.R.id.tabcontent. */
    private static final int TAB_CONTENT_ID = 0x01020011;
    /** android.R.id.title / android.R.id.icon (tab indicator children). */
    private static final int TITLE_ID = 0x01020016;
    private static final int ICON_ID = 0x01020006;

    private final List<TabSpec> mTabs = new ArrayList<>();
    private final List<View> mContents = new ArrayList<>();
    private TabWidget mTabWidget;
    private FrameLayout mContent;
    private int mCurrentTab = -1;
    private OnTabChangedListener mOnTabChangedListener;

    public TabHost(Context context) {
        this(context, null);
    }

    public TabHost(Context context, AttributeSet attrs) {
        super(context, attrs);
        setId(TAB_HOST_ID);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        setup();
    }

    public void setup() {
        if (mTabWidget != null && mContent != null) {
            return;
        }
        mTabWidget = findViewById(TABS_ID);
        mContent = findViewById(TAB_CONTENT_ID);
        if (mTabWidget == null) {
            mTabWidget = new TabWidget(getContext());
            mTabWidget.setId(TABS_ID);
            addView(mTabWidget, new LayoutParams(LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT));
        }
        if (mContent == null) {
            mContent = new FrameLayout(getContext());
            mContent.setId(TAB_CONTENT_ID);
            addView(mContent, new LayoutParams(LayoutParams.MATCH_PARENT,
                    LayoutParams.MATCH_PARENT));
        }
        mTabWidget.setOnTabSelectionChanged(
                new TabWidget.OnTabSelectionChanged() {
                    @Override
                    public void onTabSelectionChanged(int index,
                            boolean clicked) {
                        setCurrentTab(index);
                    }
                });
    }

    public TabSpec newTabSpec(String tag) {
        return new TabSpec(tag);
    }

    public void addTab(TabSpec tabSpec) {
        setup();
        if (tabSpec.indicatorView == null && tabSpec.indicator == null
                && tabSpec.indicatorDrawable == null) {
            throw new IllegalArgumentException(
                    "you must specify a way to create the tab indicator.");
        }
        View tabIndicator = tabSpec.createIndicatorView(mTabWidget);
        if (tabSpec.indicatorView != null) {
            // AOSP TabHost.addTab: custom indicator views suppress the
            // classic bottom strips.
            mTabWidget.setStripEnabled(false);
        }
        mTabWidget.addView(tabIndicator);
        mTabs.add(tabSpec);

        View content = tabSpec.createContentView(this);
        mContents.add(content);
        if (content != null) {
            mContent.addView(content, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            content.setVisibility(mCurrentTab < 0
                    ? View.VISIBLE : View.GONE);
        }
        if (mCurrentTab < 0) {
            setCurrentTab(0);
        }
    }

    public void setCurrentTab(int index) {
        if (index < 0 || index >= mTabs.size()) {
            return;
        }
        for (int i = 0; i < mContents.size(); i++) {
            View content = mContents.get(i);
            if (content != null) {
                content.setVisibility(i == index ? View.VISIBLE : View.GONE);
            }
        }
        mCurrentTab = index;
        if (mTabWidget != null) {
            mTabWidget.setCurrentTab(index);
        }
        if (mOnTabChangedListener != null) {
            mOnTabChangedListener.onTabChanged(mTabs.get(index).tag);
        }
    }

    public void setCurrentTabByTag(String tag) {
        for (int i = 0; i < mTabs.size(); i++) {
            if (tag.equals(mTabs.get(i).tag)) {
                setCurrentTab(i);
                return;
            }
        }
    }

    public int getCurrentTab() {
        return mCurrentTab;
    }

    public String getCurrentTabTag() {
        return mCurrentTab < 0 ? null : mTabs.get(mCurrentTab).tag;
    }

    public View getCurrentTabView() {
        return mTabWidget == null ? null : mTabWidget.getChildTabViewAt(
                Math.max(0, mCurrentTab));
    }

    public View getCurrentView() {
        return mCurrentTab < 0 ? null : mContents.get(mCurrentTab);
    }

    public TabWidget getTabWidget() {
        return mTabWidget;
    }

    public void clearAllTabs() {
        mTabs.clear();
        mContents.clear();
        if (mTabWidget != null) {
            mTabWidget.removeAllViews();
        }
        if (mContent != null) {
            mContent.removeAllViews();
        }
        mCurrentTab = -1;
    }

    public void setOnTabChangedListener(OnTabChangedListener listener) {
        mOnTabChangedListener = listener;
    }

    public interface OnTabChangedListener {
        void onTabChanged(String tabId);
    }

    public interface TabContentFactory {
        View createTabContent(String tag);
    }

    public final class TabSpec {
        private final String tag;
        private CharSequence indicator;
        private Drawable indicatorDrawable;
        private View indicatorView;
        private int contentResource;
        private View contentView;
        private TabContentFactory contentFactory;
        private Intent contentIntent;

        private TabSpec(String tag) {
            this.tag = tag;
        }

        public String getTag() {
            return tag;
        }

        public TabSpec setIndicator(CharSequence label) {
            indicator = label;
            indicatorDrawable = null;
            indicatorView = null;
            return this;
        }

        public TabSpec setIndicator(CharSequence label, Drawable icon) {
            indicator = label;
            indicatorDrawable = icon;
            indicatorView = null;
            return this;
        }

        public TabSpec setIndicator(View view) {
            indicator = null;
            indicatorDrawable = null;
            indicatorView = view;
            return this;
        }

        public TabSpec setContent(int viewId) {
            contentResource = viewId;
            return this;
        }

        public TabSpec setContent(Intent intent) {
            contentIntent = intent;
            return this;
        }

        public TabSpec setContent(TabContentFactory factory) {
            contentFactory = factory;
            return this;
        }

        /**
         * AOSP TabSpec.createIndicatorView: inflate the TabWidget's
         * indicator layout (tab_indicator_holo by default) and fill its
         * title/icon children.
         */
        private View createIndicatorView(TabWidget tabWidget) {
            if (indicatorView != null) {
                return indicatorView;
            }
            final Context context = tabWidget.getContext();
            LayoutInflater inflater = LayoutInflater.from(context);
            View tabIndicator = inflater.inflate(tabWidget.getTabLayoutId(),
                    tabWidget, false);
            TextView tv = tabIndicator.findViewById(TITLE_ID);
            if (tv != null && indicator != null) {
                tv.setText(indicator);
            }
            if (indicatorDrawable != null) {
                ImageView iconView = tabIndicator.findViewById(ICON_ID);
                if (iconView != null) {
                    iconView.setImageDrawable(indicatorDrawable);
                    iconView.setVisibility(View.VISIBLE);
                }
            }
            return tabIndicator;
        }

        private View createContentView(TabHost host) {
            if (contentView != null) {
                return contentView;
            }
            if (contentFactory != null) {
                return contentFactory.createTabContent(tag);
            }
            if (contentResource != 0) {
                View existing = host.findViewById(contentResource);
                if (existing != null) {
                    if (existing.getParent() instanceof ViewGroup) {
                        ((ViewGroup) existing.getParent()).removeView(existing);
                    }
                    return existing;
                }
                return LayoutInflater.from(host.getContext())
                        .inflate(contentResource, host.mContent, false);
            }
            TextView placeholder = new TextView(host.getContext());
            placeholder.setText(contentIntent == null ? ""
                    : contentIntent.toString());
            return placeholder;
        }
    }
}
