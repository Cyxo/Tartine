package tartine.apk;

import android.os.Build;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import tartine.fw.AppResourceHost;
import tartine.fw.DisplayConfig;
import tartine.fw.ResValue;
import tartine.fw.SystemBitmaps;
import tartine.fw.ThemeMode;
import tartine.fw.XmlNode;

/**
 * Framework resource host over the committed compiled AOSP resource archive
 * ({@code tartine/framework-res/framework-res.zip}): the linked
 * {@code resources.arsc} plus every non-bitmap compiled resource entry.
 *
 * <p>It resolves {@code android} package ids (drawable XML, colors, values,
 * styles, arrays, raw assets) through the same {@link ResourceTable} /
 * {@code BinaryXml} readers as an app APK. Bitmap ids are deliberately handed
 * back to {@link SystemBitmaps} so the existing PNG catalog keeps serving their
 * bytes and qualifier selection; the archive itself carries no PNGs.
 *
 * <p>Installed by {@code tartine.Main} before guest code launches. A missing or
 * unreadable archive logs one warning and answers null, keeping today's bitmap
 * baseline behavior.
 */
public final class FrameworkResourceHost implements AppResourceHost {

    private static final Logger LOG =
            Logger.getLogger(FrameworkResourceHost.class.getName());
    private static final String ARCHIVE = "tartine/framework-res/framework-res.zip";
    private static final String ARSC = "resources.arsc";

    private final ResourceHostAdapter adapter;
    private final ResourceTable table;
    private final ResourceTable.DeviceConfig device;
    private volatile FrameworkResourceHost oppositeNight;

    private FrameworkResourceHost(ResourceTable table, ResourceHostAdapter adapter,
            ResourceTable.DeviceConfig device) {
        this.table = table;
        this.adapter = adapter;
        this.device = device;
    }

    /**
     * Loads the packaged archive, or returns null (logged once) when it is
     * absent or malformed.
     */
    public static FrameworkResourceHost load() {
        try (InputStream stream = FrameworkResourceHost.class.getResourceAsStream(
                "/" + ARCHIVE)) {
            if (stream == null) {
                LOG.warning("framework resources: archive missing (" + ARCHIVE + ")");
                return null;
            }
            Map<String, byte[]> entries = readEntries(stream);
            byte[] arsc = entries.get(ARSC);
            if (arsc == null) {
                LOG.warning("framework resources: archive has no " + ARSC);
                return null;
            }
            ResourceTable table = ResourceTable.parse(arsc);
            ResourceTable.DeviceConfig device = new ResourceTable.DeviceConfig(
                    DisplayConfig.densityDpi(), Build.VERSION.SDK_INT,
                    ThemeMode.isDark());
            ResourceHostAdapter adapter = new ResourceHostAdapter(table,
                    ResourceSource.of(entries), device);
            FrameworkResourceHost host = new FrameworkResourceHost(table,
                    adapter, device);
            LOG.fine("framework resources: " + entries.size() + " entries, "
                    + table.ids() + " ids");
            return host;
        } catch (IOException | RuntimeException invalid) {
            LOG.log(Level.WARNING, "framework resources: cannot read " + ARCHIVE,
                    invalid);
            return null;
        }
    }

    private static Map<String, byte[]> readEntries(InputStream stream)
            throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    entries.put(entry.getName(), zip.readAllBytes());
                }
            }
        }
        return entries;
    }

    @Override
    public FrameworkResourceHost forNightMode(boolean night) {
        if (device.night() == night) {
            return this;
        }
        FrameworkResourceHost result = oppositeNight;
        if (result == null) {
            ResourceTable.DeviceConfig override = new ResourceTable.DeviceConfig(
                    device.densityDpi(), device.sdkVersion(), night);
            result = new FrameworkResourceHost(table,
                    adapter.forNightMode(night), override);
            result.oppositeNight = this;
            oppositeNight = result;
        }
        return result;
    }

    @Override
    public ResValue value(int resId) {
        return value(resId, 0);
    }

    @Override
    public ResValue value(int resId, int densityDpi) {
        if (isBitmap(resId)) {
            int density = densityDpi > 0 ? densityDpi : DisplayConfig.densityDpi();
            return SystemBitmaps.value(resId, density);
        }
        return adapter.value(resId, densityDpi);
    }

    /** Bitmap ids (and bitmap aliases) stay on the existing PNG catalog. */
    private static boolean isBitmap(int resId) {
        return (resId >>> 24) == 0x01 && SystemBitmaps.resourceName(resId, 1) != null;
    }

    @Override
    public ResValue attribute(int attrId, int[] styles) {
        return adapter.attribute(attrId, styles);
    }

    @Override
    public XmlNode xml(int resId) {
        return adapter.xml(resId);
    }

    @Override
    public List<ResValue> arrayValues(int resId) {
        return adapter.arrayValues(resId);
    }

    @Override
    public byte[] asset(String path) {
        return adapter.asset(path);
    }

    @Override
    public String[] assetList(String dir) {
        return adapter.assetList(dir);
    }

    @Override
    public String resourceName(int resId, int part) {
        String name = SystemBitmaps.resourceName(resId, part);
        return name != null ? name : adapter.resourceName(resId, part);
    }

    @Override
    public int identifier(String name, String type, String pkg) {
        int id = SystemBitmaps.identifier(name, type, pkg);
        return id != 0 ? id : adapter.identifier(name, type, pkg);
    }

    /** The resolved table, for diagnostics/tests. */
    public ResourceTable table() {
        return table;
    }

    /** The configuration the table resolves against. */
    public ResourceTable.DeviceConfig device() {
        return device;
    }
}
