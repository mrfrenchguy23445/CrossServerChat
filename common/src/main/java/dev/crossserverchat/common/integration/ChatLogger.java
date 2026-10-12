package dev.crossserverchat.common.integration;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Appends rendered chat (and other events) to a log file.
 */
public final class ChatLogger implements AutoCloseable {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final boolean enabled;
    private BufferedWriter writer;

    public ChatLogger(Path dataFolder, String fileName, boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            return;
        }
        try {
            Files.createDirectories(dataFolder);
            this.writer = Files.newBufferedWriter(dataFolder.resolve(fileName), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            this.writer = null;
        }
    }

    public synchronized void log(String line) {
        if (!enabled || writer == null || line == null) {
            return;
        }
        try {
            writer.write("[" + LocalDateTime.now().format(TIME) + "] " + line);
            writer.newLine();
            writer.flush();
        } catch (IOException ignored) {
            // best effort
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public synchronized void close() {
        if (writer != null) {
            try {
                writer.close();
            } catch (IOException ignored) {
                // best effort
            }
        }
    }
}
