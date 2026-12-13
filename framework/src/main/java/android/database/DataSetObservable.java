package android.database;

/**
 * Tartine: adapter notification registry, mirroring AOSP
 * {@code android.database.DataSetObservable}. Iterates a snapshot so an
 * observer may unregister from its own callback.
 */
public class DataSetObservable extends Observable<DataSetObserver> {

    public void notifyChanged() {
        Object[] snapshot;
        synchronized (mObservers) {
            snapshot = mObservers.toArray();
        }
        for (Object observer : snapshot) {
            ((DataSetObserver) observer).onChanged();
        }
    }

    public void notifyInvalidated() {
        Object[] snapshot;
        synchronized (mObservers) {
            snapshot = mObservers.toArray();
        }
        for (Object observer : snapshot) {
            ((DataSetObserver) observer).onInvalidated();
        }
    }
}
