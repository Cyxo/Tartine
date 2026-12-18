package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Divider geometry and expandable indicator state across the list family. */
class ListViewDecorationTest {
    private final Context context = new Context();
    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void dividerOccupiesSpaceAndDrawsBetweenRows() {
        ListView list = new ListView(context);
        list.setAdapter(new FixedAdapter());
        RecordingDrawable divider = new RecordingDrawable(0, 0);
        list.setDivider(divider);
        list.setDividerHeight(3);

        measureAndLayout(list);

        assertEquals(0, list.getChildAt(0).getTop());
        assertEquals(20, list.getChildAt(0).getBottom());
        assertEquals(23, list.getChildAt(1).getTop());
        assertEquals(43, list.getChildAt(1).getBottom());
        list.draw(Canvas.tartineCreate(backend.createSurface(200, 200).getCanvas()));
        assertEquals(List.of("0,20,200,23"), divider.bounds);
    }

    @Test
    void groupIndicatorsUseExpandedStateOnlyForExpandedGroups() {
        ExpandableListView list = new ExpandableListView(context);
        list.setAdapter(new FixedExpandableAdapter());
        list.expandGroup(0);
        RecordingDrawable indicator = new RecordingDrawable(10, 10);
        list.setGroupIndicator(indicator);

        measureAndLayout(list);

        list.draw(Canvas.tartineCreate(backend.createSurface(200, 200).getCanvas()));
        assertEquals(List.of("0,5,10,15", "0,45,10,55"), indicator.bounds);
        assertEquals(List.of("[16842920]", "[]"), indicator.states);
    }

    @Test
    void emptyViewReplacesTheListWhenTheAdapterIsEmpty() {
        ListView list = new ListView(context);
        View empty = new FixedView(context);
        list.setEmptyView(empty);
        empty.setVisibility(View.GONE);

        list.setAdapter(new EmptyAdapter());
        assertEquals(View.GONE, list.getVisibility());
        assertEquals(View.VISIBLE, empty.getVisibility());

        list.setAdapter(new FixedAdapter());
        assertEquals(View.VISIBLE, list.getVisibility());
        assertEquals(View.GONE, empty.getVisibility());
    }

    private void measureAndLayout(View list) {
        int spec = View.MeasureSpec.makeMeasureSpec(200,
                View.MeasureSpec.EXACTLY);
        list.measure(spec, spec);
        list.layout(0, 0, 200, 200);
    }

    private static FixedView row(Context context) {
        return new FixedView(context);
    }

    private static final class FixedAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return 2;
        }

        @Override
        public Object getItem(int position) {
            return null;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, android.view.ViewGroup parent) {
            return row(parent.getContext());
        }
    }

    private static final class EmptyAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return 0;
        }

        @Override
        public Object getItem(int position) {
            return null;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView,
                android.view.ViewGroup parent) {
            return row(parent.getContext());
        }
    }

    private static final class FixedExpandableAdapter
            extends BaseExpandableListAdapter {
        @Override
        public int getGroupCount() {
            return 2;
        }

        @Override
        public int getChildrenCount(int groupPosition) {
            return 1;
        }

        @Override
        public Object getGroup(int groupPosition) {
            return null;
        }

        @Override
        public Object getChild(int groupPosition, int childPosition) {
            return null;
        }

        @Override
        public long getGroupId(int groupPosition) {
            return groupPosition;
        }

        @Override
        public long getChildId(int groupPosition, int childPosition) {
            return childPosition;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }

        @Override
        public View getGroupView(int groupPosition, boolean isExpanded,
                View convertView, android.view.ViewGroup parent) {
            return row(parent.getContext());
        }

        @Override
        public View getChildView(int groupPosition, int childPosition,
                boolean isLastChild, View convertView,
                android.view.ViewGroup parent) {
            return row(parent.getContext());
        }

        @Override
        public boolean isChildSelectable(int groupPosition, int childPosition) {
            return true;
        }
    }

    private static final class FixedView extends View {
        FixedView(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(20, 20);
        }
    }

    private static final class RecordingDrawable extends Drawable {
        private final int width;
        private final int height;
        private final List<String> bounds = new ArrayList<>();
        private final List<String> states = new ArrayList<>();

        RecordingDrawable(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public void draw(Canvas canvas) {
            bounds.add(getBounds().left + "," + getBounds().top + ","
                    + getBounds().right + "," + getBounds().bottom);
            states.add(Arrays.toString(getState()));
        }

        @Override
        public int getIntrinsicWidth() {
            return width;
        }

        @Override
        public int getIntrinsicHeight() {
            return height;
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return 0;
        }
    }
}
