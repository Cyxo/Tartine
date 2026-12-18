package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.view.View;
import org.junit.jupiter.api.Test;

/** Tab host/strip seams: indicators own selection and swap tab content. */
class TabHostTest {

    private final Context context = new Context();

    @Test
    void customIndicatorsSwapContentAndDriveSelection() {
        TabHost host = new TabHost(context);
        View first = new View(context);
        View second = new View(context);
        TextView firstIndicator = new TextView(context);
        TextView secondIndicator = new TextView(context);

        host.addTab(host.newTabSpec("first").setIndicator(firstIndicator)
                .setContent(tag -> first));
        host.addTab(host.newTabSpec("second").setIndicator(secondIndicator)
                .setContent(tag -> second));

        TabWidget strip = host.getTabWidget();
        assertEquals(2, strip.getTabCount());
        assertEquals(0, host.getCurrentTab());
        assertSame(firstIndicator, host.getCurrentTabView());
        assertTrue(firstIndicator.isSelected());
        assertFalse(secondIndicator.isSelected());
        assertEquals(View.VISIBLE, first.getVisibility());
        assertEquals(View.GONE, second.getVisibility());
        assertFalse(strip.isStripEnabled(),
                "custom indicator views suppress the classic bottom strips");

        secondIndicator.performClick();

        assertEquals(1, host.getCurrentTab());
        assertSame(secondIndicator, host.getCurrentTabView());
        assertFalse(firstIndicator.isSelected());
        assertTrue(secondIndicator.isSelected());
        assertEquals(View.GONE, first.getVisibility());
        assertEquals(View.VISIBLE, second.getVisibility());

        host.setCurrentTabByTag("first");
        assertEquals(0, host.getCurrentTab());
        assertEquals(View.VISIBLE, first.getVisibility());
    }
}