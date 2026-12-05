package tartine.guest;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.Key;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.KeyStoreSpi;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableEntryException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import javax.crypto.SecretKey;

/** JCA view of Tartine's shared AndroidKeyStore backend. */
final class AndroidKeyStoreSpi extends KeyStoreSpi {
    private final AndroidKeyStoreBackend backend;

    AndroidKeyStoreSpi(AndroidKeyStoreBackend backend) {
        this.backend = backend;
    }

    @Override
    public Key engineGetKey(String alias, char[] password)
            throws NoSuchAlgorithmException, UnrecoverableKeyException {
        return backend.getKey(alias);
    }

    @Override
    public Certificate[] engineGetCertificateChain(String alias) {
        return null;
    }

    @Override
    public Certificate engineGetCertificate(String alias) {
        return null;
    }

    @Override
    public Date engineGetCreationDate(String alias) {
        return backend.getCreationDate(alias);
    }

    @Override
    public void engineSetKeyEntry(String alias, Key key, char[] password,
            Certificate[] chain) throws KeyStoreException {
        if (key instanceof SecretKey secret) {
            backend.putKey(alias, secret);
            return;
        }
        throw new KeyStoreException("Only AES secret keys are supported");
    }

    @Override
    public void engineSetKeyEntry(String alias, byte[] key, Certificate[] chain)
            throws KeyStoreException {
        throw new KeyStoreException("Encoded private keys are not supported");
    }

    @Override
    public void engineSetCertificateEntry(String alias, Certificate certificate)
            throws KeyStoreException {
        throw new KeyStoreException("Certificate entries are not supported");
    }

    @Override
    public void engineDeleteEntry(String alias) throws KeyStoreException {
        backend.deleteEntry(alias);
    }

    @Override
    public Enumeration<String> engineAliases() {
        return Collections.enumeration(backend.aliases());
    }

    @Override
    public boolean engineContainsAlias(String alias) {
        return backend.containsAlias(alias);
    }

    @Override
    public int engineSize() {
        return backend.aliases().size();
    }

    @Override
    public boolean engineIsKeyEntry(String alias) {
        return backend.containsAlias(alias);
    }

    @Override
    public boolean engineIsCertificateEntry(String alias) {
        return false;
    }

    @Override
    public String engineGetCertificateAlias(Certificate certificate) {
        return null;
    }

    @Override
    public void engineStore(OutputStream stream, char[] password) {
        // AndroidKeyStore persists each mutation immediately; there is no
        // serializable whole-store representation to write to a stream.
    }

    @Override
    public void engineLoad(InputStream stream, char[] password)
            throws IOException, NoSuchAlgorithmException, CertificateException {
        if (stream != null) {
            throw new UnsupportedOperationException(
                    "AndroidKeyStore supports only load(null)");
        }
        loadBackend();
    }

    @Override
    public void engineLoad(KeyStore.LoadStoreParameter parameter)
            throws IOException, NoSuchAlgorithmException, CertificateException {
        if (parameter != null) {
            throw new UnsupportedOperationException(
                    "AndroidKeyStore supports only load(null)");
        }
        loadBackend();
    }

    private void loadBackend() throws IOException {
        try {
            backend.load();
        } catch (KeyStoreException e) {
            throw new IOException("Cannot load AndroidKeyStore", e);
        }
    }

    @Override
    public KeyStore.Entry engineGetEntry(String alias,
            KeyStore.ProtectionParameter protection)
            throws KeyStoreException, NoSuchAlgorithmException,
            UnrecoverableEntryException {
        SecretKey key = backend.getKey(alias);
        return key == null ? null : new KeyStore.SecretKeyEntry(key);
    }

    @Override
    public void engineSetEntry(String alias, KeyStore.Entry entry,
            KeyStore.ProtectionParameter protection) throws KeyStoreException {
        if (entry instanceof KeyStore.SecretKeyEntry secret) {
            backend.putKey(alias, secret.getSecretKey());
            return;
        }
        throw new KeyStoreException("Only SecretKeyEntry is supported");
    }

    @Override
    public boolean engineEntryInstanceOf(String alias,
            Class<? extends KeyStore.Entry> entryClass) {
        return entryClass == KeyStore.SecretKeyEntry.class
                && backend.getKey(alias) != null;
    }
}
