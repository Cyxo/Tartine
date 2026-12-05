package android.accounts;

import android.os.OperationCanceledException;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** AOSP future for an asynchronous AccountManager operation. */
public interface AccountManagerFuture<V> {
    boolean isDone();

    boolean isCancelled();

    V getResult() throws OperationCanceledException, IOException,
            AuthenticatorException;

    V getResult(long timeout, TimeUnit unit) throws OperationCanceledException,
            IOException, AuthenticatorException;

    boolean cancel(boolean mayInterruptIfRunning);

    void addOnDoneListener(Runnable listener);
}
