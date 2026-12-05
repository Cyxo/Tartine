package tartine.guest;

import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;

/**
 * Windows TPM-backed RSA-OAEP key protector.
 *
 * <p>The RSA key is persisted by the Microsoft Platform Crypto Provider and is
 * never exportable. Only the small AES key blobs cross this boundary: wrapping
 * and unwrapping happen inside the TPM, while the resulting AndroidKeyStore
 * entries remain ordinary JCE keys when the guest uses them.
 */
final class WindowsTpm {
    private static final String PLATFORM_PROVIDER =
            "Microsoft Platform Crypto Provider";
    private static final String RSA_ALGORITHM = "RSA";
    private static final String SHA256_ALGORITHM = "SHA256";
    private static final String LENGTH_PROPERTY = "Length";
    private static final String EXPORT_POLICY_PROPERTY = "Export Policy";
    private static final int RSA_BITS = 2048;
    private static final int NCRYPT_PAD_OAEP_FLAG = 0x00000004;
    private static final int NTE_EXISTS = 0x8009000F;

    private final Ncrypt ncrypt;
    private final Pointer provider;
    private final Pointer key;

    /** Opens or creates the package's non-exportable TPM wrapping key. */
    WindowsTpm(String keyName) throws GeneralSecurityException {
        if (!Platform.isWindows()) {
            throw new GeneralSecurityException("Windows TPM is not available");
        }
        Pointer openedProvider = null;
        Pointer openedKey = null;
        try {
            ncrypt = Ncrypt.INSTANCE;
            PointerByReference providerRef = new PointerByReference();
            check(ncrypt.NCryptOpenStorageProvider(providerRef,
                    new WString(PLATFORM_PROVIDER), 0), "open TPM provider");
            openedProvider = providerRef.getValue();

            PointerByReference keyRef = new PointerByReference();
            int status = ncrypt.NCryptCreatePersistedKey(openedProvider, keyRef,
                    new WString(RSA_ALGORITHM), new WString(keyName), 0, 0);
            final boolean created = status == 0;
            if (status == NTE_EXISTS) {
                status = ncrypt.NCryptOpenKey(openedProvider, keyRef,
                        new WString(keyName), 0, 0);
            }
            check(status, "open wrapping key");
            openedKey = keyRef.getValue();
            if (created) {
                setIntProperty(openedKey, LENGTH_PROPERTY, RSA_BITS);
                // Zero is NCRYPT_ALLOW_EXPORT_FLAG's absence: no export.
                setIntProperty(openedKey, EXPORT_POLICY_PROPERTY, 0);
                check(ncrypt.NCryptFinalizeKey(openedKey, 0),
                        "finalize wrapping key");
            }
            provider = openedProvider;
            key = openedKey;
        } catch (GeneralSecurityException | RuntimeException | LinkageError e) {
            free(openedKey);
            free(openedProvider);
            if (e instanceof GeneralSecurityException failure) {
                throw failure;
            }
            throw new GeneralSecurityException("Windows TPM is not available", e);
        }
    }

    byte[] wrap(byte[] plaintext) throws GeneralSecurityException {
        return crypt(true, plaintext);
    }

    byte[] unwrap(byte[] wrapped) throws GeneralSecurityException {
        return crypt(false, wrapped);
    }

    private synchronized byte[] crypt(boolean encrypt, byte[] input)
            throws GeneralSecurityException {
        if (input == null) {
            throw new NullPointerException("input");
        }
        OaepPaddingInfo padding = new OaepPaddingInfo();
        IntByReference size = new IntByReference();
        int status = encrypt
                ? ncrypt.NCryptEncrypt(key, input, input.length, padding,
                        null, 0, size, NCRYPT_PAD_OAEP_FLAG)
                : ncrypt.NCryptDecrypt(key, input, input.length, padding,
                        null, 0, size, NCRYPT_PAD_OAEP_FLAG);
        check(status, encrypt ? "wrap key" : "unwrap key");
        byte[] output = new byte[size.getValue()];
        status = encrypt
                ? ncrypt.NCryptEncrypt(key, input, input.length, padding,
                        output, output.length, size, NCRYPT_PAD_OAEP_FLAG)
                : ncrypt.NCryptDecrypt(key, input, input.length, padding,
                        output, output.length, size, NCRYPT_PAD_OAEP_FLAG);
        check(status, encrypt ? "wrap key" : "unwrap key");
        return size.getValue() == output.length ? output
                : Arrays.copyOf(output, size.getValue());
    }

    private void setIntProperty(Pointer object, String name, int value)
            throws GeneralSecurityException {
        byte[] bytes = {(byte) value, (byte) (value >>> 8),
                (byte) (value >>> 16), (byte) (value >>> 24)};
        check(ncrypt.NCryptSetProperty(object, new WString(name), bytes,
                bytes.length, 0), "set " + name);
    }

    private void free(Pointer object) {
        if (object != null && ncrypt != null) {
            ncrypt.NCryptFreeObject(object);
        }
    }

    private static void check(int status, String operation)
            throws GeneralSecurityException {
        if (status != 0) {
            throw new GeneralSecurityException(String.format(
                    "TPM %s failed with NTSTATUS 0x%08X", operation, status));
        }
    }

    /** Minimal ncrypt.dll surface used by the wrapping-key protector. */
    // JNA requires the exact native export names from ncrypt.dll.
    @SuppressWarnings({"checkstyle:AbbreviationAsWordInName",
            "checkstyle:MethodName"})
    interface Ncrypt extends Library {
        Ncrypt INSTANCE = Native.load("ncrypt", Ncrypt.class);

        int NCryptOpenStorageProvider(PointerByReference provider,
                WString providerName, int flags);

        int NCryptCreatePersistedKey(Pointer provider, PointerByReference key,
                WString algorithm, WString keyName, int legacyKeySpec, int flags);

        int NCryptOpenKey(Pointer provider, PointerByReference key,
                WString keyName, int legacyKeySpec, int flags);

        int NCryptFinalizeKey(Pointer key, int flags);

        int NCryptSetProperty(Pointer object, WString property, byte[] input,
                int inputSize, int flags);

        int NCryptEncrypt(Pointer key, byte[] input, int inputSize,
                OaepPaddingInfo padding, byte[] output, int outputSize,
                IntByReference resultSize, int flags);

        int NCryptDecrypt(Pointer key, byte[] input, int inputSize,
                OaepPaddingInfo padding, byte[] output, int outputSize,
                IntByReference resultSize, int flags);

        int NCryptFreeObject(Pointer object);
    }

    /** BCRYPT_OAEP_PADDING_INFO configured for SHA-256 and an empty label. */
    public static final class OaepPaddingInfo extends Structure {
        public Pointer pszAlgId;
        public Pointer pbLabel;
        public int cbLabel;

        @SuppressWarnings("unused") // Keeps the wide algorithm string alive.
        private final Memory algorithm;

        OaepPaddingInfo() {
            algorithm = new Memory((SHA256_ALGORITHM.length() + 1L) * 2);
            algorithm.setWideString(0, SHA256_ALGORITHM);
            pszAlgId = algorithm;
            pbLabel = null;
            cbLabel = 0;
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("pszAlgId", "pbLabel", "cbLabel");
        }
    }
}
