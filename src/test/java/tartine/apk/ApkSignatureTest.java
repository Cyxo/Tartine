package tartine.apk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.android.apksig.ApkSigner;
import com.android.apksig.KeyConfig;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Signature pins: a valid v2 APK is accepted with a stable signer digest, an
 * unsigned or tampered APK is refused, and different keys identify different
 * signers. The tiny PKCS#12 fixtures under {@code src/test/resources} are
 * throwaway test signers (password {@code tartine}); never use them for real
 * APKs.
 */
class ApkSignatureTest {
    private static final String PASSWORD = "tartine";

    @TempDir
    Path temp;

    @Test
    void verifiesV2SignatureAndReturnsSignerDigest() throws Exception {
        ApkSignature.Verified verified =
                ApkSignature.verify(signedApk("signer1.p12"));

        assertTrue(verified.v2());
        assertFalse(verified.v1());
        assertFalse(verified.v3());
        assertEquals("v2", verified.schemes());
        assertEquals(64, verified.signerSha256().length());
    }

    @Test
    void rejectsUnsignedApk() throws Exception {
        ApkSignature.VerificationException failure = assertThrows(
                ApkSignature.VerificationException.class,
                () -> ApkSignature.verify(unsignedApk()));

        assertTrue(failure.getMessage().contains("signature"),
                failure.getMessage());
    }

    @Test
    void rejectsTamperedApk() throws Exception {
        Path apk = signedApk("signer1.p12");
        flipEntryByte(apk, "assets/payload.bin");

        ApkSignature.VerificationException failure = assertThrows(
                ApkSignature.VerificationException.class,
                () -> ApkSignature.verify(apk));

        assertTrue(failure.getMessage().contains("integrity"),
                failure.getMessage());
    }

    @Test
    void differentSignersProduceDifferentDigests() throws Exception {
        String first = ApkSignature.verify(
                signedApk("signer1.p12")).signerSha256();
        String second = ApkSignature.verify(
                signedApk("signer2.p12")).signerSha256();

        assertNotEquals(first, second);
    }

    /** A minimal APK-shaped zip with a binary manifest and payload. */
    private Path unsignedApk() throws Exception {
        Path apk = Files.createTempFile(temp, "unsigned-", ".apk");
        Fixtures.AxNode manifest = Fixtures.AxNode.node("manifest", List.of(
                Fixtures.AxNode.node("uses-sdk", List.of(),
                        Fixtures.AxAttr.android("minSdkVersion",
                                BinaryXml.TYPE_INT_DEC, 24),
                        Fixtures.AxAttr.android("targetSdkVersion",
                                BinaryXml.TYPE_INT_DEC, 36))),
                Fixtures.AxAttr.plain("package", "com.example.signed"));
        Map<String, byte[]> entries = new LinkedHashMap<>();
        // apksig resolves uses-sdk attributes by their android.R.attr IDs.
        entries.put("AndroidManifest.xml", Fixtures.axml(manifest, Map.of(
                "minSdkVersion", 0x0101020C,
                "targetSdkVersion", 0x01010270)));
        entries.put("assets/payload.bin", new byte[4096]);
        Fixtures.zip(apk, entries);
        return apk;
    }

    /** Signs {@link #unsignedApk()} with one test keystore (v2 only). */
    private Path signedApk(String keystore) throws Exception {
        Path unsigned = unsignedApk();
        Path signed = Files.createTempFile(temp, "signed-", ".apk");
        sign(unsigned, signed, keystore);
        return signed;
    }

    private static void sign(Path unsigned, Path signed, String keystore)
            throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = ApkSignatureTest.class.getResourceAsStream(
                "/tartine/apk/" + keystore)) {
            assertNotNull(in, keystore);
            store.load(in, PASSWORD.toCharArray());
        }
        PrivateKey key = (PrivateKey) store.getKey("signer",
                PASSWORD.toCharArray());
        List<X509Certificate> certificates = new ArrayList<>();
        for (Certificate certificate : store.getCertificateChain("signer")) {
            certificates.add((X509Certificate) certificate);
        }
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder(
                "signer", new KeyConfig.Jca(key), certificates).build();
        new ApkSigner.Builder(List.of(signer))
                .setInputApk(unsigned.toFile())
                .setOutputApk(signed.toFile())
                .setV1SigningEnabled(false)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(false)
                .setMinSdkVersion(24)
                .build()
                .sign();
    }

    /** Flips one byte inside an entry's local file data. */
    private static void flipEntryByte(Path apk, String entryName)
            throws Exception {
        byte[] bytes = Files.readAllBytes(apk);
        byte[] name = entryName.getBytes(StandardCharsets.UTF_8);
        int nameOffset = indexOf(bytes, name);
        assertTrue(nameOffset >= 30, entryName);
        int header = nameOffset - 30;
        assertEquals(0x50, bytes[header] & 0xFF);
        assertEquals(0x4B, bytes[header + 1] & 0xFF);
        int nameLength = u16(bytes, header + 26);
        int extraLength = u16(bytes, header + 28);
        int data = header + 30 + nameLength + extraLength;
        assertTrue(data + 1 < bytes.length);
        bytes[data + 1] ^= 0xFF;
        Files.write(apk, bytes);
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            if (Arrays.equals(haystack, i, i + needle.length,
                    needle, 0, needle.length)) {
                return i;
            }
        }
        return -1;
    }

    private static int u16(byte[] bytes, int offset) {
        return (bytes[offset] & 0xFF) | ((bytes[offset + 1] & 0xFF) << 8);
    }
}
