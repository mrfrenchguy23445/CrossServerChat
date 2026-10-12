package dev.crossserverchat.common.moderation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks proxy-wide mutes and persists them to {@code mutes.txt}.
 */
public final class MuteManager {

    private final Path file;
    private final Map<UUID, MuteEntry> mutes = new ConcurrentHashMap<>();

    public MuteManager(Path dataFolder) {
        this.file = dataFolder.resolve("mutes.txt");
        load();
    }

    public Optional<MuteEntry> mute(UUID uuid) {
        MuteEntry entry = mutes.get(uuid);
        if (entry != null && entry.expired()) {
            mutes.remove(uuid);
            save();
            return Optional.empty();
        }
        return Optional.ofNullable(entry);
    }

    public boolean isMuted(UUID uuid) {
        return mute(uuid).isPresent();
    }

    public void mute(MuteEntry entry) {
        mutes.put(entry.uuid(), entry);
        save();
    }

    public boolean unmute(UUID uuid) {
        boolean removed = mutes.remove(uuid) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public List<MuteEntry> all() {
        return new ArrayList<>(mutes.values());
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\t", -1);
                if (parts.length < 5) {
                    continue;
                }
                try {
                    UUID uuid = UUID.fromString(parts[0]);
                    long expires = Long.parseLong(parts[2]);
                    mutes.put(uuid, new MuteEntry(uuid, parts[1], expires, parts[3], unescape(parts[4])));
                } catch (IllegalArgumentException ignored) {
                    // skip corrupt line
                }
            }
        } catch (IOException ignored) {
            // best effort
        }
    }

    private synchronized void save() {
        List<String> lines = new ArrayList<>();
        for (MuteEntry entry : mutes.values()) {
            lines.add(String.join("\t", entry.uuid().toString(), entry.name(),
                    Long.toString(entry.expiresAt()), entry.by() == null ? "" : entry.by(),
                    escape(entry.reason() == null ? "" : entry.reason())));
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // best effort
        }
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }

    private static String unescape(String value) {
        return value.replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\");
    }
}
