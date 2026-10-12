package dev.crossserverchat.common.config;

import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import net.kyori.adventure.text.Component;

/**
 * Access to {@code messages.yml} with a {@code %plugin-prefix%} helper.
 */
public final class Messages {

    private final YamlSection root;

    public Messages(YamlSection root) {
        this.root = root;
    }

    public String prefix() {
        return root.string("plugin-prefix",
                "&8[<gradient:#00E5FF:#7B61FF><bold>CrossServerChat</bold></gradient>&8]");
    }

    public String raw(String key, String fallback) {
        return root.string(key, fallback);
    }

    public Component component(String key, String fallback, Placeholders placeholders) {
        placeholders.set("plugin-prefix", prefix());
        return Text.parse(placeholders.apply(raw(key, fallback)));
    }

    public Component component(String key, String fallback) {
        return component(key, fallback, Placeholders.create());
    }
}
