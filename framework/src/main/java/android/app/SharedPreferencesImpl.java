package android.app;

import android.content.SharedPreferences;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import tartine.fw.AppFiles;

/**
 * AOSP {@code SharedPreferencesImpl}: one value map per preference file,
 * {@code edit()} staging, listener notification on commit, and the
 * platform's {@code shared_prefs/<name>.xml} on-disk format so a real app's
 * preferences survive a relaunch. The host supplies the package data
 * directory through {@link AppFiles}; without it the map is memory-only.
 */
public final class SharedPreferencesImpl implements SharedPreferences {

    private static final Logger log =
            Logger.getLogger(SharedPreferencesImpl.class.getName());
    private static final Map<String, SharedPreferencesImpl> CACHE =
            new HashMap<>();
    /** Editor marker for {@code remove(key)}; null is a stored null value. */
    private static final Object REMOVED = new Object();

    private final String name;
    private final Map<String, Object> values = new LinkedHashMap<>();
    private final List<OnSharedPreferenceChangeListener> listeners =
            new ArrayList<>();
    private boolean loaded;

    private SharedPreferencesImpl(String prefName) {
        this.name = prefName;
    }

    /** Per-process preference instance (AOSP ContextImpl's cache). */
    public static synchronized SharedPreferencesImpl get(String prefName) {
        return CACHE.computeIfAbsent(prefName, SharedPreferencesImpl::new);
    }

    /** Test seam: forget every cached instance (never touches disk). */
    public static synchronized void resetCache() {
        CACHE.clear();
    }

    @Override
    public synchronized Map<String, ?> getAll() {
        awaitLoaded();
        return new HashMap<>(values);
    }

    @Override
    public synchronized String getString(String key, String defValue) {
        awaitLoaded();
        String value = (String) values.get(key);
        return value != null ? value : defValue;
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized Set<String> getStringSet(String key,
            Set<String> defValues) {
        awaitLoaded();
        Set<String> value = (Set<String>) values.get(key);
        return value != null ? value : defValues;
    }

    @Override
    public synchronized int getInt(String key, int defValue) {
        awaitLoaded();
        Integer value = (Integer) values.get(key);
        return value != null ? value : defValue;
    }

    @Override
    public synchronized long getLong(String key, long defValue) {
        awaitLoaded();
        Long value = (Long) values.get(key);
        return value != null ? value : defValue;
    }

    @Override
    public synchronized float getFloat(String key, float defValue) {
        awaitLoaded();
        Float value = (Float) values.get(key);
        return value != null ? value : defValue;
    }

    @Override
    public synchronized boolean getBoolean(String key, boolean defValue) {
        awaitLoaded();
        Boolean value = (Boolean) values.get(key);
        return value != null ? value : defValue;
    }

    @Override
    public synchronized boolean contains(String key) {
        awaitLoaded();
        return values.containsKey(key);
    }

    @Override
    public Editor edit() {
        return new EditorImpl();
    }

    @Override
    public synchronized void registerOnSharedPreferenceChangeListener(
            OnSharedPreferenceChangeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    @Override
    public synchronized void unregisterOnSharedPreferenceChangeListener(
            OnSharedPreferenceChangeListener listener) {
        listeners.remove(listener);
    }

    private void awaitLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = file();
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        try (InputStream in = Files.newInputStream(file)) {
            readXml(in);
        } catch (Exception e) {
            log.warning("Tartine: shared preferences " + name
                    + " unreadable, starting empty: " + e);
        }
    }

    private Path file() {
        Path dir = AppFiles.dataDir();
        return dir == null ? null
                : dir.resolve("shared_prefs").resolve(name + ".xml");
    }

    /** Commits staged edits to memory, notifies listeners, writes the file. */
    private boolean commit(EditorImpl editor) {
        List<String> changed = new ArrayList<>();
        synchronized (this) {
            awaitLoaded();
            if (editor.clearRequested) {
                changed.addAll(values.keySet());
                values.clear();
            }
            for (Map.Entry<String, Object> entry : editor.modified.entrySet()) {
                String key = entry.getKey();
                Object next = entry.getValue();
                Object previous = values.get(key);
                if (next == REMOVED) {
                    if (values.containsKey(key)) {
                        values.remove(key);
                        changed.add(key);
                    }
                } else if (!Objects.equals(previous, next)
                        || !values.containsKey(key)) {
                    values.put(key, next);
                    changed.add(key);
                }
            }
            if (changed.isEmpty() && !editor.clearRequested) {
                return true; // nothing to persist
            }
        }
        for (String key : changed) {
            for (OnSharedPreferenceChangeListener listener
                    : new ArrayList<>(listeners)) {
                listener.onSharedPreferenceChanged(this, key);
            }
        }
        return persist();
    }

    private boolean persist() {
        Path file = file();
        if (file == null) {
            return true; // unconfigured host: memory-only preferences
        }
        try {
            Path parent = file.getParent();
            Files.createDirectories(parent);
            Path temp = Files.createTempFile(parent, "prefs-", ".tmp");
            try (OutputStream out = Files.newOutputStream(temp)) {
                writeXml(out);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            log.warning("Tartine: shared preferences " + name
                    + " write failed: " + e);
            return false;
        }
    }

    /** AOSP XmlUtils.writeMapXml shape. */
    private void writeXml(OutputStream out) throws IOException {
        Map<String, Object> snapshot;
        synchronized (this) {
            snapshot = new LinkedHashMap<>(values);
        }
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n");
        xml.append("<map>\n");
        for (Map.Entry<String, Object> entry : snapshot.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value == null) {
                xml.append("    <null name=\"").append(escape(key))
                        .append("\" />\n");
            } else if (value instanceof String) {
                xml.append("    <string name=\"").append(escape(key))
                        .append("\">").append(escape((String) value))
                        .append("</string>\n");
            } else if (value instanceof Set) {
                xml.append("    <set name=\"").append(escape(key))
                        .append("\">\n");
                for (Object item : (Set<?>) value) {
                    xml.append("        <string>")
                            .append(escape(String.valueOf(item)))
                            .append("</string>\n");
                }
                xml.append("    </set>\n");
            } else {
                String tag = value instanceof Integer ? "int"
                        : value instanceof Long ? "long"
                        : value instanceof Float ? "float"
                        : value instanceof Boolean ? "boolean" : null;
                if (tag == null) {
                    continue; // AOSP only persists the five scalar kinds
                }
                xml.append("    <").append(tag).append(" name=\"")
                        .append(escape(key)).append("\" value=\"")
                        .append(escape(String.valueOf(value)))
                        .append("\" />\n");
            }
        }
        xml.append("</map>\n");
        out.write(xml.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void readXml(InputStream in) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(
                "http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(in);
        Element root = doc.getDocumentElement();
        if (root == null || !"map".equals(root.getTagName())) {
            return;
        }
        NodeList children = root.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element element)) {
                continue;
            }
            String key = element.getAttribute("name");
            switch (element.getTagName()) {
                case "string" -> values.put(key, element.getTextContent());
                case "int" -> values.put(key,
                        Integer.parseInt(element.getAttribute("value")));
                case "long" -> values.put(key,
                        Long.parseLong(element.getAttribute("value")));
                case "float" -> values.put(key,
                        Float.parseFloat(element.getAttribute("value")));
                case "boolean" -> values.put(key,
                        Boolean.parseBoolean(element.getAttribute("value")));
                case "null" -> values.put(key, null);
                case "set" -> values.put(key, readStringSet(element));
                default -> {
                    // Unknown AOSP kinds are ignored, like a newer platform.
                }
            }
        }
    }

    private Set<String> readStringSet(Element setElement) {
        Set<String> result = new HashSet<>();
        NodeList children = setElement.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element element
                    && "string".equals(element.getTagName())) {
                result.add(element.getTextContent());
            }
        }
        return result;
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /** AOSP EditorImpl: stage, then commit to memory and disk. */
    private final class EditorImpl implements Editor {
        private final Map<String, Object> modified = new HashMap<>();
        private boolean clearRequested;

        @Override
        public Editor putString(String key, String value) {
            modified.put(key, value);
            return this;
        }

        @Override
        public Editor putStringSet(String key, Set<String> newValues) {
            modified.put(key, newValues == null ? null
                    : new HashSet<>(newValues));
            return this;
        }

        @Override
        public Editor putInt(String key, int value) {
            modified.put(key, value);
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            modified.put(key, value);
            return this;
        }

        @Override
        public Editor putFloat(String key, float value) {
            modified.put(key, value);
            return this;
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            modified.put(key, value);
            return this;
        }

        @Override
        public Editor remove(String key) {
            modified.put(key, REMOVED);
            return this;
        }

        @Override
        public Editor clear() {
            clearRequested = true;
            return this;
        }

        @Override
        public void apply() {
            SharedPreferencesImpl.this.commit(this);
        }

        @Override
        public boolean commit() {
            return SharedPreferencesImpl.this.commit(this);
        }
    }
}
