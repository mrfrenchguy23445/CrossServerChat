package dev.crossserverchat.common.chat;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.CrossServerChat;
import dev.crossserverchat.common.Permissions;
import dev.crossserverchat.common.config.ChannelDefinition;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.FormatRule;
import dev.crossserverchat.common.moderation.FilterResult;
import dev.crossserverchat.common.moderation.MuteEntry;
import dev.crossserverchat.common.moderation.SpamGuard;
import dev.crossserverchat.common.net.PluginPayloads;
import dev.crossserverchat.common.platform.CommandSource;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;

/**
 * Handles incoming chat: mutes, locks, cooldowns, spam, filters, formatting,
 * routing, logging and Discord relay.
 */
public final class ChatService {

    private final CrossChatCore core;

    public ChatService(CrossChatCore core) {
        this.core = core;
    }

    /**
     * @return {@code true} when the original chat event should be cancelled
     *         (the plugin now owns delivery).
     */
    public boolean handleChat(NetworkPlayer player, String rawMessage) {
        Config config = core.config();
        if (!config.chat().enabled()) {
            return false;
        }
        if (rawMessage == null || rawMessage.isBlank()) {
            return false;
        }
        if (!player.hasPermission(Permissions.CHAT) && config.chat().requireChatPermission()) {
            // No network chat permission: let the backend handle it locally.
            return false;
        }

        Optional<MuteEntry> mute = core.mutes().mute(player.uuid());
        if (mute.isPresent() && !player.hasPermission(Permissions.BYPASS_MUTE)) {
            Placeholders placeholders = Placeholders.create()
                    .set("reason", mute.get().reason())
                    .set("duration", mute.get().remainingText());
            player.sendMessage(core.messages().component("mute.blocked",
                    "&cYou are muted for &e%duration%&c: &f%reason%", placeholders));
            return true;
        }

        if (!core.preferences().isChatEnabled(player.uuid())) {
            return false; // player opted into local-only chat
        }

        ChannelDefinition channel = resolveChannel(player);
        if (channel == null || !channel.enabled()) {
            return false;
        }
        if (!channel.permission().isEmpty() && !player.hasPermission(channel.permission())) {
            player.sendMessage(core.messages().component("channel.no-permission",
                    "%plugin-prefix% &cYou do not have access to that channel.", Placeholders.create()));
            return false;
        }

        if (core.locks().isLocked(player.serverName()) && !player.hasPermission(Permissions.BYPASS_LOCK)) {
            player.sendMessage(core.messages().component("chat.locked",
                    "%plugin-prefix% &cChat is currently locked on this network.", Placeholders.create()));
            return true;
        }

        long cooldown = Math.max(config.filters().cooldownMillis(), channel.cooldownMillis());
        if (!player.hasPermission(Permissions.BYPASS_COOLDOWN)) {
            long remaining = core.cooldowns().remainingMillis(player.uuid(), cooldown);
            if (remaining > 0L) {
                player.sendMessage(core.messages().component("chat.cooldown",
                        "%plugin-prefix% &cPlease wait &e%time%&c before chatting again.",
                        Placeholders.create().set("time", String.format(Locale.ROOT, "%.1fs", remaining / 1000.0))));
                return true;
            }
        }

        if (!player.hasPermission(Permissions.BYPASS_SPAM)) {
            SpamGuard.Verdict verdict = core.spamGuard().check(player.uuid(), rawMessage,
                    config.filters().duplicateWindowSeconds(), config.filters().duplicateBlock(),
                    config.filters().rateMax(), config.filters().rateWindowSeconds(),
                    config.filters().maxCapsPercent(), config.filters().minLengthForCaps());
            switch (verdict) {
                case DUPLICATE -> {
                    player.sendMessage(core.messages().component("chat.duplicate",
                            "%plugin-prefix% &cYou already sent that message.", Placeholders.create()));
                    return true;
                }
                case FLOODING -> {
                    player.sendMessage(core.messages().component("chat.flooding",
                            "%plugin-prefix% &cYou are sending messages too quickly.", Placeholders.create()));
                    return true;
                }
                case CAPS -> {
                    player.sendMessage(core.messages().component("chat.caps",
                            "%plugin-prefix% &cPlease do not shout.", Placeholders.create()));
                    return true;
                }
                default -> {
                }
            }
        }

        String message = rawMessage;
        if (!player.hasPermission(Permissions.BYPASS_FILTER)) {
            FilterResult result = core.textFilter().apply(message);
            if (result.blocked()) {
                Placeholders placeholders = Placeholders.create()
                        .set("player", player.name())
                        .set("server", config.alias(player.serverName()))
                        .set("raw", Text.escape(rawMessage, false, false));
                player.sendMessage(core.messages().component("filter.blocked",
                        result.blockMessage() == null
                                ? "%plugin-prefix% &cThat message is not allowed."
                                : result.blockMessage(), placeholders));
                if (result.notifyStaff()) {
                    notifyStaff("filter.notify",
                            "&8[&cFILTER&8] &7%player% &7tried to say: &f%raw% &8(&7%rule%&8)",
                            Placeholders.create()
                                    .set("player", player.name())
                                    .set("raw", Text.escape(rawMessage, false, false))
                                    .set("rule", result.ruleId()));
                }
                return true;
            }
            if (result.text() != null) {
                message = result.text();
            }
        }

        core.cooldowns().mark(player.uuid());

        boolean allowColors = config.chat().allowPlayerColors() && player.hasPermission(Permissions.COLORS);
        boolean allowMini = config.chat().allowPlayerMiniMessage() && player.hasPermission(Permissions.MINI_MESSAGE);
        String safeMessage = Text.escape(message, allowColors, allowMini);

        String format = pickFormat(player, channel);
        Placeholders placeholders = Placeholders.create()
                .set("player", player.name())
                .set("escaped_player", player.name().replace("_", "\\_"))
                .set("displayname", player.name())
                .set("server", config.alias(player.serverName()))
                .set("original_server", player.serverName())
                .set("channel", channel.id())
                .set("prefix", player.prefix())
                .set("suffix", player.suffix())
                .set("group", player.primaryGroup())
                .set("message", safeMessage);

        String rendered = placeholders.apply(format);
        Component component = Text.parse(rendered);
        String plainMessage = Text.plain(Text.parse(safeMessage));

        deliver(player, channel, rendered, component, plainMessage, config);
        return true;
    }

    /** Broadcast a plugin message to everyone (does not cancel any chat event). */
    public void broadcast(CommandSource source, String message) {
        Config config = core.config();
        String format = config.broadcastFormat();
        Placeholders placeholders = Placeholders.create()
                .set("message", message)
                .set("sender", source.name())
                .set("server", source.player().map(p -> config.alias(p.serverName())).orElse("proxy"));
        Component component = Text.parse(placeholders.apply(format));
        core.network().broadcast(component);
        core.history().add(component);
        if (config.chat().sendToConsole()) {
            core.network().log(Text.plain(component));
        }
        core.chatLogger().log(Text.plain(component));
        if (config.discord().enabled() && core.discord().isEnabled()) {
            core.discord().send(Text.plain(component), null);
        }
        if (config.chat().pluginMessaging()) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("server", "proxy");
            fields.put("player", source.name());
            fields.put("message", Text.plain(component));
            fields.put("mini", Text.mini(component));
            byte[] payload = PluginPayloads.encode(PluginPayloads.TYPE_BROADCAST, fields);
            for (String server : core.network().serverNames()) {
                core.network().sendPluginMessage(server, CrossServerChat.MESSAGE_CHANNEL, payload);
            }
        }
    }

    private void deliver(NetworkPlayer sender, ChannelDefinition channel, String rendered,
                         Component component, String plainMessage, Config config) {
        Set<String> targets = core.router().targets(config, sender.serverName(), channel);
        boolean mentions = config.chat().mentionsEnabled() && sender.hasPermission(Permissions.MENTION);

        for (NetworkPlayer recipient : core.network().players()) {
            if (!targets.contains(recipient.serverName())) {
                continue;
            }
            if (config.chat().requireReadPermission() && !recipient.hasPermission(Permissions.READ)) {
                continue;
            }
            if (core.preferences().isIgnoring(recipient.uuid(), sender.uuid())) {
                continue;
            }
            if (mentions && !recipient.uuid().equals(sender.uuid()) && mentions(rendered, recipient.name())) {
                recipient.sendMessage(highlightMention(rendered, config, recipient.name()));
                if (!config.chat().mentionSound().isEmpty()) {
                    recipient.playSound(config.chat().mentionSound(), 1.0f, 1.2f);
                }
            } else {
                recipient.sendMessage(component);
            }
        }

        String consoleLine = Text.plain(component);
        if (channel.logConsole() && config.chat().sendToConsole()) {
            core.network().log(consoleLine);
        }
        core.chatLogger().log(consoleLine);
        core.history().add(component);

        if (config.discord().enabled() && channel.discord() && core.discord().isEnabled()) {
            String content = config.discord().chatFormat()
                    .replace("%server%", config.alias(sender.serverName()))
                    .replace("%player%", sender.name())
                    .replace("%message%", plainMessage);
            core.discord().send(content, config.alias(sender.serverName()) + " • " + sender.name());
        }

        if (config.chat().pluginMessaging()) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("server", sender.serverName());
            fields.put("alias", config.alias(sender.serverName()));
            fields.put("player", sender.name());
            fields.put("uuid", sender.uuid().toString());
            fields.put("channel", channel.id());
            fields.put("message", plainMessage);
            fields.put("mini", Text.mini(component));
            fields.put("targets", String.join(",", targets));
            byte[] payload = PluginPayloads.encode(PluginPayloads.TYPE_CHAT, fields);
            for (String server : targets) {
                core.network().sendPluginMessage(server, CrossServerChat.MESSAGE_CHANNEL, payload);
            }
        }
    }

    private ChannelDefinition resolveChannel(NetworkPlayer player) {
        String selected = core.preferences().channel(player.uuid());
        ChannelDefinition channel = core.config().channel(selected);
        if (channel != null && channel.enabled()
                && (channel.permission().isEmpty() || player.hasPermission(channel.permission()))) {
            return channel;
        }
        return core.config().defaultChannel();
    }

    private String pickFormat(NetworkPlayer player, ChannelDefinition channel) {
        for (FormatRule rule : core.config().formats()) {
            if (!rule.matchesChannel(channel.id())) {
                continue;
            }
            if (rule.permission().isEmpty() || player.hasPermission(rule.permission())) {
                return rule.format();
            }
        }
        return channel.format();
    }

    private boolean mentions(String rendered, String name) {
        return Pattern.compile("(?i)@" + Pattern.quote(name) + "\\b").matcher(rendered).find();
    }

    private Component highlightMention(String rendered, Config config, String name) {
        String highlight = config.chat().mentionFormat().replace("%player%", name);
        Matcher matcher = Pattern.compile("(?i)@" + Pattern.quote(name) + "\\b").matcher(rendered);
        return Text.parse(matcher.replaceAll(Matcher.quoteReplacement(highlight)));
    }

    /** Send a message to every player with the notify permission. */
    public void notifyStaff(String key, String fallback, Placeholders placeholders) {
        Component component = core.messages().component(key, fallback, placeholders);
        for (NetworkPlayer player : core.network().players()) {
            if (player.hasPermission(Permissions.NOTIFY) || player.hasPermission(Permissions.STAFF)) {
                player.sendMessage(component);
            }
        }
        if (core.config().chat().sendToConsole()) {
            core.network().log(Text.plain(component));
        }
    }
}
