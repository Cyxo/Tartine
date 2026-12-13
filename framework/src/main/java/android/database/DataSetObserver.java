package android.database;

/**
 * Tartine: receiver for adapter data-change notifications. AOSP's base class
 * is inert; subclasses override either callback.
 */
public class DataSetObserver {

    public DataSetObserver() {
    }

    public void onChanged() {
    }

    public void onInvalidated() {
    }
}
