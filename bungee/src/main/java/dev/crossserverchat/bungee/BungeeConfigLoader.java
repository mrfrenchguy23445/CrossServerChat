package dev.crossserverchat.bungee;

import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.Messages;
import dev.crossserverchat.common.config.YamlSection;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import net.md_5.bungee.api.plugin.Plugin;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads {@code config.yml} and {@code messages.yml}, copying bundled defaults
 * on first run.
 */
public final class BungeeConfigLoader {

    private BungeeConfigLoader() {
    }

    public static Config loadConfig(Plugin plugin) {
        return Config.load(new YamlSection(read(plugin, "config.yml")));
    }

    public static Messages loadMessages(Plugin plugin) {
        return new Messages(new YamlSection(read(plugin, "messages.yml")));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(Plugin plugin, String name) {
        Path file = plugin.getDataFolder().toPath().resolve(name);
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                try (InputStream in = plugin.getResourceAsStream(name)) {
                    if (in != null) {
                        Files.copy(in, file);
                    }
                }
            }
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    Object loaded = new Yaml().load(reader);
                    if (loaded instanceof Map<?, ?> map) {
                        return (Map<String, Object>) map;
                    }
                }
            }
        } catch (IOException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not read " + name, ex);
        }
        return new LinkedHashMap<>();
    }
}
