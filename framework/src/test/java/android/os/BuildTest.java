package android.os;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** API level identities exposed to guest feature guards. */
class BuildTest {

    @Test
    void androidSixteenReportsMajorAndFullVersions() {
        assertEquals(36, Build.VERSION.SDK_INT);
        assertEquals(3_600_000, Build.VERSION.SDK_INT_FULL);
        assertEquals(Build.VERSION_CODES_FULL.BAKLAVA,
                Build.VERSION.SDK_INT_FULL);
    }
}
