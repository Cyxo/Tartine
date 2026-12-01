package tartine.apk;

import com.android.apksig.ApkVerifier;
import com.android.apksig.apk.ApkFormatException;
import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateEncodingException;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.TreeSet;

/**
 * APK signature verification and signer identity.
 *
 * <p>{@link #verify} runs the Android build tools' {@code apksig} verifier over
 * the whole APK: v1 JAR signatures, the v2/v3 APK Signing Block, and (when
 * present) v3.1 key rotation blocks. An APK is accepted only when at least one
 * scheme verifies and every present scheme is consistent. The returned
 * {@link Verified#signerSha256()} is a canonical, sorted, comma-separated list
 * of SHA-256 digests of the signer certificates' DER encodings, so the install
 * manager can persist it and require the same signer on later updates.
 *
 * <p>Multi-signer APKs are supported: every signer certificate contributes a
 * digest. A v3.1-rotated APK reports its newest signer certificate only, so a
 * later rotation is treated as a signer change; certificate-lineage updates
 * are a deliberate future extension.
 */
public final class ApkSignature {
    private ApkSignature() {
    }

    /** One verified APK: signer digests plus the schemes that verified. */
    public record Verified(String signerSha256, boolean v1, boolean v2,
            boolean v3) {

        /** Human-readable verified-scheme list, for example {@code "v2"}. */
        public String schemes() {
            StringBuilder text = new StringBuilder();
            if (v1) {
                text.append("v1");
            }
            if (v2) {
                if (text.length() > 0) {
                    text.append('+');
                }
                text.append("v2");
            }
            if (v3) {
                if (text.length() > 0) {
                    text.append('+');
                }
                text.append("v3");
            }
            return text.length() == 0 ? "none" : text.toString();
        }
    }

    /** The APK's signature is missing, invalid, or malformed. */
    public static final class VerificationException extends Exception {
        private static final long serialVersionUID = 1L;

        public VerificationException(String message) {
            super(message);
        }

        public VerificationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Verifies every signature present in {@code apk} and returns the signer
     * certificate digests. Throws {@link VerificationException} when the APK
     * is unsigned, tampered with, or otherwise not validly signed.
     */
    public static Verified verify(Path apk)
            throws IOException, VerificationException {
        ApkVerifier.Result result;
        try {
            result = new ApkVerifier.Builder(apk.toFile()).build().verify();
        } catch (ApkFormatException | IllegalStateException e) {
            throw new VerificationException(
                    "malformed APK: " + e.getMessage(), e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "APK signature algorithm unavailable", e);
        }
        if (!result.isVerified()) {
            throw new VerificationException(
                    "invalid APK signature: " + describe(result));
        }
        List<X509Certificate> certificates = result.getSignerCertificates();
        if (certificates.isEmpty()) {
            throw new VerificationException(
                    "APK signature has no signer certificate");
        }
        TreeSet<String> digests = new TreeSet<>();
        for (X509Certificate certificate : certificates) {
            digests.add(sha256(certificate));
        }
        return new Verified(String.join(",", digests),
                result.isVerifiedUsingV1Scheme(),
                result.isVerifiedUsingV2Scheme(),
                result.isVerifiedUsingV3Scheme());
    }

    /** Every verifier error, including per-signer errors. */
    private static String describe(ApkVerifier.Result result) {
        List<ApkVerifier.IssueWithParams> errors = result.getAllErrors();
        if (errors.isEmpty()) {
            return "no valid signature found";
        }
        StringBuilder message = new StringBuilder();
        for (ApkVerifier.IssueWithParams error : errors) {
            if (message.length() > 0) {
                message.append("; ");
            }
            message.append(error);
        }
        return message.toString();
    }

    /** Lowercase SHA-256 of one certificate's DER encoding. */
    private static String sha256(X509Certificate certificate)
            throws VerificationException {
        byte[] encoded;
        try {
            encoded = certificate.getEncoded();
        } catch (CertificateEncodingException e) {
            throw new VerificationException(
                    "cannot encode signer certificate", e);
        }
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
        StringBuilder hex = new StringBuilder(digest.getDigestLength() * 2);
        for (byte value : digest.digest(encoded)) {
            hex.append(Character.forDigit((value >> 4) & 0xF, 16));
            hex.append(Character.forDigit(value & 0xF, 16));
        }
        return hex.toString();
    }
}
