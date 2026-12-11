package tartine.apk;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** String-pool decoding covers CESU-8 (AOSP) and standard 4-byte UTF-8. */
class StringDecodeTest {

    private static final int THUMBS_UP = 0x1F44D;

    @Test
    void decodesCesu8SurrogateHalvesAsOneCodePoint() throws Exception {
        byte[] cesu8 = {(byte) 0xED, (byte) 0xA0, (byte) 0xBD,
                (byte) 0xED, (byte) 0xB1, (byte) 0x8D};

        String text = BinaryXml.decodeMutF8(cesu8, 0, cesu8.length);

        assertEquals(2, text.length());
        assertEquals(1, text.codePointCount(0, text.length()));
        assertEquals(THUMBS_UP, text.codePointAt(0));
    }

    @Test
    void decodesStandardFourByteUtf8() throws Exception {
        byte[] utf8 = {(byte) 0xF0, (byte) 0x9F, (byte) 0x91, (byte) 0x8D};

        String text = BinaryXml.decodeMutF8(utf8, 0, utf8.length);

        assertEquals(2, text.length());
        assertEquals(1, text.codePointCount(0, text.length()));
        assertEquals(THUMBS_UP, text.codePointAt(0));
    }
}
