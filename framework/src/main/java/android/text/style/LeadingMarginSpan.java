package android.text.style;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Parcel;
import android.text.Layout;
import android.text.ParcelableSpan;

/**
 * AOSP {@code android.text.style.LeadingMarginSpan}: a paragraph span that
 * indents its lines. Compose's text-field decoration consults it while
 * measuring, so the interface and the {@link Standard} implementation carry
 * real margin values.
 */
public interface LeadingMarginSpan extends ParagraphStyle {

    /**
     * AOSP: the margin in pixels, with a distinct value for the paragraph's
     * first line (where a list marker or bullet usually sits).
     */
    int getLeadingMargin(boolean first);

    /**
     * AOSP: draw the margin's decoration. {@link Standard} draws nothing;
     * custom spans draw bullets or numbers here.
     */
    void drawLeadingMargin(Canvas canvas, Paint paint, int x, int dir,
            int top, int baseline, int bottom, CharSequence text, int start,
            int end, boolean first, Layout layout);

    /** AOSP's ready-made margin pair with no drawn decoration. */
    class Standard implements LeadingMarginSpan, ParcelableSpan {

        private final int first;
        private final int rest;

        /** AOSP Standard(int): the same margin on every line. */
        public Standard(int every) {
            this(every, every);
        }

        /** AOSP Standard(int, int): first-line and remaining-line margins. */
        public Standard(int first, int rest) {
            this.first = first;
            this.rest = rest;
        }

        /** AOSP Standard(Parcel): reads the two margins written by the span. */
        public Standard(Parcel source) {
            first = source.readInt();
            rest = source.readInt();
        }

        @Override
        public int getLeadingMargin(boolean isFirst) {
            return isFirst ? first : rest;
        }

        /** AOSP Standard: the standard span draws no decoration. */
        @Override
        public void drawLeadingMargin(Canvas canvas, Paint paint, int x,
                int dir, int top, int baseline, int bottom, CharSequence text,
                int start, int end, boolean isFirst, Layout layout) {
        }

        @Override
        public int getSpanTypeId() {
            return 1;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel destination, int flags) {
            destination.writeInt(first);
            destination.writeInt(rest);
        }
    }

    /**
     * AOSP {@code LeadingMarginSpan.LeadingMarginSpan2}: additionally asks
     * the layout how many lines share the first-line margin.
     */
    interface LeadingMarginSpan2 extends LeadingMarginSpan, WrapTogetherSpan {
        int getLeadingMarginLineCount();
    }
}
