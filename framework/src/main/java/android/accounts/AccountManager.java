package android.accounts;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import tartine.fw.AppFiles;

/**
 * Per-application AccountManager backed by Tartine's app-data directory.
 *
 * <p>Accounts retain insertion order, passwords and user data. Mutations are
 * persisted to {@code accounts.properties} when the host configured app data;
 * framework-only runs use the same store in memory. No Android authenticator
 * IPC is involved, so futures complete immediately.
 */
public final class AccountManager {
    private static final String TAG = "AccountManager";
    private static final String STORE_FILE = "accounts.properties";
    private static AccountManager instance;

    private final LinkedHashMap<Account, AccountData> accounts =
            new LinkedHashMap<>();
    private boolean loaded;

    private AccountManager() {
    }

    /** AOSP AccountManager.get: the process-wide manager for this app. */
    public static synchronized AccountManager get(Context context) {
        if (instance == null) {
            instance = new AccountManager();
        }
        return instance;
    }

    /** Test seam: forget the manager while leaving persisted files intact. */
    public static synchronized void resetForTests() {
        instance = null;
    }

    /** Accounts of the requested authenticator type, in insertion order. */
    public Account[] getAccountsByType(String type) {
        ensureLoaded();
        List<Account> result = new ArrayList<>();
        synchronized (accounts) {
            for (Account account : accounts.keySet()) {
                if (account.type.equals(type)) {
                    result.add(account);
                }
            }
        }
        return result.toArray(new Account[0]);
    }

    /** Every account in the store, in insertion order. */
    public Account[] getAccounts() {
        ensureLoaded();
        synchronized (accounts) {
            return accounts.keySet().toArray(new Account[0]);
        }
    }

    /** Adds an account, returning false when its name/type already exists. */
    public boolean addAccountExplicitly(Account account, String password,
            Bundle userData) {
        if (account == null) {
            throw new NullPointerException("account");
        }
        ensureLoaded();
        synchronized (accounts) {
            if (accounts.containsKey(account)) {
                return false;
            }
            AccountData data = new AccountData();
            data.password = password;
            if (userData != null) {
                for (String key : userData.keySet()) {
                    String value = userData.getString(key);
                    if (value != null) {
                        data.userData.put(key, value);
                    }
                }
            }
            accounts.put(account, data);
        }
        save();
        return true;
    }

    /**
     * Stores one user-data value on an existing account. AOSP treats a null
     * value as deleting the entry (AccountManagerService drops the row), so
     * the store removes the key instead of persisting a null.
     */
    public void setUserData(Account account, String key, String value) {
        ensureLoaded();
        synchronized (accounts) {
            AccountData data = accounts.get(account);
            if (data == null) {
                throw new IllegalArgumentException("Account does not exist");
            }
            if (value == null) {
                data.userData.remove(key);
            } else {
                data.userData.put(key, value);
            }
        }
        save();
    }

    /** Reads one user-data value, or null when absent. */
    public String getUserData(Account account, String key) {
        ensureLoaded();
        synchronized (accounts) {
            AccountData data = accounts.get(account);
            return data == null ? null : data.userData.get(key);
        }
    }

    /** Replaces an account password. */
    public void setPassword(Account account, String password) {
        ensureLoaded();
        synchronized (accounts) {
            AccountData data = accounts.get(account);
            if (data == null) {
                throw new IllegalArgumentException("Account does not exist");
            }
            data.password = password;
        }
        save();
    }

    /** Reads an account password, or null when none was set. */
    public String getPassword(Account account) {
        ensureLoaded();
        synchronized (accounts) {
            AccountData data = accounts.get(account);
            return data == null ? null : data.password;
        }
    }

    /** Removes an account and answers an already-completed boolean future. */
    public AccountManagerFuture<Boolean> removeAccount(Account account,
            AccountManagerCallback<Boolean> callback, Handler handler) {
        ensureLoaded();
        boolean removed;
        synchronized (accounts) {
            removed = accounts.remove(account) != null;
        }
        if (removed) {
            save();
        }
        ImmediateFuture<Boolean> future = new ImmediateFuture<>(removed);
        if (callback != null) {
            Runnable completion = () -> callback.run(future);
            if (handler == null) {
                completion.run();
            } else {
                handler.post(completion);
            }
        }
        return future;
    }

    private void ensureLoaded() {
        synchronized (accounts) {
            ensureLoadedLocked();
        }
    }

    private void ensureLoadedLocked() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = storeFile();
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            LinkedHashMap<Account, AccountData> restored =
                    new LinkedHashMap<>();
            int count = Integer.parseInt(properties.getProperty("count", "0"));
            for (int index = 0; index < count; index++) {
                String prefix = "account." + index + ".";
                Account account = new Account(
                        decode(properties.getProperty(prefix + "name")),
                        decode(properties.getProperty(prefix + "type")));
                AccountData data = new AccountData();
                data.password = decode(properties.getProperty(prefix + "password"));
                int dataCount = Integer.parseInt(
                        properties.getProperty(prefix + "data.count", "0"));
                for (int item = 0; item < dataCount; item++) {
                    String key = decode(properties.getProperty(
                            prefix + "data." + item + ".key"));
                    String value = decode(properties.getProperty(
                            prefix + "data." + item + ".value"));
                    data.userData.put(key, value);
                }
                restored.put(account, data);
            }
            accounts.putAll(restored);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Cannot read account store", e);
        }
    }

    private void save() {
        Path file = storeFile();
        if (file == null) {
            return;
        }
        Properties properties = new Properties();
        synchronized (accounts) {
            properties.setProperty("count", Integer.toString(accounts.size()));
            int index = 0;
            for (Map.Entry<Account, AccountData> entry : accounts.entrySet()) {
                String prefix = "account." + index++ + ".";
                properties.setProperty(prefix + "name",
                        encode(entry.getKey().name));
                properties.setProperty(prefix + "type",
                        encode(entry.getKey().type));
                if (entry.getValue().password != null) {
                    properties.setProperty(prefix + "password",
                            encode(entry.getValue().password));
                }
                Map<String, String> userData = entry.getValue().userData;
                properties.setProperty(prefix + "data.count",
                        Integer.toString(userData.size()));
                int item = 0;
                for (Map.Entry<String, String> data : userData.entrySet()) {
                    properties.setProperty(prefix + "data." + item + ".key",
                            encode(data.getKey()));
                    properties.setProperty(prefix + "data." + item + ".value",
                            encode(data.getValue()));
                    item++;
                }
            }
        }
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                properties.store(output, "Tartine AccountManager");
            }
        } catch (IOException e) {
            Log.w(TAG, "Cannot write account store", e);
        }
    }

    private static Path storeFile() {
        Path dataDir = AppFiles.dataDir();
        return dataDir == null ? null : dataDir.resolve(STORE_FILE);
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return value == null ? null : new String(
                Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static final class AccountData {
        private String password;
        private final Map<String, String> userData = new LinkedHashMap<>();
    }

    /** Completed future used by the synchronous in-process account store. */
    private static final class ImmediateFuture<V> implements AccountManagerFuture<V> {
        private final V result;

        ImmediateFuture(V result) {
            this.result = result;
        }

        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }

        @Override
        public V getResult() {
            return result;
        }

        @Override
        public V getResult(long timeout, TimeUnit unit) {
            return result;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            return false;
        }

        @Override
        public void addOnDoneListener(Runnable listener) {
            listener.run();
        }
    }
}
