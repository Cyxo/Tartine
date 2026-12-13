package android.content.pm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.content.ComponentName;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.PackageConfig;
import tartine.fw.PermissionManager;

/** Service-info lookups honour the installed manifest's service declarations. */
class PackageManagerTest {

    private static final String PKG = "com.example.app";
    private static final String DECLARED = PKG + ".DeclaredService";

    @BeforeEach
    void installPackage() {
        PermissionManager.configure(PKG, List.of(), 36, null);
        PackageConfig.install(PKG, 36, 0);
        PackageConfig.installServices(Set.of(DECLARED));
    }

    @Test
    void declaredServiceAnswersItsInfo() throws Exception {
        ServiceInfo info = new PackageManager().getServiceInfo(
                new ComponentName(PKG, DECLARED), 0);

        assertNotNull(info);
        assertEquals(PKG, info.packageName);
        assertEquals(DECLARED, info.name);
    }

    @Test
    void undeclaredServiceIsNotFound() {
        PackageManager manager = new PackageManager();

        assertThrows(PackageManager.NameNotFoundException.class,
                () -> manager.getServiceInfo(new ComponentName(PKG,
                        PKG + ".MissingService"), 0));
    }
}
