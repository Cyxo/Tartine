package tartine.apk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import tartine.fw.AppResourceHost;
import tartine.fw.ResValue;
import tartine.fw.SystemBitmaps;
import tartine.fw.SystemColors;
import tartine.fw.SystemStyles;
import tartine.fw.XmlNode;

/**
 * Host half of {@link AppResourceHost}: resolves the installed APK's
 * {@code resources.arsc} values and compiled XML for the framework.
 *
 * <p>Wraps a parsed {@link ResourceTable} plus the {@link ApkReader} the
 * table came from, so a layout resource id resolves to the entry file the
 * table points at and the framework can inflate it. Reference
 * ({@code TYPE_REFERENCE}) and attribute-indirection ({@code TYPE_ATTRIBUTE})
 * links are followed here, bounded so a malformed table cannot loop.
 */
public final class ResourceHostAdapter implements AppResourceHost {

    private static final int TYPE_NULL = 0x00;
    private static final int TYPE_STRING = 0x03;
    private static final int TYPE_REFERENCE = 0x01;
    private static final int TYPE_ATTRIBUTE = 0x02;
    private static final int DATA_NULL_UNDEFINED = 0;
    private static final int MAX_DEPTH = 20;

    private final ResourceTable table;
    private final ResourceSource source;
    private final ResourceTable.DeviceConfig device;
    private volatile ResourceHostAdapter oppositeNight;

    /**
     * Binds a parsed table to the APK it came from.
     *
     * @param table the app's parsed {@code resources.arsc}
     * @param apk the APK entries the table's file references point into
     * @param device the device configuration to resolve against
     */
    public ResourceHostAdapter(ResourceTable table, ApkReader apk,
            ResourceTable.DeviceConfig device) {
        this(table, ResourceSource.of(apk), device);
    }

    /** Binds a parsed table to an arbitrary entry source (framework archive). */
    public ResourceHostAdapter(ResourceTable table, ResourceSource source,
            ResourceTable.DeviceConfig device) {
        this.table = table;
        this.source = source;
        this.device = device;
    }

    @Override
    public ResourceHostAdapter forNightMode(boolean night) {
        if (device.night() == night) {
            return this;
        }
        ResourceHostAdapter result = oppositeNight;
        if (result == null) {
            ResourceTable.DeviceConfig override = new ResourceTable.DeviceConfig(
                    device.densityDpi(), device.sdkVersion(), night);
            result = new ResourceHostAdapter(table, source, override);
            result.oppositeNight = this;
            oppositeNight = result;
        }
        return result;
    }

    @Override
    public ResValue value(int resId) {
        return resolve(resId, 0);
    }

    @Override
    public ResValue value(int resId, int densityDpi) {
        if (densityDpi <= 0) {
            return value(resId);
        }
        ResourceTable.DeviceConfig densityDevice = new ResourceTable.DeviceConfig(
                densityDpi, device.sdkVersion(), device.night());
        return new ResourceHostAdapter(table, source, densityDevice).resolve(resId, 0);
    }

    private ResValue resolve(int resId, int depth) {
        if (resId <= 0 || depth > MAX_DEPTH) {
            return null;
        }
        ResourceTable.ConfValue conf = table.value(resId & 0xFFFFFFFFL, device);
        if (conf == null) {
            return systemValue(resId);
        }
        int type = conf.dataType();
        int data = conf.data();
        if (type == TYPE_REFERENCE) {
            return resolve(data, depth + 1);
        }
        String text = type == TYPE_STRING ? table.string(data) : null;
        return new ResValue(type, data, text, resId, conf.density());
    }

    /**
     * The {@code android} package ({@code 0x01}) is not part of the installed
     * APK's table. Generated baselines answer its flat colors and complete
     * bitmap inventory; other android-package ids stay absent so they surface
     * as the framework's named gap instead of a silent zero.
     */
    private ResValue systemValue(int resId) {
        if ((resId >>> 24) != 0x01) {
            return null;
        }
        Integer argb = SystemColors.get(resId);
        if (argb != null) {
            return new ResValue(BinaryXml.TYPE_COLOR_ARGB8, argb, null, resId);
        }
        return SystemBitmaps.value(resId, device.densityDpi());
    }

    @Override
    public ResValue attribute(int attrId, int[] styles) {
        if (styles == null) {
            return null;
        }
        for (int i = styles.length - 1; i >= 0; i--) {
            ResValue found = attributeIn(styles[i], attrId, 0);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** Search one style (and its parent chain) for an attribute. */
    private ResValue attributeIn(int styleId, int attrId, int depth) {
        if (styleId <= 0 || depth > MAX_DEPTH) {
            return null;
        }
        ResourceTable.Bag bag = table.bag(styleId & 0xFFFFFFFFL, device);
        if (bag == null) {
            // An app style can inherit a platform theme style (for example
            // Theme.MaterialComponents.Light -> Theme.Material.Light). Those
            // bags live in the framework archive, not this table, so resolve
            // the attribute through the installed framework host before the
            // small generated baseline.
            if (table.packageId() != 0x01) {
                tartine.fw.AppResourceHost framework =
                        tartine.fw.AppResources.frameworkHost();
                if (framework != null) {
                    ResValue platform = framework.forNightMode(device.night())
                            .attribute(attrId, new int[] {styleId});
                    if (platform != null) {
                        return platform;
                    }
                }
            }
            return SystemStyles.get(styleId, attrId);
        }
        for (ResourceTable.MapValue map : bag.values()) {
            if (map.key() != attrId) {
                continue;
            }
            return materialize(map.dataType(), map.data(), map.string(), styleId);
        }
        long parent = bag.parent();
        return parent == 0 ? null : attributeIn((int) parent, attrId, depth + 1);
    }

    /** Turn a bag map value into a {@link ResValue}, following references. */
    private ResValue materialize(int type, int data, String text, int sourceId) {
        if (type == TYPE_REFERENCE) {
            if (data == 0) {
                // aapt2 encodes @null as TYPE_REFERENCE/0. Preserve it as a
                // selected TYPE_NULL value so it masks lower-precedence
                // styles instead of looking like an unresolved attribute.
                return new ResValue(TYPE_NULL, DATA_NULL_UNDEFINED, null, 0);
            }
            // A reference to a style/array bag has no simple value to
            // resolve: hand the reference back, naming the bag as its
            // source, so TypedArray.getResourceId can answer the style id
            // (Materials' text-appearance readers inflate it by id).
            if (table.bag(data & 0xFFFFFFFFL, device) != null) {
                return new ResValue(type, data, null, data);
            }
            return resolve(data, 0);
        }
        if (type == TYPE_ATTRIBUTE) {
            // ?attr indirection: the framework resolves it against the live
            // theme; hand back the raw attribute reference.
            return new ResValue(type, data, null, 0);
        }
        // Inline value (a color/dimension/boolean literal). AOSP leaves
        // TypedValue.resourceId at 0 for inline values; only a reference
        // names a resource, and resolve() already reports that target id.
        String resolved = type == TYPE_STRING && text == null ? table.string(data) : text;
        return new ResValue(type, data, resolved, 0);
    }

    @Override
    public List<ResValue> arrayValues(int resId) {
        if (resId <= 0) {
            return null;
        }
        ResourceTable.Bag bag = table.bag(resId & 0xFFFFFFFFL, device);
        if (bag == null) {
            return null;
        }
        List<ResourceTable.MapValue> maps = new ArrayList<>(bag.values());
        // Array items are keyed by their index; plurals by their quantity
        // constant. Sorting by key restores document order for arrays and
        // groups plurals predictably.
        maps.sort((left, right) -> Integer.compare(left.key(), right.key()));
        List<ResValue> values = new ArrayList<>(maps.size());
        for (ResourceTable.MapValue map : maps) {
            values.add(materialize(map.dataType(), map.data(), map.string(), resId));
        }
        return values;
    }

    @Override
    public XmlNode xml(int resId) {
        // Aliases (@color/x -> @color/y) resolve before the file lookup, the
        // same way value() follows references; otherwise an indirect XML
        // resource would look like a missing one.
        ResourceTable.ConfValue conf = null;
        int current = resId;
        for (int depth = 0; depth <= MAX_DEPTH && current > 0; depth++) {
            conf = table.value(current & 0xFFFFFFFFL, device);
            if (conf == null || conf.dataType() != TYPE_REFERENCE) {
                break;
            }
            current = conf.data();
            conf = null;
        }
        if (conf == null || conf.dataType() != TYPE_STRING) {
            return null;
        }
        String path = table.string(conf.data());
        if (path == null) {
            return null;
        }
        try {
            byte[] bytes = source.read(path);
            return bytes == null ? null : convert(BinaryXml.parse(bytes));
        } catch (IOException e) {
            return null;
        }
    }

    private static XmlNode convert(BinaryXml.Element element) {
        List<XmlNode.Attribute> attributes =
                new ArrayList<>(element.attributes.size());
        for (BinaryXml.Attribute attr : element.attributes) {
            attributes.add(new XmlNode.Attribute(attr.namespaceUri, attr.name,
                    attr.resourceId, attr.dataType, attr.data, attr.value));
        }
        List<XmlNode> children = new ArrayList<>(element.children.size());
        for (BinaryXml.Element child : element.children) {
            children.add(convert(child));
        }
        return new XmlNode(element.namespaceUri, element.name, attributes, children);
    }

    @Override
    public byte[] asset(String path) {
        if (path == null) {
            return null;
        }
        try {
            return source.read(path);
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public String[] assetList(String dir) {
        if (dir == null) {
            return null;
        }
        String prefix = dir.isEmpty() || dir.endsWith("/") ? dir : dir + "/";
        TreeSet<String> names = new TreeSet<>();
        for (String entry : source.entries()) {
            if (!entry.startsWith(prefix)) {
                continue;
            }
            String rest = entry.substring(prefix.length());
            int slash = rest.indexOf('/');
            if (slash >= 0) {
                rest = rest.substring(0, slash);
            }
            if (!rest.isEmpty()) {
                names.add(rest);
            }
        }
        return names.isEmpty() ? null : names.toArray(new String[0]);
    }

    @Override
    public String resourceName(int resId, int part) {
        switch (part) {
            case 0:
                return table.typeName(resId & 0xFFFFFFFFL) == null
                        ? null : table.packageName();
            case 1:
                return table.typeName(resId & 0xFFFFFFFFL);
            case 2:
                return table.entryName(resId & 0xFFFFFFFFL);
            default:
                return null;
        }
    }

    @Override
    public int identifier(String name, String type, String pkg) {
        if (name == null || type == null) {
            return 0;
        }
        if (pkg != null && !pkg.isEmpty() && !pkg.equals(table.packageName())) {
            return 0;
        }
        return (int) table.idFor(type, name);
    }
}
