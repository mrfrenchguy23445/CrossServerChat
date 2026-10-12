package dev.crossserverchat.common.text;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A case-insensitive {@code %placeholder%} replacer.
 */
public final class Placeholders {

    private static final Pattern TOKEN = Pattern.compile("%([a-zA-Z0-9_\\-]+)%");

    private final Map<String, String> values = new LinkedHashMap<>();

    private Placeholders() {
    }

    public static Placeholders create() {
        return new Placeholders();
    }

    public Placeholders set(String key, Object value) {
        values.put(key.toLowerCase(Locale.ROOT), value == null ? "" : value.toString());
        return this;
    }

    public Placeholders setAll(Map<String, String> other) {
        other.forEach(this::set);
        return this;
    }

    public boolean has(String key) {
        return values.containsKey(key.toLowerCase(Locale.ROOT));
    }

    public String get(String key) {
        return values.getOrDefault(key.toLowerCase(Locale.ROOT), "");
    }

    public String apply(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        Matcher matcher = TOKEN.matcher(input);
        StringBuilder sb = new StringBuilder(input.length() + 32);
        while (matcher.find()) {
            String replacement = values.get(matcher.group(1).toLowerCase(Locale.ROOT));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement == null ? matcher.group() : replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
