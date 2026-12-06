package android.accounts;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.os.Bundle;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppFiles;

/** Persistent per-app account storage and immediate futures. */
class AccountManagerTest {
    @TempDir
    Path temp;

    @AfterEach
    void resetSeams() {
        AccountManager.resetForTests();
        AppFiles.reset();
    }

    @Test
    void accountsUserDataAndRemovalRoundTrip() throws Exception {
        AppFiles.configure(temp);
        AccountManager manager = AccountManager.get(new Context());
        assertSame(manager, AccountManager.get(new Context()));
        Account account = new Account("person@example.com", "com.example");
        Bundle userData = new Bundle();
        userData.putString("uuid", "user-1");
        assertTrue(manager.addAccountExplicitly(account, "secret", userData));
        assertFalse(manager.addAccountExplicitly(account, null, null));
        assertArrayEquals(new Account[] {account},
                manager.getAccountsByType("com.example"));
        assertEquals("secret", manager.getPassword(account));

        manager.setUserData(account, "uuid", "user-2");
        manager.setPassword(account, "new-secret");
        assertEquals("user-2", manager.getUserData(account, "uuid"));
        assertEquals("new-secret", manager.getPassword(account));
        assertNull(manager.getUserData(account, "missing"));

        // AOSP drops the row for a null value instead of storing it.
        manager.setUserData(account, "uuid", null);
        assertNull(manager.getUserData(account, "uuid"));
        manager.setUserData(account, "uuid", "user-3");
        assertEquals("user-3", manager.getUserData(account, "uuid"));

        AtomicBoolean called = new AtomicBoolean();
        AccountManagerFuture<Boolean> future = manager.removeAccount(account,
                result -> called.set(true), null);
        assertTrue(future.isDone());
        assertTrue(future.getResult());
        assertTrue(called.get());
        assertEquals(0, manager.getAccounts().length);
    }

    @Test
    void storeSurvivesManagerRecreation() {
        AppFiles.configure(temp);
        Account account = new Account("person@example.com", "com.example");
        Bundle userData = new Bundle();
        userData.putString("uuid", "user-1");
        AccountManager.get(new Context()).addAccountExplicitly(
                account, "secret", userData);

        AccountManager.resetForTests();
        AccountManager reloaded = AccountManager.get(new Context());
        assertArrayEquals(new Account[] {account},
                reloaded.getAccountsByType("com.example"));
        assertEquals("secret", reloaded.getPassword(account));
        assertEquals("user-1", reloaded.getUserData(account, "uuid"));
    }
}
