package dev.crossserverchat.velocity;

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
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads {@code config.yml} and {@code messages.yml} for Velocity, copying the
 * bundled defaults on first run.
 */
public final class VelocityConfigLoader {

    private VelocityConfigLoader() {
    }

    public static Config loadConfig(Path dataDirectory, Logger logger) {
        return Config.load(new YamlSection(read(dataDirectory, "config.yml", logger)));
    }

    public static Messages loadMessages(Path dataDirectory, Logger logger) {
        return new Messages(new YamlSection(read(dataDirectory, "messages.yml", logger)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(Path dataDirectory, String name, Logger logger) {
        Path file = dataDirectory.resolve(name);
        try {
            Files.createDirectories(dataDirectory);
            if (!Files.exists(file)) {
                try (InputStream in = CrossServerChatVelocity.class.getResourceAsStream("/" + name)) {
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
            logger.warn("Could not read {}", name, ex);
        }
        return new LinkedHashMap<>();
    }
}
