package tartine.fw;

import android.util.DisplayMetrics;
import android.util.TypedValue;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Generated AOSP framework bitmap inventory, packaged with the framework. */
public final class SystemBitmaps {

    private static final String ROOT = "tartine/framework-bitmaps/";
    private static final String INDEX = ROOT + "index.txt";
    private static final int DENSITY_NONE = 0xFFFF;
    private static final int MAX_ALIAS_DEPTH = 20;

    private SystemBitmaps() {
    }

    /** Best bitmap value for one framework id at the requested display density. */
    public static ResValue value(int id, int densityDpi) {
        return value(id, densityDpi, DisplayConfig.smallestScreenWidthDp(),
                DisplayConfig.screenWidthDp() > DisplayConfig.screenHeightDp(),
                Locale.getDefault().getLanguage());
    }

    /** Deterministic configuration seam for the generated variant selector. */
    static ResValue value(int id, int densityDpi, int smallestWidthDp,
            boolean landscape, String language) {
        int resolvedId = resolveAlias(id, 0);
        List<Entry> variants = CatalogHolder.CATALOG.byId.get(resolvedId);
        if (variants == null) {
            return null;
        }
        Entry best = best(variants, densityDpi, smallestWidthDp, landscape,
                language == null ? "" : language);
        return best == null ? null
                : new ResValue(TypedValue.TYPE_STRING, 0, ROOT + best.path,
                        resolvedId, best.density);
    }

    /** Opens an indexed packaged asset; unknown or non-catalog paths answer null. */
    public static InputStream open(String path) {
        if (path == null || !CatalogHolder.CATALOG.assets.contains(path)) {
            return null;
        }
        return SystemBitmaps.class.getResourceAsStream("/" + path);
    }

    /** One part of a catalog resource name, or null when the id is unknown. */
    public static String resourceName(int id, int part) {
        List<Entry> variants = CatalogHolder.CATALOG.byId.get(id);
        if (variants != null && !variants.isEmpty()) {
            return namePart(variants.get(0).type, variants.get(0).name, part);
        }
        Alias alias = CatalogHolder.CATALOG.aliases.get(id);
        return alias == null ? null : namePart(alias.type, alias.name, part);
    }

    /** Resolves an android drawable/mipmap name through the generated inventory. */
    public static int identifier(String name, String type, String pkg) {
        if (name == null || type == null || (pkg != null && !pkg.isEmpty()
                && !"android".equals(pkg))) {
            return 0;
        }
        Integer id = CatalogHolder.CATALOG.idsByName.get(type + "/" + name);
        return id == null ? 0 : id;
    }

    static int resourceCount() {
        return CatalogHolder.CATALOG.byId.size()
                + CatalogHolder.CATALOG.aliases.size();
    }

    static int assetCount() {
        return CatalogHolder.CATALOG.assets.size();
    }

    static Set<String> assetPaths() {
        return Set.copyOf(CatalogHolder.CATALOG.assets);
    }

    private static String namePart(String type, String name, int part) {
        switch (part) {
            case 0:
                return "android";
            case 1:
                return type;
            case 2:
                return name;
            default:
                return null;
        }
    }

    private static int resolveAlias(int id, int depth) {
        if (depth >= MAX_ALIAS_DEPTH) {
            return id;
        }
        Alias alias = CatalogHolder.CATALOG.aliases.get(id);
        return alias == null ? id : resolveAlias(alias.targetId, depth + 1);
    }

    /** Applies locale, smallest-width, orientation, then density precedence. */
    private static Entry best(List<Entry> variants, int densityDpi,
            int smallestWidthDp, boolean landscape, String language) {
        List<Entry> matches = new ArrayList<>(variants);
        boolean localized = false;
        for (Entry entry : matches) {
            if (!entry.language.isEmpty() && entry.language.equals(language)) {
                localized = true;
                break;
            }
        }
        final boolean useLocalized = localized;
        matches.removeIf(entry -> useLocalized
                ? !entry.language.equals(language) : !entry.language.isEmpty());

        int deviceSmallestWidth = Math.max(0, smallestWidthDp);
        matches.removeIf(entry -> entry.smallestWidth > deviceSmallestWidth);
        int bestSmallestWidth = 0;
        for (Entry entry : matches) {
            bestSmallestWidth = Math.max(bestSmallestWidth, entry.smallestWidth);
        }
        if (bestSmallestWidth > 0) {
            final int selectedWidth = bestSmallestWidth;
            matches.removeIf(entry -> entry.smallestWidth != selectedWidth);
        }

        if (!landscape) {
            matches.removeIf(entry -> entry.landscape);
        } else {
            boolean hasLandscape = false;
            for (Entry entry : matches) {
                hasLandscape |= entry.landscape;
            }
            if (hasLandscape) {
                matches.removeIf(entry -> !entry.landscape);
            }
        }

        if (matches.isEmpty()) {
            return null;
        }
        int target = densityDpi > 0 ? densityDpi : DisplayMetrics.DENSITY_DEFAULT;
        Entry best = matches.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (Entry candidate : matches) {
            int score = densityScore(candidate.density, target);
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    /** Same nearest-higher-then-lower density ranking as the APK table loader. */
    private static int densityScore(int sourceDensity, int targetDensity) {
        int density = sourceDensity == DENSITY_NONE ? 0 : sourceDensity;
        if (density == 0) {
            return 0;
        }
        if (density == targetDensity) {
            return 300;
        }
        if (density > targetDensity) {
            return 200 - Math.min(199, (density - targetDensity) / 8);
        }
        return 100 - Math.min(99, (targetDensity - density) / 8);
    }

    private record Entry(int id, String type, String name, int density,
            String language, int smallestWidth, boolean landscape, String path) {
    }

    private record Alias(int id, String type, String name, int targetId) {
    }

    private static final class Catalog {
        private final Map<Integer, List<Entry>> byId = new HashMap<>();
        private final Map<Integer, Alias> aliases = new HashMap<>();
        private final Map<String, Integer> idsByName = new HashMap<>();
        private final Set<String> assets = new HashSet<>();

        private Catalog() {
            load();
        }

        private void load() {
            InputStream input = SystemBitmaps.class.getResourceAsStream("/" + INDEX);
            if (input == null) {
                throw new ExceptionInInitializerError("missing framework bitmap index");
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split(" ");
                    if (fields.length == 5 && "alias".equals(fields[0])) {
                        addAlias(fields);
                    } else if (fields.length == 6) {
                        addEntry(fields);
                    } else {
                        throw new IOException("malformed framework bitmap index line");
                    }
                }
            } catch (IOException | NumberFormatException invalid) {
                throw new ExceptionInInitializerError(invalid);
            }
        }

        private void addAlias(String[] fields) {
            int id = Integer.parseUnsignedInt(fields[1], 16);
            Alias alias = new Alias(id, fields[2], fields[3],
                    Integer.parseUnsignedInt(fields[4], 16));
            aliases.put(id, alias);
            idsByName.putIfAbsent(alias.type + "/" + alias.name, id);
        }

        private void addEntry(String[] fields) throws IOException {
            int id = Integer.parseUnsignedInt(fields[0], 16);
            String language = "";
            int smallestWidth = 0;
            boolean landscape = false;
            for (String qualifier : fields[4].split("-")) {
                if (qualifier.equals("en")) {
                    language = "en";
                } else if (qualifier.equals("land")) {
                    landscape = true;
                } else if (qualifier.startsWith("sw") && qualifier.endsWith("dp")) {
                    smallestWidth = Integer.parseInt(
                            qualifier.substring(2, qualifier.length() - 2));
                } else if (!qualifier.equals("-") && !qualifier.endsWith("dpi")) {
                    throw new IOException("unsupported bitmap qualifier: " + qualifier);
                }
            }
            Entry entry = new Entry(id, fields[1], fields[2],
                    Integer.parseInt(fields[3]), language, smallestWidth,
                    landscape, fields[5]);
            byId.computeIfAbsent(id, key -> new ArrayList<>()).add(entry);
            idsByName.putIfAbsent(entry.type + "/" + entry.name, id);
            assets.add(ROOT + entry.path);
        }
    }

    /** Lazy, thread-safe publication without loading assets at framework startup. */
    private static final class CatalogHolder {
        private static final Catalog CATALOG = new Catalog();

        private CatalogHolder() {
        }
    }
}
