package dev.crossserverchat.bungee;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;

/**
 * Bridges Adventure {@link Component}s (used by the shared module) onto
 * BungeeCord's {@link BaseComponent} chat API.
 *
 * <p>BungeeCord does not ship Adventure, so the plugin shades its own copy.
 * The safest conversion is via a section-sign legacy string, which supports hex
 * colours on BungeeCord (including the {@code §x§r§r§g§g§b§b} form).</p>
 */
public final class BungeeText {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('\u00A7')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private BungeeText() {
    }

    @SuppressWarnings("deprecation")
    public static BaseComponent[] toBase(Component component) {
        if (component == null) {
            return new BaseComponent[]{new TextComponent("")};
        }
        String legacy = LEGACY.serialize(component);
        if (legacy.isEmpty()) {
            return new BaseComponent[]{new TextComponent("")};
        }
        return TextComponent.fromLegacyText(legacy);
    }

    public static BaseComponent toBaseSingle(Component component) {
        BaseComponent root = new TextComponent("");
        for (BaseComponent part : toBase(component)) {
            root.addExtra(part);
        }
        return root;
    }
}
