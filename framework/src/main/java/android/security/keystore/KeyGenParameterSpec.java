package android.security.keystore;

import java.security.spec.AlgorithmParameterSpec;

/**
 * Parameters for a key generated into AndroidKeyStore.
 *
 * <p>This models the AOSP value object and builder used by key generators.
 * Tartine's backend reads the alias and key size; authentication and algorithm
 * constraints are retained here so callers observe the same builder contract.
 */
public final class KeyGenParameterSpec implements AlgorithmParameterSpec {
    private final String keystoreAlias;
    private final int purposes;
    private final int keySize;
    private final String[] blockModes;
    private final String[] encryptionPaddings;
    private final String[] signaturePaddings;
    private final String[] digests;
    private final boolean userAuthenticationRequired;
    private final int userAuthenticationValidityDurationSeconds;
    private final boolean randomizedEncryptionRequired;

    private KeyGenParameterSpec(Builder builder) {
        keystoreAlias = builder.keystoreAlias;
        purposes = builder.purposes;
        keySize = builder.keySize;
        blockModes = builder.blockModes.clone();
        encryptionPaddings = builder.encryptionPaddings.clone();
        signaturePaddings = builder.signaturePaddings.clone();
        digests = builder.digests.clone();
        userAuthenticationRequired = builder.userAuthenticationRequired;
        userAuthenticationValidityDurationSeconds =
                builder.userAuthenticationValidityDurationSeconds;
        randomizedEncryptionRequired = builder.randomizedEncryptionRequired;
    }

    public String getKeystoreAlias() {
        return keystoreAlias;
    }

    public int getPurposes() {
        return purposes;
    }

    /** Requested key size in bits, or -1 for the algorithm default. */
    public int getKeySize() {
        return keySize;
    }

    public String[] getBlockModes() {
        return blockModes.clone();
    }

    public String[] getEncryptionPaddings() {
        return encryptionPaddings.clone();
    }

    public String[] getSignaturePaddings() {
        return signaturePaddings.clone();
    }

    public String[] getDigests() {
        return digests.clone();
    }

    public boolean isUserAuthenticationRequired() {
        return userAuthenticationRequired;
    }

    /** Seconds a key stays usable after authentication, or -1 for every use. */
    public int getUserAuthenticationValidityDurationSeconds() {
        return userAuthenticationValidityDurationSeconds;
    }

    public boolean isRandomizedEncryptionRequired() {
        return randomizedEncryptionRequired;
    }

    /** AOSP-style builder for {@link KeyGenParameterSpec}. */
    public static final class Builder {
        private final String keystoreAlias;
        private final int purposes;
        private int keySize = -1;
        private String[] blockModes = new String[0];
        private String[] encryptionPaddings = new String[0];
        private String[] signaturePaddings = new String[0];
        private String[] digests = new String[0];
        private boolean userAuthenticationRequired;
        private int userAuthenticationValidityDurationSeconds = -1;
        private boolean randomizedEncryptionRequired = true;

        public Builder(String keystoreAlias, int purposes) {
            if (keystoreAlias == null || keystoreAlias.isEmpty()) {
                throw new IllegalArgumentException("keystoreAlias must not be empty");
            }
            this.keystoreAlias = keystoreAlias;
            this.purposes = purposes;
        }

        public Builder setKeySize(int keySize) {
            if (keySize <= 0) {
                throw new IllegalArgumentException("keySize must be positive");
            }
            this.keySize = keySize;
            return this;
        }

        public Builder setBlockModes(String... blockModes) {
            this.blockModes = nonNullValues(blockModes, "blockModes");
            return this;
        }

        public Builder setEncryptionPaddings(String... encryptionPaddings) {
            this.encryptionPaddings =
                    nonNullValues(encryptionPaddings, "encryptionPaddings");
            return this;
        }

        public Builder setSignaturePaddings(String... signaturePaddings) {
            this.signaturePaddings =
                    nonNullValues(signaturePaddings, "signaturePaddings");
            return this;
        }

        public Builder setDigests(String... digests) {
            this.digests = nonNullValues(digests, "digests");
            return this;
        }

        public Builder setUserAuthenticationRequired(boolean required) {
            userAuthenticationRequired = required;
            return this;
        }

        public Builder setUserAuthenticationValidityDurationSeconds(int seconds) {
            if (seconds < 0) {
                throw new IllegalArgumentException("seconds must not be negative");
            }
            userAuthenticationValidityDurationSeconds = seconds;
            return this;
        }

        public Builder setRandomizedEncryptionRequired(boolean required) {
            randomizedEncryptionRequired = required;
            return this;
        }

        public KeyGenParameterSpec build() {
            return new KeyGenParameterSpec(this);
        }

        private static String[] nonNullValues(String[] values, String name) {
            if (values == null) {
                throw new NullPointerException(name);
            }
            String[] copy = values.clone();
            for (String value : copy) {
                if (value == null) {
                    throw new NullPointerException(name + " contains null");
                }
            }
            return copy;
        }
    }
}
