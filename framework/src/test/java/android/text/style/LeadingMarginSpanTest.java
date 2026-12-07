package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The standard leading-margin span keeps AOSP's first/rest values. */
class LeadingMarginSpanTest {

    @Test
    void standardUsesOneMarginForEveryLine() {
        LeadingMarginSpan.Standard span = new LeadingMarginSpan.Standard(12);
        assertEquals(12, span.getLeadingMargin(true));
        assertEquals(12, span.getLeadingMargin(false));
    }

    @Test
    void standardKeepsDistinctFirstLineMargin() {
        LeadingMarginSpan.Standard span = new LeadingMarginSpan.Standard(30, 6);
        assertEquals(30, span.getLeadingMargin(true));
        assertEquals(6, span.getLeadingMargin(false));
    }

}
