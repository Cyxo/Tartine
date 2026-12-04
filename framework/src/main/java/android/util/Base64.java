package android.util;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * AOSP {@code android.util.Base64} over the JDK codecs.
 *
 * <p>Ported from aosp-frameworks-base/core/java/android/util/Base64.java:
 * the flag bits are the AOSP ones, encoding wraps at 76 columns with LF (or
 * CRLF when {@link #CRLF} is set) unless {@link #NO_WRAP} is set, and the
 * decoder skips ASCII whitespace and accepts omitted padding, matching the
 * AOSP decoder's end-of-input states. Invalid input reports
 * {@code IllegalArgumentException("bad base-64")} like the platform.
 */
public final class Base64 {
    public static final int DEFAULT = 0;
    public static final int NO_PADDING = 1;
    public static final int NO_WRAP = 2;
    public static final int CRLF = 4;
    public static final int URL_SAFE = 8;
    public static final int NO_CLOSE = 16;

    private Base64() {
    }

    public static byte[] decode(String str, int flags) {
        return decode(str.getBytes(StandardCharsets.US_ASCII), flags);
    }

    public static byte[] decode(byte[] input, int flags) {
        return decode(input, 0, input.length, flags);
    }

    public static byte[] decode(byte[] input, int offset, int len, int flags) {
        StringBuilder text = new StringBuilder(len);
        for (int i = offset; i < offset + len; i++) {
            int c = input[i] & 0xff;
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                continue;
            }
            text.append((char) c);
        }
        String value = text.toString();
        int remainder = value.length() % 4;
        if (remainder == 1) {
            throw new IllegalArgumentException("bad base-64");
        }
        if (remainder != 0) {
            value = value + "===".substring(0, 4 - remainder);
        }
        try {
            java.util.Base64.Decoder decoder = (flags & URL_SAFE) != 0
                    ? java.util.Base64.getUrlDecoder()
                    : java.util.Base64.getDecoder();
            return decoder.decode(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("bad base-64", e);
        }
    }

    public static String encodeToString(byte[] input, int flags) {
        return encodeToString(input, 0, input.length, flags);
    }

    public static String encodeToString(byte[] input, int offset, int len,
            int flags) {
        return new String(encode(input, offset, len, flags),
                StandardCharsets.US_ASCII);
    }

    public static byte[] encode(byte[] input, int flags) {
        return encode(input, 0, input.length, flags);
    }

    public static byte[] encode(byte[] input, int offset, int len, int flags) {
        java.util.Base64.Encoder encoder = (flags & URL_SAFE) != 0
                ? java.util.Base64.getUrlEncoder()
                : java.util.Base64.getEncoder();
        if ((flags & NO_PADDING) != 0) {
            encoder = encoder.withoutPadding();
        }
        String text = encoder.encodeToString(
                Arrays.copyOfRange(input, offset, offset + len));
        if ((flags & NO_WRAP) != 0) {
            return text.getBytes(StandardCharsets.US_ASCII);
        }
        String separator = (flags & CRLF) != 0 ? "\r\n" : "\n";
        StringBuilder out = new StringBuilder(
                text.length() + text.length() / 76 + 2);
        for (int i = 0; i < text.length(); i += 76) {
            out.append(text, i, Math.min(i + 76, text.length()))
                    .append(separator);
        }
        return out.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
