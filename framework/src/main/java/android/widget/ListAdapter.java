package android.widget;

/**
 * Tartine: the adapter contract list views consume. AOSP's interface adds
 * per-item enablement on top of {@link Adapter}.
 */
public interface ListAdapter extends Adapter {

    boolean areAllItemsEnabled();

    boolean isEnabled(int position);
}
