package dev.crossserverchat.common.chat;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.CrossServerChat;
import dev.crossserverchat.common.Permissions;
import dev.crossserverchat.common.config.ChannelDefinition;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.Config.JoinLeaveOptions;
import dev.crossserverchat.common.net.PluginPayloads;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;

/**
 * Join, leave and server-switch announcements, including first-join detection.
 */
public final class EventService {

    private final CrossChatCore core;
    private final Path knownFile;
    private final Set<UUID> known = ConcurrentHashMap.newKeySet();

    public EventService(CrossChatCore core) {
        this.core = core;
        this.knownFile = core.network().dataFolder().resolve("known-players.txt");
        load();
    }

    public void join(NetworkPlayer player) {
        Config config = core.config();
        JoinLeaveOptions options = config.joinLeave();
        boolean first = player.uuid() != null && known.add(player.uuid());
        if (first) {
            save();
        }
        if (!options.joinEnabled()) {
            return;
        }
        announce("join", first ? options.firstJoinMessage() : options.joinMessage(),
                player, player.serverName(), player.serverName());
    }

    public void leave(NetworkPlayer player, String server) {
        if (!core.config().joinLeave().leaveEnabled()) {
            return;
        }
        announce("leave", core.config().joinLeave().leaveMessage(), player, server, server);
    }

    public void switched(NetworkPlayer player, String from, String to) {
        if (!core.config().joinLeave().switchEnabled()) {
            return;
        }
        announce("switch", core.config().joinLeave().switchMessage(), player, from, to);
    }

    private void announce(String type, String template, NetworkPlayer player, String from, String to) {
        Config config = core.config();
        Placeholders placeholders = Placeholders.create()
                .set("player", player.name())
                .set("server", config.alias(player.serverName()))
                .set("original_server", player.serverName())
                .set("from", from == null ? "" : config.alias(from))
                .set("original_from", from == null ? "" : from)
                .set("to", to == null ? config.alias(player.serverName()) : config.alias(to))
                .set("original_to", to == null ? player.serverName() : to)
                .set("prefix", player.prefix())
                .set("suffix", player.suffix())
                .set("online", core.network().players().size());
        Component component = Text.parse(placeholders.apply(template));

        ChannelDefinition channel = config.defaultChannel();
        Set<String> targets = core.router().targets(config, player.serverName(), channel);
        deliver(targets, component);

        String plain = Text.plain(component);
        if (config.joinLeave().sendToConsole()) {
            core.network().log(plain);
        }
        core.chatLogger().log(plain);
        core.history().add(component);

        if (config.discord().enabled() && core.discord().isEnabled()) {
            String format = switch (type) {
                case "join" -> config.discord().joinFormat();
                case "leave" -> config.discord().leaveFormat();
                default -> config.discord().switchFormat();
            };
            String content = format
                    .replace("%player%", player.name())
                    .replace("%server%", config.alias(player.serverName()))
                    .replace("%from%", from == null ? "" : config.alias(from))
                    .replace("%to%", to == null ? "" : config.alias(to))
                    .replace("%online%", Integer.toString(core.network().players().size()));
            core.discord().send(content, null);
        }

        if (config.chat().pluginMessaging()) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("player", player.name());
            fields.put("uuid", player.uuid() == null ? "" : player.uuid().toString());
            fields.put("server", player.serverName());
            fields.put("from", from == null ? "" : from);
            fields.put("to", to == null ? "" : to);
            fields.put("message", plain);
            fields.put("mini", Text.mini(component));
            byte[] payload = PluginPayloads.encode(switch (type) {
                case "join" -> PluginPayloads.TYPE_JOIN;
                case "leave" -> PluginPayloads.TYPE_LEAVE;
                default -> PluginPayloads.TYPE_SWITCH;
            }, fields);
            for (String server : targets) {
                core.network().sendPluginMessage(server, CrossServerChat.MESSAGE_CHANNEL, payload);
            }
        }
    }

    private void deliver(Set<String> targets, Component component) {
        boolean requireRead = core.config().chat().requireReadPermission();
        for (NetworkPlayer recipient : core.network().players()) {
            if (!targets.contains(recipient.serverName())) {
                continue;
            }
            if (requireRead && !recipient.hasPermission(Permissions.READ)) {
                continue;
            }
            recipient.sendMessage(component);
        }
    }

    private void load() {
        if (!Files.exists(knownFile)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(knownFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    known.add(UUID.fromString(line.trim()));
                } catch (IllegalArgumentException ignored) {
                    // skip
                }
            }
        } catch (IOException ignored) {
            // best effort
        }
    }

    private synchronized void save() {
        Set<String> lines = new LinkedHashSet<>();
        known.forEach(uuid -> lines.add(uuid.toString()));
        try {
            Files.createDirectories(knownFile.getParent());
            Files.write(knownFile, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
