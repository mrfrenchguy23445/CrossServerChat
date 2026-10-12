package dev.crossserverchat.common.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Read-only, dotted-path view over a SnakeYAML node tree. Retains the raw node
 * so list values (such as {@code formats}) survive regardless of type.
 */
public final class YamlSection {

    private final Object raw;
    private final Map<String, Object> map;

    @SuppressWarnings("unchecked")
    public YamlSection(Object raw) {
        this.raw = raw;
        this.map = raw instanceof Map ? (Map<String, Object>) raw : new LinkedHashMap<>();
    }

    public static YamlSection empty() {
        return new YamlSection(new LinkedHashMap<>());
    }

    public Object rawObject() {
        return raw;
    }

    public Map<String, Object> raw() {
        return map;
    }

    /** Interpret this node as a list of sub-sections. */
    public List<YamlSection> list() {
        List<YamlSection> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object element : list) {
                out.add(new YamlSection(element));
            }
        }
        return out;
    }

    public boolean isList() {
        return raw instanceof List;
    }

    private Object get(String path) {
        Object current = map;
        for (String part : path.split("\\.")) {
            if (!(current instanceof Map<?, ?> nested)) {
                return null;
            }
            current = nested.get(part);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    public boolean has(String path) {
        return get(path) != null;
    }

    public YamlSection section(String path) {
        return new YamlSection(get(path));
    }

    public String string(String path, String fallback) {
        Object value = get(path);
        return value == null ? fallback : String.valueOf(value);
    }

    public int integer(String path, int fallback) {
        return (int) longValue(path, fallback);
    }

    public long longValue(String path, long fallback) {
        Object value = get(path);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public double decimal(String path, double fallback) {
        Object value = get(path);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.parseDouble(text.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public boolean bool(String path, boolean fallback) {
        Object value = get(path);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text.trim());
        }
        return fallback;
    }

    public List<String> stringList(String path) {
        Object value = get(path);
        List<String> out = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object element : list) {
                if (element != null) {
                    out.add(String.valueOf(element));
                }
            }
        } else if (value instanceof String text) {
            out.add(text);
        }
        return out;
    }

    public Set<String> keys() {
        return new LinkedHashSet<>(map.keySet());
    }

    public Set<String> keys(String path) {
        return section(path).keys();
    }
}
