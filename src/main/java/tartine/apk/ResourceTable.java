package tartine.apk;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal binary reader for {@code resources.arsc} (the resource table).
 *
 * <p>Model follows androidfw/ResourceTypes.h: one table chunk, one global
 * string pool, then one package chunk per package id (0x7f for the app).
 * Every package lists its types ({@code mipmap}, {@code drawable}, ...) and
 * entry names in per-package string pools, followed by one
 * {@code ResTable_type} chunk per (type, configuration) pair holding the
 * entry values (file paths, inline colors, or references) — dense values
 * ({@code Res_value}) and complex bags ({@code ResTable_map_entry}, i.e.
 * styles, arrays and plurals). This gives manifest references like
 * {@code 0x7f080000} (package, type index, entry index) a name-based
 * {@code (@mipmap/ic_launcher)} and value-based view.
 *
 * <p>Configurations are reduced to the fields the desktop needs (density,
 * declared version) — locale etc. are ignored, same as aapt2's dump when read
 * with --settings.
 */
public final class ResourceTable {
    // Chunk types (androidfw/ResourceTypes.h).
    private static final int RES_TABLE_TYPE = 0x0002;
    private static final int RES_STRING_POOL_TYPE = 0x0001;
    private static final int RES_TABLE_PACKAGE_TYPE = 0x0200;
    private static final int RES_TABLE_TYPE_TYPE = 0x0201;

    private static final int UTF8_FLAG = 1 << 8;
    private static final int NO_ENTRY = -1;
    // ResTable_entry flag: entry carries multiple bag values, not one value.
    private static final int FLAG_COMPLEX = 0x0001;
    // ResTable_entry flag: key/dataType/data packed into one 8-byte entry.
    private static final int FLAG_COMPACT = 0x0008;
    // ResTable_type flags.
    private static final int FLAG_SPARSE = 0x0001;
    private static final int FLAG_OFFSET16 = 0x0002;
    // Res_value data type for string values (matches BinaryXml.TYPE_STRING).
    private static final int TYPE_STRING = 0x03;
    // ResTable_map_entry is ResTable_entry (8) + parent (4) + count (4).
    private static final int MAP_ENTRY_HEADER = 16;
    // ResTable_map is ResTable_ref (4) + Res_value (8).
    private static final int MAP_SIZE = 12;

    // ResTable_config density constants.
    static final int DENSITY_DEFAULT = 0;
    static final int DENSITY_NONE = 0xffff;

    private final List<String> globalStrings = new ArrayList<>();
    private final Map<Long, List<ConfValue>> byId = new LinkedHashMap<>();
    private final Map<String, List<ConfValue>> byName = new LinkedHashMap<>();
    private final Map<Long, List<Bag>> bagById = new LinkedHashMap<>();
    private final Map<String, List<Bag>> bagByName = new LinkedHashMap<>();
    private final Map<Long, String[]> namesById = new LinkedHashMap<>();
    private final Map<String, Long> idsByName = new LinkedHashMap<>();
    private String packageName = "";
    private int packageId = 0x7f;

    /**
     * One (type, entry) value under one configuration.
     *
     * @param type enclosing type name, e.g. {@code mipmap}
     * @param entry entry name from the package key pool, e.g. {@code ic_launcher}
     * @param density configuration density (0 = default/any)
     * @param sdkVersion declared version (0 = none)
     * @param dataType Res_value dataType (raw)
     * @param data data word (raw string-pool index for string values)
     * @param uiMode ResTable_config uiMode byte (0 = no night qualifier)
     */
    public record ConfValue(
            String type,
            String entry,
            int density,
            int sdkVersion,
            int dataType,
            int data,
            int uiMode) {
    }

    /**
     * One key/value pair inside a bag: a style attribute id and its value, or
     * an array/plural item index and its value.
     *
     * @param key attribute resource id, or array/plural item key
     * @param dataType Res_value dataType (raw)
     * @param data data word (raw)
     * @param string resolved text for string values, else {@code null}
     */
    public record MapValue(int key, int dataType, int data, String string) {
    }

    /**
     * One (type, entry) complex entry (style, array, plural) under one
     * configuration.
     *
     * @param density configuration density (0 = default/any)
     * @param sdkVersion declared version (0 = none)
     * @param parent parent style/theme resource id, or 0
     * @param values the bag's key/value pairs in table order
     * @param uiMode ResTable_config uiMode byte (0 = no night qualifier)
     */
    public record Bag(int density, int sdkVersion, long parent,
            List<MapValue> values, int uiMode) {

        /** Defensive copy keeps the resolved bag immutable. */
        public Bag {
            values = List.copyOf(values);
        }
    }

    /**
     * Device configuration the host resolves resources against.
     *
     * @param densityDpi display density (0 = any/preferred)
     * @param sdkVersion device API level
     * @param night whether the device is in night mode, for the
     *        {@code -night} resource qualifier
     */
    public record DeviceConfig(int densityDpi, int sdkVersion, boolean night) {

        /** Day-mode convenience overload for callers without a theme. */
        public DeviceConfig(int densityDpi, int sdkVersion) {
            this(densityDpi, sdkVersion, false);
        }

        /** A permissive default: any density, oldest platform. */
        public static DeviceConfig any() {
            return new DeviceConfig(0, 0);
        }
    }

    private ResourceTable() {
    }

    /** Parses a resources.arsc table into its global string pool and value maps. */
    public static ResourceTable parse(byte[] data) throws IOException {
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        final ResourceTable table = new ResourceTable();
        final int rootStart = buf.position();
        if (buf.remaining() < 12) {
            throw new IOException("too short for resources.arsc");
        }
        int chunkType = u16(buf);
        u16(buf); // header size
        int chunkSize = size(buf);
        if (chunkType != RES_TABLE_TYPE || chunkSize > buf.remaining() + 12) {
            throw new IOException("not a resource table chunk");
        }
        size(buf); // packageCount, informational (dynamic tables may lie)
        int tableEnd = rootStart + chunkSize;
        buf.position(rootStart + Math.max(12, buf.position() - rootStart));
        while (buf.position() < tableEnd - 8) {
            int start = buf.position();
            int type = u16(buf);
            u16(buf); // header size
            int bodySize = size(buf);
            if (bodySize <= 8) {
                break;
            }
            int end = start + bodySize;
            if (type == RES_STRING_POOL_TYPE) {
                table.globalStrings.addAll(readStringPool(data, buf, start, end));
            } else if (type == RES_TABLE_PACKAGE_TYPE) {
                table.readPackage(data, buf, start, end);
            }
            buf.position(end);
        }
        return table;
    }

    private void readPackage(byte[] data, ByteBuffer buf, int start, int end)
            throws IOException {
        if (buf.remaining() < 12) {
            throw new IOException("truncated package header");
        }
        final int id = buf.getInt();
        byte[] nameBytes = new byte[256];
        buf.get(nameBytes);
        int typeStringsOff = buf.getInt();
        buf.getInt(); // lastPublicType, informational
        int keyStringsOff = buf.getInt();
        buf.getInt(); // lastPublicKey, informational
        if (typeStringsOff >= end - start || keyStringsOff >= end - start) {
            throw new IOException("bad package string pool offsets");
        }
        packageId = id;
        packageName = utf16Ascii(nameBytes);
        int headerSize = u16(data, start + 2);
        if (headerSize <= 0 || start + headerSize > end) {
            throw new IOException("bad package header size");
        }
        // The pools live inside the package chunk; walk the body by chunk.
        buf.position(start + headerSize);
        while (buf.position() < end - 8) {
            int chunkStart = buf.position();
            int type = u16(buf);
            u16(buf); // header size
            int size = size(buf);
            if (size <= 8 || chunkStart + size > end) {
                break;
            }
            int chunkEnd = chunkStart + size;
            if (type == RES_STRING_POOL_TYPE) {
                if (chunkStart == start + typeStringsOff) {
                    typeNames = readStringPool(data, buf, chunkStart, chunkEnd);
                } else if (chunkStart == start + keyStringsOff) {
                    keyNames = readStringPool(data, buf, chunkStart, chunkEnd);
                }
                // Any other pool (extra sources) is skipped.
            } else if (type == RES_TABLE_TYPE_TYPE) {
                readType(data, buf, chunkStart, chunkEnd, id);
            }
            buf.position(chunkEnd);
        }
    }

    private List<String> typeNames = List.of();
    private List<String> keyNames = List.of();

    private void readType(byte[] data, ByteBuffer buf, int start, int end, int packageId)
            throws IOException {
        if (buf.remaining() < 20) {
            throw new IOException("truncated type chunk");
        }
        final int typeId = buf.get() & 0xFF;
        // ResTable_type: uint8 id, uint8 flags, uint16 reserved. The flags
        // byte is NOT the reserved word aapt zeroes after it.
        final int flags = buf.get() & 0xFF;
        buf.getShort(); // reserved, always 0
        int entryCount = buf.getInt();
        final int entriesStart = buf.getInt();
        int configSize = buf.getInt();
        if (configSize < 8 || 20 + configSize > end - start) {
            throw new IOException("bad config size");
        }
        // ResTable_config fields we model: density (offset 14), sdkVersion
        // (offset 24) and uiMode (offset 29, carrying the night bit), each
        // only when the config actually carries it.
        int configStart = start + 20;
        final int density = configSize >= 16 ? u16(data, configStart + 14) : DENSITY_DEFAULT;
        final int sdkVersion = configSize >= 28 ? u16(data, configStart + 24) : 0;
        final int uiMode = configSize >= 32 ? data[configStart + 29] & 0xFF : 0;
        int offsetsStart = start + 20 + configSize;
        int[] indexes = new int[entryCount];
        int[] offsets = new int[entryCount];
        buf.position(offsetsStart);
        if ((flags & FLAG_SPARSE) != 0) {
            // ResTable_sparseTypeEntry (4 bytes each): uint16 entry index,
            // then uint16 offset from entriesStart divided by 4. Only the
            // entries present in this configuration are listed.
            for (int i = 0; i < entryCount; i++) {
                indexes[i] = u16(buf);
                offsets[i] = u16(buf) << 2;
            }
        } else if ((flags & FLAG_OFFSET16) != 0) {
            for (int i = 0; i < entryCount; i++) {
                int packed = u16(buf);
                indexes[i] = i;
                offsets[i] = packed == 0xFFFF ? NO_ENTRY : packed << 2;
            }
        } else {
            for (int i = 0; i < entryCount; i++) {
                int offset = buf.getInt();
                indexes[i] = i;
                offsets[i] = offset == 0xFFFFFFFF ? NO_ENTRY : offset;
            }
        }
        if (typeId <= 0 || typeId - 1 >= typeNames.size()) {
            return; // unnamed/extra type: nothing addressable
        }
        String typeName = typeNames.get(typeId - 1);
        for (int i = 0; i < entryCount; i++) {
            final int entryIndex = indexes[i];
            if (offsets[i] == NO_ENTRY) {
                continue;
            }
            int entryStart = start + entriesStart + offsets[i];
            if (entryStart + 8 > end) {
                throw new IOException("entry overruns type chunk");
            }
            int entrySize = u16(data, entryStart);
            int entryFlags = u16(data, entryStart + 2);
            // FLAG_COMPACT packs key/dataType/data into the same 8 bytes:
            // the first uint16 is the key index, not a header size, and the
            // flags' high byte is the Res_value dataType.
            boolean compact = (entryFlags & FLAG_COMPACT) != 0;
            int key = compact ? entrySize : (int) u32(data, entryStart + 4);
            if ((!compact && entrySize < 8) || key < 0 || key >= keyNames.size()) {
                throw new IOException("bad entry header: type=" + typeName
                        + " id=" + typeId + " entry=" + entryIndex
                        + " start=" + entryStart + " size=" + entrySize
                        + " flags=0x" + Integer.toHexString(entryFlags)
                        + " key=" + key + " keys=" + keyNames.size()
                        + " typeFlags=0x" + Integer.toHexString(flags)
                        + " entriesStart=" + entriesStart
                        + " chunk=[" + start + "," + end + ")");
            }
            String entryName = keyNames.get(key);
            long packedId = ((long) (packageId & 0xFF) << 24)
                    | ((long) typeId << 16) | entryIndex;
            registerName(packedId, typeName, entryName);
            if (compact) {
                ConfValue value = new ConfValue(typeName, entryName,
                        normalizeDensity(density), sdkVersion,
                        (entryFlags >>> 8) & 0xFF, (int) u32(data, entryStart + 4),
                        uiMode);
                byId.computeIfAbsent(packedId, k -> new ArrayList<>()).add(value);
                byName.computeIfAbsent(typeName + "/" + entryName, k -> new ArrayList<>())
                        .add(value);
                continue;
            }
            if ((entryFlags & FLAG_COMPLEX) != 0) {
                readBag(data, entryStart, entrySize, end, typeName, entryName,
                        packedId, density, sdkVersion, uiMode);
                continue;
            }
            // Res_value follows the entry header.
            int valuePos = entryStart + entrySize;
            if (valuePos + 8 > end) {
                throw new IOException("value overruns type chunk");
            }
            int dataType = data[valuePos + 3] & 0xFF;
            int valueData = (int) u32(data, valuePos + 4);
            ConfValue value = new ConfValue(typeName, entryName,
                    normalizeDensity(density), sdkVersion, dataType, valueData,
                    uiMode);
            byId.computeIfAbsent(packedId, k -> new ArrayList<>()).add(value);
            byName.computeIfAbsent(typeName + "/" + entryName, k -> new ArrayList<>())
                    .add(value);
        }
    }

    private void readBag(byte[] data, int entryStart, int entrySize, int end,
            String typeName, String entryName, long packedId, int density,
            int sdkVersion, int uiMode) throws IOException {
        if (entrySize < MAP_ENTRY_HEADER) {
            throw new IOException("bad bag header");
        }
        long parent = u32(data, entryStart + 8);
        int count = (int) u32(data, entryStart + 12);
        List<MapValue> values = new ArrayList<>(Math.max(0, count));
        int mapPos = entryStart + entrySize;
        for (int i = 0; i < count; i++) {
            if (mapPos + MAP_SIZE > end) {
                throw new IOException("bag overruns type chunk");
            }
            int name = (int) u32(data, mapPos);
            int dataType = data[mapPos + 7] & 0xFF;
            int valueData = (int) u32(data, mapPos + 8);
            String text = dataType == TYPE_STRING ? string(valueData) : null;
            values.add(new MapValue(name, dataType, valueData, text));
            mapPos += MAP_SIZE;
        }
        Bag bag = new Bag(normalizeDensity(density), sdkVersion, parent,
                values, uiMode);
        bagById.computeIfAbsent(packedId, k -> new ArrayList<>()).add(bag);
        bagByName.computeIfAbsent(typeName + "/" + entryName, k -> new ArrayList<>())
                .add(bag);
    }

    private void registerName(long packedId, String typeName, String entryName) {
        namesById.putIfAbsent(packedId, new String[] {typeName, entryName});
        idsByName.putIfAbsent(typeName + "/" + entryName, packedId);
    }

    private static int normalizeDensity(int density) {
        return density == DENSITY_NONE || density <= 0 ? DENSITY_DEFAULT : density;
    }

    /** Values for a packed resource id ({@code 0xpptteeee}), any config. */
    public List<ConfValue> byId(long packedId) {
        List<ConfValue> values = byId.get(packedId);
        return values == null ? List.of() : values;
    }

    /** Values for a type/entry name pair, e.g. {@code byName("mipmap", "ic_launcher")}. */
    public List<ConfValue> byName(String type, String entry) {
        List<ConfValue> values = byName.get(type + "/" + entry);
        return values == null ? List.of() : values;
    }

    /** Value for a string resource reference like {@code @mipmap/ic_launcher}. */
    public List<ConfValue> byName(String ref) {
        if (ref == null || ref.length() < 3 || ref.charAt(0) != '@') {
            return List.of();
        }
        int slash = ref.indexOf('/');
        if (slash <= 0 || slash >= ref.length() - 1) {
            return List.of();
        }
        String type = ref.substring(1, slash);
        String entry = ref.substring(slash + 1);
        if (type.equals("android")) {
            return List.of(); // system resources are not visible to apps
        }
        return byName(type, entry);
    }

    /** The bag (style/array/plural) variants for a packed id, any config. */
    public List<Bag> bags(long packedId) {
        List<Bag> bags = bagById.get(packedId);
        return bags == null ? List.of() : bags;
    }

    /** The bag variants for a type/entry name pair, any config. */
    public List<Bag> bags(String type, String entry) {
        List<Bag> bags = bagByName.get(type + "/" + entry);
        return bags == null ? List.of() : bags;
    }

    /** Best-matching value for an id under {@code device}, or {@code null}. */
    public ConfValue value(long packedId, DeviceConfig device) {
        return best(byId(packedId), device, ConfValue::density,
                ConfValue::sdkVersion, ConfValue::uiMode);
    }

    /** Best-matching bag for an id under {@code device}, or {@code null}. */
    public Bag bag(long packedId, DeviceConfig device) {
        return best(bags(packedId), device, Bag::density, Bag::sdkVersion,
                Bag::uiMode);
    }

    /** Best-matching bag for a name pair under {@code device}, or {@code null}. */
    public Bag bag(String type, String entry, DeviceConfig device) {
        return best(bags(type, entry), device, Bag::density, Bag::sdkVersion,
                Bag::uiMode);
    }

    /** Enclosing type name for a packed id, or {@code null} when unknown. */
    public String typeName(long packedId) {
        String[] name = namesById.get(packedId);
        return name == null ? null : name[0];
    }

    /** Entry name for a packed id, or {@code null} when unknown. */
    public String entryName(long packedId) {
        String[] name = namesById.get(packedId);
        return name == null ? null : name[1];
    }

    /** Every packed id declared in the table, in declaration order. */
    public List<Long> ids() {
        return List.copyOf(byId.keySet());
    }

    /** Packed id for a type/entry name pair, or 0 when unknown. */
    public long idFor(String type, String entry) {
        Long id = idsByName.get(type + "/" + entry);
        return id == null ? 0 : id;
    }

    /** Global string pool entry (file paths and names). */
    public String string(int index) {
        if (index < 0 || index >= globalStrings.size()) {
            return null;
        }
        return globalStrings.get(index);
    }

    public String packageName() {
        return packageName;
    }

    /** Package id this table's package chunk declares (0x7f for an app). */
    public int packageId() {
        return packageId;
    }

    // ---- configuration matching -----------------------------------------

    private interface ToInt<T> {
        int apply(T value);
    }

    /** Highest-scoring candidate under {@code device}, or {@code null}. */
    private static <T> T best(List<T> candidates, DeviceConfig device,
            ToInt<T> densityOf, ToInt<T> sdkOf, ToInt<T> uiModeOf) {
        T winner = null;
        int bestScore = -1;
        for (T candidate : candidates) {
            int score = configScore(densityOf.apply(candidate),
                    sdkOf.apply(candidate), uiModeOf.apply(candidate), device);
            if (score >= 0 && score > bestScore) {
                bestScore = score;
                winner = candidate;
            }
        }
        return winner;
    }

    /**
     * Match rank for one config against the device: higher wins, {@code -1}
     * rejects (config requires a newer platform, a density the device is not
     * meant to serve, or the opposite night mode). Density prefers an exact
     * bucket, then the nearest higher bucket (downscale), then the nearest
     * lower one; the declared version breaks ties toward the newest config
     * the device supports, and a night-qualified value beats the default in
     * night mode.
     */
    private static int configScore(int density, int sdkVersion, int uiMode,
            DeviceConfig device) {
        if (sdkVersion > device.sdkVersion()) {
            return -1;
        }
        // Configuration.UI_MODE_NIGHT_YES / _NO live in uiMode bits 4-5.
        int nightQualifier = uiMode & 0x30;
        if (nightQualifier == 0x20 && !device.night()
                || nightQualifier == 0x10 && device.night()) {
            return -1;
        }
        int nightScore = nightQualifier == 0x20 && device.night() ? 500 : 0;
        int densityScore;
        if (density == DENSITY_DEFAULT || device.densityDpi() == 0) {
            densityScore = 0;
        } else if (density == device.densityDpi()) {
            densityScore = 300;
        } else if (density > device.densityDpi()) {
            densityScore = 200 - Math.min(199, (density - device.densityDpi()) / 8);
        } else {
            densityScore = 100 - Math.min(99, (device.densityDpi() - density) / 8);
        }
        return densityScore * 1000 + Math.min(sdkVersion, 999) + nightScore;
    }

    // ---- chunk readers shared with BinaryXml ----------------------------

    private static List<String> readStringPool(byte[] data, ByteBuffer buf,
            int chunkStart, int chunkEnd) throws IOException {
        int stringCount = buf.getInt();
        buf.getInt(); // styleCount
        int flags = buf.getInt();
        int stringsStart = buf.getInt();
        buf.getInt(); // stylesStart
        boolean utf8 = (flags & UTF8_FLAG) != 0;
        int[] offsets = new int[stringCount];
        for (int i = 0; i < stringCount; i++) {
            offsets[i] = buf.getInt();
        }
        int dataStart = chunkStart + stringsStart;
        List<String> pool = new ArrayList<>(Math.max(0, stringCount));
        for (int i = 0; i < stringCount; i++) {
            int pos = dataStart + offsets[i];
            pool.add(pos > 0 && pos < chunkEnd
                    ? readString(data, pos, utf8) : "");
        }
        return pool;
    }

    private static String readString(byte[] data, int pos, boolean utf8)
            throws IOException {
        if (utf8) {
            // UTF-8 pools carry two varint lengths: character count first,
            // then encoded byte count; the text follows the second.
            int[] cursor = new int[1];
            int charLen = readLength8(data, pos, cursor);
            if (charLen < 0) {
                throw new IOException("bad utf8 string header");
            }
            int byteLen = readLength8(data, cursor[0], cursor);
            if (byteLen < 0 || cursor[0] + byteLen > data.length) {
                throw new IOException("utf8 string overruns pool data");
            }
            // AOSP UTF-8 string pools encode surrogate pairs as two 3-byte
            // sequences (CESU-8/modified UTF-8); Java's UTF_8 decoder rejects
            // those halves as malformed, so decode them explicitly.
            return BinaryXml.decodeMutF8(data, cursor[0], byteLen);
        }
        int len = u16(data, pos);
        pos += 2;
        if ((len & 0x8000) != 0) {
            len = ((len & 0x7FFF) << 16) | u16(data, pos);
            pos += 2;
        }
        if (pos + len * 2 > data.length) {
            throw new IOException("string overruns pool data");
        }
        char[] chars = new char[len];
        for (int i = 0; i < len; i++) {
            chars[i] = (char) u16(data, pos + i * 2);
        }
        return new String(chars);
    }

    private static int readLength8(byte[] data, int pos, int[] cursor)
            throws IOException {
        if (pos >= data.length) {
            throw new IOException("string overruns pool data");
        }
        int first = data[pos] & 0xFF;
        if ((first & 0x80) == 0) {
            cursor[0] = pos + 1;
            return first;
        }
        if (pos + 1 >= data.length) {
            throw new IOException("string overruns pool data");
        }
        cursor[0] = pos + 2;
        return ((first & 0x7F) << 8) | (data[pos + 1] & 0xFF);
    }

    private static int u16(ByteBuffer buf) throws IOException {
        if (buf.remaining() < 2) {
            throw new IOException("truncated");
        }
        return buf.getShort() & 0xFFFF;
    }

    private static int u16(byte[] data, int pos) {
        if (pos < 0 || pos + 1 >= data.length) {
            return 0;
        }
        return ((data[pos + 1] & 0xFF) << 8) | (data[pos] & 0xFF);
    }

    private static long u32(byte[] data, int pos) {
        if (pos < 0 || pos + 3 >= data.length) {
            return 0;
        }
        return ((long) (data[pos + 3] & 0xFF) << 24)
                | ((long) (data[pos + 2] & 0xFF) << 16)
                | ((long) (data[pos + 1] & 0xFF) << 8)
                | (data[pos] & 0xFF);
    }

    private static int size(ByteBuffer buf) throws IOException {
        if (buf.remaining() < 4) {
            throw new IOException("truncated");
        }
        int value = buf.getInt();
        if (value < 0) {
            throw new IOException("bad size or offset");
        }
        return value;
    }

    private static String utf16Ascii(byte[] bytes) {
        // ResTable_package.name is UTF-16LE, padded; take while printable.
        StringBuilder out = new StringBuilder();
        for (int pos = 0; pos + 1 < bytes.length && bytes[pos + 1] == 0; pos += 2) {
            int c = bytes[pos] & 0xFF;
            if (c == 0) {
                break;
            }
            if (c >= 0x20 && c < 0x7F) {
                out.append((char) c);
            } else {
                return out.toString();
            }
        }
        return out.toString();
    }
}
