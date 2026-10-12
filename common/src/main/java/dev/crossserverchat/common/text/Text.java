package dev.crossserverchat.common.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Text parsing helper that accepts <b>both</b> MiniMessage tags
 * ({@code <red>}, {@code <#ff0000>}, {@code <gradient:...>}) and legacy
 * Bukkit colour codes ({@code &c}, {@code &#ff0000}, {@code &x&f&f&0&0&0&0}).
 */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Pattern AMP_HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern BUKKIT_HEX = Pattern.compile("&x(&[0-9a-fA-F]){6}");

    private Text() {
    }

    public static Component parse(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return MINI.deserialize(toMiniMessage(input));
    }

    public static Component parse(String input, TagResolver... resolvers) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return MINI.deserialize(toMiniMessage(input), resolvers);
    }

    public static String plain(Component component) {
        return component == null ? "" : PLAIN.serialize(component);
    }

    public static String mini(Component component) {
        return component == null ? "" : MINI.serialize(component);
    }

    /**
     * Escape untrusted input so it cannot inject MiniMessage tags.
     *
     * @param input             raw player input
     * @param allowLegacyColors whether {@code &}-codes typed by the player are honoured
     */
    public static String escape(String input, boolean allowLegacyColors) {
        if (input == null) {
            return "";
        }
        String escaped = allowLegacyColors ? input : input.replace("&", "&&");
        return MINI.escapeTags(escaped);
    }

    /**
     * Escape untrusted input for both MiniMessage tags and legacy {@code &}-codes.
     *
     * @param allowLegacyColors whether {@code &}-codes typed by the player are honoured
     * @param allowMiniMessage  whether MiniMessage tags typed by the player are honoured
     */
    public static String escape(String input, boolean allowLegacyColors, boolean allowMiniMessage) {
        if (input == null) {
            return "";
        }
        String escaped = allowLegacyColors ? input : input.replace("&", "&&");
        return allowMiniMessage ? escaped : MINI.escapeTags(escaped);
    }

    /** Convert legacy colour codes (and {@code §}) to MiniMessage tags in-place. */
    public static String toMiniMessage(String input) {
        String s = input.replace('\u00A7', '&');
        // Protect escaped ampersands (&&, produced by {@link #escape}) so the hex
        // converters below cannot "see" inside them and inject a colour.
        s = s.replace("&&", "\u0000");

        Matcher ampHex = AMP_HEX.matcher(s);
        StringBuilder sb = new StringBuilder(s.length() + 16);
        while (ampHex.find()) {
            ampHex.appendReplacement(sb, Matcher.quoteReplacement("<#" + ampHex.group(1).toLowerCase() + ">"));
        }
        ampHex.appendTail(sb);
        s = sb.toString();

        Matcher bukkitHex = BUKKIT_HEX.matcher(s);
        sb = new StringBuilder(s.length() + 16);
        while (bukkitHex.find()) {
            String digits = bukkitHex.group().replace("&x", "").replace("&", "");
            bukkitHex.appendReplacement(sb, Matcher.quoteReplacement("<#" + digits.toLowerCase() + ">"));
        }
        bukkitHex.appendTail(sb);
        s = sb.toString();

        StringBuilder out = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '&' || i + 1 >= s.length()) {
                out.append(c);
                continue;
            }
            char n = s.charAt(i + 1);
            if (n == '&') {
                out.append('&');
                i++;
                continue;
            }
            String tag = legacyTag(n);
            if (tag != null) {
                out.append(tag);
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString().replace('\u0000', '&');
    }

    private static String legacyTag(char code) {
        return switch (Character.toLowerCase(code)) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            case 'r' -> "<reset>";
            default -> null;
        };
    }
}
