package android.accounts;

/** AOSP callback invoked when an AccountManager future completes. */
public interface AccountManagerCallback<V> {
    void run(AccountManagerFuture<V> future);
}
