package tartine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewRootImpl;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.skija.SkijaBackend;
import tartine.graphics.GuestSurface;
import tartine.graphics.HostDisplay;

/**
 * Headless end-to-end coverage for the Debug Console layout: the same
 * weighted toolbar/search/filter/divider/list/action-bar geometry, rasterised
 * through the real framework, renderer and {@link HostInput} paths without
 * opening a window. The guest APK's Material widgets are represented by their
 * AOSP bases here (TextView, EditText, CompoundButton, Button), because this
 * module's test classpath does not ship the app's dex classes.
 */
class DebugConsoleHeadlessTest {

    private static final int WIDTH = 480;
    private static final int HEIGHT = 960;
    private static final int TOOLBAR_COLOR = 0xFF6750A4;
    private static final int BACKGROUND_COLOR = 0xFFF5F5F5;
    private static final int CARD_COLOR = 0xFFFFFFFF;
    private static final int DIVIDER_COLOR = 0xFFCCCCCC;

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend backend = new SkijaBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void rendersConsoleWithStableListAndActionBarGeometry() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            final int[] first = console.render();

            assertEquals(WIDTH, console.decor().getMeasuredWidth());
            assertEquals(HEIGHT, console.decor().getMeasuredHeight());
            assertEquals(631, console.list().getMeasuredHeight(),
                    "the weighted list keeps the space above the buttons");
            assertEquals(879, console.actions().getTop());
            assertEquals(960, console.actions().getBottom());
            assertEquals(5, console.list().getChildCount());
            assertTrue(console.filters().getScrollRange() > 0,
                    "the chip row is wider than its viewport");

            assertEquals(TOOLBAR_COLOR, pixel(first, WIDTH, 10, 10));
            assertEquals(DIVIDER_COLOR,
                    pixel(first, WIDTH, 20, console.list().getTop() - 1));
            View firstCard = console.list().getChildAt(0);
            assertEquals(CARD_COLOR, pixel(first, WIDTH, 20,
                    console.list().getTop() + firstCard.getTop() + 10));

            assertFalse(console.needsTraversal(),
                    "the first frame must consume the pending traversal");
            console.requestLayout();
            int[] second = console.render();
            assertArrayEquals(first, second,
                    "a repeated traversal must not move or repaint the tree");
            assertEquals(631, console.list().getMeasuredHeight());
        }
    }

    @Test
    void resizeRelaysOutWeightedButtonsAndBackgrounds() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();

            console.resize(960, 480);
            console.render();

            assertEquals(960, console.decor().getWidth());
            assertEquals(480, console.decor().getHeight());
            assertEquals(460, console.clear().getWidth());
            assertEquals(460, console.export().getWidth());
            assertEquals(945, console.export().getRight());
            assertEquals(new Rect(0, 0, 960, 480),
                    console.decor().getBackground().getBounds());
            assertEquals(new Rect(0, 0, 960, 81),
                    console.actions().getBackground().getBounds());

            console.resize(WIDTH, HEIGHT);
            console.render();
            assertEquals(220, console.clear().getWidth());
            assertEquals(220, console.export().getWidth());
            assertEquals(new Rect(0, 0, WIDTH, HEIGHT),
                    console.decor().getBackground().getBounds());
        }
    }

    @Test
    void mockClicksDriveEveryFilterChipThroughHitTesting() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            for (Filter filter : Filter.values()) {
                console.armChip();
                console.click(console.chip(filter));

                assertEquals(filter, console.activeFilter());
                assertTrue(console.chip(filter).isChecked());
                assertEquals(filter.expectedRows(), console.list().getChildCount(),
                        filter + " click must replace the visible rows");
                assertEquals(filter.label + " (" + filter.expectedRows() + ")",
                        console.label(filter).getText().toString());
                console.render();
            }

            assertTrue(console.filters().getScrollX() > 0,
                    "reaching the later chips must use the horizontal scroll");
        }
    }

    @Test
    void mockKeyboardInputFocusesSearchAndFiltersThroughItsWatcher() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();
            console.click(console.search());

            assertTrue(console.search().isFocused());
            console.type("frames");

            assertEquals("frames", console.search().getText().toString());
            assertEquals(0, console.list().getChildCount());
            assertEquals("All (5)",
                    console.label(Filter.ALL).getText().toString(),
                    "the chip counts stay unfiltered while the query narrows rows");

            console.key(259);
            assertEquals("frame", console.search().getText().toString());
            assertEquals(1, console.list().getChildCount());
            assertEquals("Warning: slow frame", console.visibleText());

            console.type("X");
            assertEquals(0, console.list().getChildCount());
            console.key(259);
            assertEquals("Warning: slow frame", console.visibleText());

            for (int i = 0; i < 5; i++) {
                console.key(259);
            }
            assertEquals("", console.search().getText().toString());
            assertEquals(LogEntry.initialEntries().size(),
                    console.list().getChildCount());
        }
    }

    @Test
    void mockDragScrollReachesTheLastChip() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();

            console.dragFilters();

            assertEquals(Filter.ALL, console.activeFilter(),
                    "a drag must not click the chip under the pointer");
            assertTrue(console.filters().getScrollX() > 0);
            console.settleFilters();

            CompoundButton critical = console.chip(Filter.CRITICAL);
            assertTrue(console.isOnScreen(critical),
                    "the drag brought the last chip into the viewport");
            console.clickAtCenter(critical);

            assertEquals(Filter.CRITICAL, console.activeFilter());
            assertTrue(critical.isChecked());
            assertEquals(1, console.list().getChildCount());
        }
    }

    @Test
    void mockWheelScrollsTheChipRow() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();

            console.wheelFilters(1.0);

            assertTrue(console.filters().getScrollX() > 0,
                    "a horizontal wheel notch scrolls the chip row");
            assertTrue(console.needsTraversal(),
                    "wheel scrolling schedules a redraw");

            console.wheelFilters(-1000.0);
            assertEquals(0, console.filters().getScrollX(),
                    "wheeling back clamps at the content start");
        }
    }

    @Test
    void mockClearClickEmptiesTheListAndEveryCount() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();
            console.click(console.clear());

            assertEquals(0, console.list().getChildCount());
            for (Filter filter : Filter.values()) {
                assertEquals(filter.label + " (0)",
                        console.label(filter).getText().toString());
            }
            int[] cleared = console.render();
            assertEquals(BACKGROUND_COLOR, pixel(cleared, WIDTH, 20,
                    console.list().getTop() + 20));
            assertEquals(631, console.list().getMeasuredHeight());
        }
    }

    @Test
    void mockExportClickStartsChooserOnHost() {
        try (ConsoleFixture console = new ConsoleFixture()) {
            console.render();
            console.click(console.export());

            assertEquals(1, console.context().started.size(),
                    "Export must reach startActivity exactly once");
            Intent chooser = console.context().started.get(0);
            assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
            assertEquals("Export logs", chooser.getExtras()
                    .getCharSequence(Intent.EXTRA_TITLE).toString());
            Intent send = chooser.getExtras()
                    .getParcelable(Intent.EXTRA_INTENT);
            assertEquals(Intent.ACTION_SEND, send.getAction());
            assertEquals("text/plain", send.getType());
            assertEquals("Debug: cache warm\n"
                            + "Info: activity resumed\n"
                            + "Warning: slow frame\n"
                            + "Error: request failed\n"
                            + "Critical: storage unavailable",
                    send.getExtras().getCharSequence(
                            Intent.EXTRA_TEXT).toString());
            assertTrue(console.list().getChildCount() > 0,
                    "exporting must not clear the list");
        }
    }

    private static int pixel(int[] pixels, int width, int x, int y) {
        return pixels[y * width + x];
    }

    /** The six console filters, in chip order. */
    private enum Filter {
        ALL("All"),
        DEBUG("Debug"),
        INFO("Info"),
        WARNING("Warning"),
        ERROR("Error"),
        CRITICAL("Critical");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        boolean accepts(LogEntry entry) {
            return this == ALL || entry.severity() == this;
        }

        int expectedRows() {
            return this == ALL ? LogEntry.initialEntries().size() : 1;
        }

        String chipText() {
            return label + " (" + expectedRows() + ")";
        }
    }

    private record LogEntry(Filter severity, String message) {
        static List<LogEntry> initialEntries() {
            return List.of(
                    new LogEntry(Filter.DEBUG, "cache warm"),
                    new LogEntry(Filter.INFO, "activity resumed"),
                    new LogEntry(Filter.WARNING, "slow frame"),
                    new LogEntry(Filter.ERROR, "request failed"),
                    new LogEntry(Filter.CRITICAL, "storage unavailable"));
        }
    }

    /** Captures the chooser that the guest's export click would launch. */
    private static final class RecordingContext extends Context {
        private final List<Intent> started = new ArrayList<>();

        @Override
        public void startActivity(Intent intent) {
            started.add(intent);
        }
    }

    /**
     * A window-sized console assembled from AOSP base widgets. It owns the
     * attached decor, its real {@link GuestSurface}, and the mock input path.
     */
    private static final class ConsoleFixture implements AutoCloseable {
        private final RecordingContext context = new RecordingContext();
        private final LinearLayout decor;
        private final TextView toolbar;
        private final EditText search;
        private final HorizontalScrollView filters;
        private final LinearLayout chipRow;
        private final Map<Filter, CompoundButton> chips =
                new EnumMap<>(Filter.class);
        private final LinearLayout list;
        private final LinearLayout actions;
        private final Button clear;
        private final Button export;
        private final ViewRootImpl root;
        private final HostInput input;
        private final GuestSurface surface;
        private final List<LogEntry> entries =
                new ArrayList<>(LogEntry.initialEntries());
        private int[] frame;
        private Filter active = Filter.ALL;
        private String query = "";

        ConsoleFixture() {
            decor = new LinearLayout(context);
            decor.setOrientation(LinearLayout.VERTICAL);
            decor.setBackgroundColor(BACKGROUND_COLOR);

            toolbar = new TextView(context);
            toolbar.setText("Debug Console");
            toolbar.setTextColor(Color.WHITE);
            toolbar.setGravity(Gravity.CENTER_VERTICAL);
            toolbar.setBackgroundColor(TOOLBAR_COLOR);
            toolbar.setPadding(15, 0, 15, 0);
            add(decor, toolbar, fixed(80));

            search = new EditText(context);
            search.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence text, int start,
                        int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence text, int start,
                        int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable text) {
                    query = text.toString();
                    submit();
                }
            });
            add(decor, buildTextField(search), fixedWithTopMargin(67));

            filters = new HorizontalScrollView(context);
            filters.setPadding(15, 0, 15, 0);
            filters.setClipToPadding(false);
            chipRow = new LinearLayout(context);
            chipRow.setOrientation(LinearLayout.HORIZONTAL);
            chipRow.setPadding(0, 0, 0, 10);
            filters.addView(chipRow,
                    new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, 70));
            addChips();
            add(decor, filters, fixedWithTopMargin(70));

            View divider = new View(context);
            divider.setBackgroundColor(DIVIDER_COLOR);
            add(decor, divider, fixed(1));

            list = new LinearLayout(context);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(10, 10, 10, 10);
            add(decor, list, weighted(1f));

            actions = new LinearLayout(context);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(15, 15, 15, 15);
            actions.setBackgroundColor(Color.WHITE);
            clear = button("Clear");
            export = button("Export");
            LinearLayout.LayoutParams clearParams =
                    new LinearLayout.LayoutParams(0, 51, 1f);
            clearParams.rightMargin = 5;
            LinearLayout.LayoutParams exportParams =
                    new LinearLayout.LayoutParams(0, 51, 1f);
            exportParams.leftMargin = 5;
            actions.addView(clear, clearParams);
            actions.addView(export, exportParams);
            add(decor, actions, fixed(81));

            clear.setOnClickListener(view -> clearLogs());
            export.setOnClickListener(view -> exportLogs());

            root = new ViewRootImpl(context);
            root.setView(decor);
            root.windowFocusChanged(true);
            input = new HostInput(root);
            surface = new GuestSurface(WIDTH, HEIGHT);
            submit();
        }

        View decor() {
            return decor;
        }

        EditText search() {
            return search;
        }

        LinearLayout list() {
            return list;
        }

        LinearLayout actions() {
            return actions;
        }

        HorizontalScrollView filters() {
            return filters;
        }

        CompoundButton chip(Filter filter) {
            return chips.get(filter);
        }

        TextView label(Filter filter) {
            return (TextView) chips.get(filter);
        }

        Button clear() {
            return clear;
        }

        Button export() {
            return export;
        }

        RecordingContext context() {
            return context;
        }

        Filter activeFilter() {
            return active;
        }

        /** Clears checks without running click listeners, then renders. */
        void armChip() {
            for (CompoundButton chip : chips.values()) {
                chip.setChecked(false);
            }
            render();
        }

        /**
         * Mock mouse click: scroll the target into view when needed, then run
         * the ordinary {@link HostInput} cursor/down/up path. The coordinates
         * are the target's real laid-out centre.
         */
        void click(View target) {
            if (chipRow.equals(target.getParent())) {
                int desired = target.getLeft()
                        - (filters.getWidth() - target.getWidth()) / 2;
                filters.scrollTo(desired, 0);
                render();
            }
            clickAtCenter(target);
        }

        /** Clicks where the target already is, without any scroll help. */
        void clickAtCenter(View target) {
            int[] location = new int[2];
            target.getLocationOnScreen(location);
            float x = location[0] + target.getWidth() / 2f;
            float y = location[1] + target.getHeight() / 2f;
            input.handle(new HostDisplay.CursorMoved(x, y));
            input.handle(new HostDisplay.Button(0, HostDisplay.Action.PRESS, 0));
            input.handle(new HostDisplay.Button(0, HostDisplay.Action.RELEASE, 0));
            render();
        }

        void type(String text) {
            text.codePoints().forEach(codepoint ->
                    input.handle(new HostDisplay.Text(codepoint)));
            render();
        }

        void key(int glfwKey) {
            input.handle(new HostDisplay.Key(glfwKey, 0,
                    HostDisplay.Action.PRESS, 0));
            input.handle(new HostDisplay.Key(glfwKey, 0,
                    HostDisplay.Action.RELEASE, 0));
            render();
        }

        /** True when the whole view lies inside the window horizontally. */
        boolean isOnScreen(View view) {
            int[] location = new int[2];
            view.getLocationOnScreen(location);
            return location[0] >= 0
                    && location[0] + view.getWidth() <= WIDTH;
        }

        /** Leftwards mouse drags over the chip row, as a user pans it. */
        void dragFilters() {
            float y = filters.getTop() + filters.getHeight() / 2f;
            for (int attempt = 0; attempt < 3
                    && filters.getScrollX() < filters.getScrollRange();
                    attempt++) {
                input.handle(new HostDisplay.CursorMoved(WIDTH - 20f, y));
                input.handle(new HostDisplay.Button(0,
                        HostDisplay.Action.PRESS, 0));
                for (int step = 1; step <= 8; step++) {
                    input.handle(new HostDisplay.CursorMoved(
                            WIDTH - 20f - step * 50f, y));
                }
                input.handle(new HostDisplay.Button(0,
                        HostDisplay.Action.RELEASE, 0));
                render();
            }
        }

        /**
         * Renders until the chip row's fling comes to rest. A tap during a
         * fling is not a click: AOSP's DOWN interception catches the scroll
         * instead, so the click test has to wait for the gesture to settle.
         */
        void settleFilters() {
            long deadline = System.currentTimeMillis() + 4000;
            int previous = -1;
            while (System.currentTimeMillis() < deadline) {
                int scrollX = filters.getScrollX();
                if (scrollX == previous && !needsTraversal()) {
                    return;
                }
                previous = scrollX;
                render();
                android.os.SystemClock.sleep(16);
            }
        }

        /** Horizontal wheel notches with the cursor over the chip row. */
        void wheelFilters(double notches) {
            float y = filters.getTop() + filters.getHeight() / 2f;
            input.handle(new HostDisplay.CursorMoved(WIDTH / 2f, y));
            input.handle(new HostDisplay.Scrolled(notches, 0.0));
        }

        boolean needsTraversal() {
            return root.tartineNeedsTraversal();
        }

        void requestLayout() {
            root.requestLayout();
        }

        void resize(int width, int height) {
            surface.resize(width, height);
            frame = null;
            root.requestLayout();
        }

        int[] render() {
            if (!needsTraversal() && frame != null) {
                return frame;
            }
            android.graphics.Canvas canvas = surface.canvas();
            canvas.drawColor(BACKGROUND_COLOR);
            root.performTraversals(canvas, surface.surface().getWidth(),
                    surface.surface().getHeight());
            frame = surface.surface().readPixels();
            return frame;
        }

        private View buildTextField(EditText search) {
            FrameLayout field = new FrameLayout(context);
            field.setBackgroundColor(Color.WHITE);
            search.setHint("Search logs...");
            search.setSingleLine();
            search.setBackgroundColor(Color.WHITE);
            search.setPadding(15, 0, 15, 0);
            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, 23);
            params.topMargin = 18;
            field.addView(search, params);
            return field;
        }

        private void addChips() {
            for (Filter filter : Filter.values()) {
                CompoundButton chip = new CompoundButton(context);
                chip.setText(filter.chipText());
                chip.setTextColor(0xFF1D1B20);
                chip.setGravity(Gravity.CENTER);
                chip.setClickable(true);
                chip.setButtonDrawable(null);
                chip.setOnClickListener(view -> select(filter));
                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(filterWidth(filter), 60);
                if (!chips.isEmpty()) {
                    params.leftMargin = 10;
                }
                chips.put(filter, chip);
                chipRow.addView(chip, params);
            }
        }

        private static int filterWidth(Filter filter) {
            return switch (filter) {
                case ALL -> 106;
                case DEBUG -> 130;
                case INFO -> 117;
                case WARNING -> 152;
                case ERROR -> 116;
                case CRITICAL -> 133;
            };
        }

        private void select(Filter filter) {
            active = filter;
            for (Map.Entry<Filter, CompoundButton> entry : chips.entrySet()) {
                entry.getValue().setChecked(entry.getKey() == filter);
            }
            submit();
        }

        private void clearLogs() {
            entries.clear();
            active = Filter.ALL;
            submit();
        }

        private void exportLogs() {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, visibleText());
            context.startActivity(Intent.createChooser(send, "Export logs"));
        }

        private String visibleText() {
            return entries.stream()
                    .filter(this::isVisible)
                    .map(entry -> entry.severity().label + ": "
                            + entry.message())
                    .collect(Collectors.joining("\n"));
        }

        private void submit() {
            list.removeAllViews();
            for (LogEntry entry : entries) {
                if (isVisible(entry)) {
                    list.addView(row(entry),
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT, 81));
                }
            }
            for (Filter filter : Filter.values()) {
                chips.get(filter).setText(filter.label + " ("
                        + count(filter) + ")");
            }
        }

        private boolean isVisible(LogEntry entry) {
            return active.accepts(entry) && matchesQuery(entry);
        }

        private boolean matchesQuery(LogEntry entry) {
            return entry.message().toLowerCase(Locale.ROOT)
                    .contains(query.toLowerCase(Locale.ROOT));
        }

        private int count(Filter filter) {
            int count = 0;
            for (LogEntry entry : entries) {
                if (filter.accepts(entry)) {
                    count++;
                }
            }
            return count;
        }

        private View row(LogEntry entry) {
            TextView row = new TextView(context);
            row.setText(entry.severity().label + "  " + entry.message());
            row.setTextColor(0xFF1D1B20);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(CARD_COLOR);
            row.setPadding(15, 0, 15, 0);
            return row;
        }

        private Button button(String text) {
            Button button = new Button(context);
            button.setText(text);
            button.setGravity(Gravity.CENTER);
            button.setClickable(true);
            return button;
        }

        private static void add(LinearLayout parent, View child,
                LinearLayout.LayoutParams params) {
            parent.addView(child, params);
        }

        private static LinearLayout.LayoutParams fixed(int height) {
            return new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, height);
        }

        private static LinearLayout.LayoutParams fixedWithTopMargin(
                int height) {
            LinearLayout.LayoutParams params = fixed(height);
            params.topMargin = 15;
            params.leftMargin = 15;
            params.rightMargin = 15;
            return params;
        }

        private static LinearLayout.LayoutParams weighted(float weight) {
            return new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, weight);
        }

        @Override
        public void close() {
            root.die(false);
            surface.close();
        }
    }
}
