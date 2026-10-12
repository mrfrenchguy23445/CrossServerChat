package dev.crossserverchat.common.state;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player preferences: selected channel, chat toggle, social-spy and ignore
 * list. Persisted to {@code players.txt}.
 */
public final class PlayerPreferences {

    public static final class Pref {
        private String channel = "";
        private boolean chatEnabled = true;
        private boolean socialSpy = false;
        private final Set<UUID> ignores = ConcurrentHashMap.newKeySet();
    }

    private final Path file;
    private final Map<UUID, Pref> prefs = new ConcurrentHashMap<>();

    public PlayerPreferences(Path dataFolder) {
        this.file = dataFolder.resolve("players.txt");
        load();
    }

    public Pref pref(UUID uuid) {
        return prefs.computeIfAbsent(uuid, k -> new Pref());
    }

    public String channel(UUID uuid) {
        return pref(uuid).channel;
    }

    public void setChannel(UUID uuid, String channel) {
        pref(uuid).channel = channel == null ? "" : channel;
        save();
    }

    public boolean isChatEnabled(UUID uuid) {
        return pref(uuid).chatEnabled;
    }

    public boolean toggleChat(UUID uuid) {
        Pref pref = pref(uuid);
        pref.chatEnabled = !pref.chatEnabled;
        save();
        return pref.chatEnabled;
    }

    public boolean isSocialSpy(UUID uuid) {
        return pref(uuid).socialSpy;
    }

    public boolean toggleSocialSpy(UUID uuid) {
        Pref pref = pref(uuid);
        pref.socialSpy = !pref.socialSpy;
        save();
        return pref.socialSpy;
    }

    public Set<UUID> ignores(UUID uuid) {
        return pref(uuid).ignores;
    }

    public boolean isIgnoring(UUID uuid, UUID target) {
        return pref(uuid).ignores.contains(target);
    }

    public boolean toggleIgnore(UUID uuid, UUID target) {
        Set<UUID> ignores = pref(uuid).ignores;
        boolean added;
        if (ignores.contains(target)) {
            ignores.remove(target);
            added = false;
        } else {
            ignores.add(target);
            added = true;
        }
        save();
        return added;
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
                if (parts.length < 4) {
                    continue;
                }
                try {
                    UUID uuid = UUID.fromString(parts[0]);
                    Pref pref = new Pref();
                    pref.channel = parts[1];
                    pref.chatEnabled = Boolean.parseBoolean(parts[2]);
                    pref.socialSpy = Boolean.parseBoolean(parts[3]);
                    if (parts.length >= 5 && !parts[4].isBlank()) {
                        for (String raw : parts[4].split(",")) {
                            try {
                                pref.ignores.add(UUID.fromString(raw));
                            } catch (IllegalArgumentException ignored) {
                                // skip
                            }
                        }
                    }
                    prefs.put(uuid, pref);
                } catch (IllegalArgumentException ignored) {
                    // skip corrupt line
                }
            }
        } catch (IOException ignored) {
            // best effort
        }
    }

    public synchronized void save() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<UUID, Pref> entry : prefs.entrySet()) {
            Pref pref = entry.getValue();
            StringBuilder ignores = new StringBuilder();
            for (UUID uuid : pref.ignores) {
                if (ignores.length() > 0) {
                    ignores.append(',');
                }
                ignores.append(uuid);
            }
            lines.add(String.join("\t", entry.getKey().toString(), pref.channel,
                    Boolean.toString(pref.chatEnabled), Boolean.toString(pref.socialSpy), ignores.toString()));
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
