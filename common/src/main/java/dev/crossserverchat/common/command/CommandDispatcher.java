package dev.crossserverchat.common.command;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.Permissions;
import dev.crossserverchat.common.config.ChannelDefinition;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.ServerGroup;
import dev.crossserverchat.common.moderation.MuteEntry;
import dev.crossserverchat.common.platform.CommandSource;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;

/**
 * A single {@code /crossserverchat} entry point shared by both platforms.
 */
public final class CommandDispatcher {

    private final CrossChatCore core;

    public CommandDispatcher(CrossChatCore core) {
        this.core = core;
    }

    public boolean dispatch(CommandSource source, String label, String[] args) {
        if (args.length == 0) {
            help(source);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        switch (sub) {
            case "help" -> help(source);
            case "reload" -> reload(source);
            case "broadcast", "bc" -> broadcast(source, rest);
            case "mute" -> mute(source, rest);
            case "unmute" -> unmute(source, rest);
            case "whisper", "msg", "tell", "w" -> whisper(source, rest);
            case "reply", "r" -> reply(source, rest);
            case "ignore" -> ignore(source, rest);
            case "socialspy", "spy" -> socialSpy(source);
            case "chatlock", "lock" -> chatLock(source, rest);
            case "channel", "ch" -> channel(source, rest);
            case "toggle" -> toggle(source);
            case "history" -> history(source, rest);
            case "servers" -> servers(source);
            case "mutelist" -> muteList(source);
            default -> source.sendMessage(core.messages().component("command.unknown",
                    "%plugin-prefix% &cUnknown subcommand '&e%sub%&c'.",
                    Placeholders.create().set("sub", sub)));
        }
        return true;
    }

    /** Tab-completion for the whole {@code /csc} command tree. */
    public List<String> suggest(CommandSource source, String[] args) {
        List<String> out = new ArrayList<>();
        if (args == null || args.length == 0) {
            args = new String[]{""};
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            addIf(out, source, prefix, "help", Permissions.COMMAND_HELP);
            addIf(out, source, prefix, "reload", Permissions.COMMAND_RELOAD);
            addIf(out, source, prefix, "broadcast", core.config().broadcastPermission());
            addIf(out, source, prefix, "msg", Permissions.COMMAND_WHISPER);
            addIf(out, source, prefix, "reply", Permissions.COMMAND_REPLY);
            addIf(out, source, prefix, "mute", Permissions.COMMAND_MUTE);
            addIf(out, source, prefix, "unmute", Permissions.COMMAND_UNMUTE);
            addIf(out, source, prefix, "chatlock", Permissions.COMMAND_LOCK);
            addIf(out, source, prefix, "channel", Permissions.COMMAND_CHANNEL);
            addIf(out, source, prefix, "toggle", Permissions.COMMAND_TOGGLE);
            addIf(out, source, prefix, "ignore", Permissions.COMMAND_IGNORE);
            addIf(out, source, prefix, "socialspy", Permissions.COMMAND_SPY);
            addIf(out, source, prefix, "history", Permissions.COMMAND_HISTORY);
            addIf(out, source, prefix, "servers", null);
            addIf(out, source, prefix, "mutelist", Permissions.COMMAND_MUTE);
            return out;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "msg", "whisper", "tell", "w", "ignore", "mute" -> {
                if (args.length == 2) {
                    for (NetworkPlayer p : core.network().players()) {
                        if (p.name().toLowerCase(Locale.ROOT).startsWith(last)) {
                            out.add(p.name());
                        }
                    }
                }
            }
            case "unmute" -> {
                if (args.length == 2) {
                    for (MuteEntry entry : core.mutes().all()) {
                        if (entry.name().toLowerCase(Locale.ROOT).startsWith(last)) {
                            out.add(entry.name());
                        }
                    }
                }
            }
            case "channel", "ch" -> {
                if (args.length == 2) {
                    for (ChannelDefinition c : core.config().channels().values()) {
                        if (c.enabled()
                                && (c.permission().isEmpty() || source.hasPermission(c.permission()))
                                && c.id().toLowerCase(Locale.ROOT).startsWith(last)) {
                            out.add(c.id());
                        }
                    }
                }
            }
            case "chatlock", "lock" -> {
                if (args.length == 2) {
                    if ("lock".startsWith(last)) {
                        out.add("lock");
                    }
                    if ("unlock".startsWith(last)) {
                        out.add("unlock");
                    }
                } else if (args.length == 3) {
                    if ("all".startsWith(last)) {
                        out.add("all");
                    }
                    if ("server".startsWith(last)) {
                        out.add("server");
                    }
                }
            }
            case "history" -> {
                if (args.length == 2) {
                    for (String amount : new String[]{"10", "25", "50", "100"}) {
                        if (amount.startsWith(last)) {
                            out.add(amount);
                        }
                    }
                }
            }
            default -> {
            }
        }
        return out;
    }

    private void addIf(List<String> out, CommandSource source, String prefix, String value, String permission) {
        if (permission != null && !permission.isEmpty() && !source.hasPermission(permission)) {
            return;
        }
        if (value.startsWith(prefix)) {
            out.add(value);
        }
    }

    private void help(CommandSource source) {
        source.sendMessage(Text.parse("&8&m            &r <gradient:#00E5FF:#7B61FF><bold>CrossServerChat</bold></gradient> &8&m            "));
        source.sendMessage(Text.parse("&e/csc &7help &8- &fShow this help"));
        source.sendMessage(Text.parse("&e/csc &7reload &8- &fReload config & messages"));
        source.sendMessage(Text.parse("&e/csc &7broadcast <msg> &8- &fNetwork-wide broadcast"));
        source.sendMessage(Text.parse("&e/csc &7msg <player> <msg> &8- &fPrivate message"));
        source.sendMessage(Text.parse("&e/csc &7reply <msg> &8- &fReply to last message"));
        source.sendMessage(Text.parse("&e/csc &7mute|unmute <player> [time] [reason]"));
        source.sendMessage(Text.parse("&e/csc &7chatlock <lock|unlock> [all|server]"));
        source.sendMessage(Text.parse("&e/csc &7channel <id> &8- &fSwitch chat channel"));
        source.sendMessage(Text.parse("&e/csc &7toggle &8- &fToggle your proxy chat"));
        source.sendMessage(Text.parse("&e/csc &7ignore <player> &8- &fIgnore a player"));
        source.sendMessage(Text.parse("&e/csc &7socialspy &8- &fToggle social spy"));
        source.sendMessage(Text.parse("&e/csc &7history [amount] &8- &fRecent network chat"));
        source.sendMessage(Text.parse("&e/csc &7servers &8- &fList servers and groups"));
    }

    private void reload(CommandSource source) {
        if (!source.hasPermission(Permissions.COMMAND_RELOAD)) {
            noPermission(source);
            return;
        }
        core.platformReload();
        source.sendMessage(core.messages().component("command.reload",
                "%plugin-prefix% &aConfiguration reloaded.", Placeholders.create()));
    }

    private void broadcast(CommandSource source, String[] args) {
        if (!source.hasPermission(core.config().broadcastPermission())) {
            noPermission(source);
            return;
        }
        if (args.length == 0) {
            source.sendMessage(core.messages().component("command.broadcast-usage",
                    "%plugin-prefix% &cUsage: /csc broadcast <message>", Placeholders.create()));
            return;
        }
        core.chat().broadcast(source, String.join(" ", args));
    }

    private void whisper(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_WHISPER)) {
            noPermission(source);
            return;
        }
        if (args.length < 2) {
            source.sendMessage(core.messages().component("command.whisper-usage",
                    "%plugin-prefix% &cUsage: /csc msg <player> <message>", Placeholders.create()));
            return;
        }
        core.whispers().whisper(source, args[0], String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
    }

    private void reply(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_REPLY)) {
            noPermission(source);
            return;
        }
        if (args.length == 0) {
            source.sendMessage(core.messages().component("command.reply-usage",
                    "%plugin-prefix% &cUsage: /csc reply <message>", Placeholders.create()));
            return;
        }
        core.whispers().reply(source, String.join(" ", args));
    }

    private void mute(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_MUTE)) {
            noPermission(source);
            return;
        }
        if (args.length < 1) {
            source.sendMessage(core.messages().component("command.mute-usage",
                    "%plugin-prefix% &cUsage: /csc mute <player> [time] [reason]", Placeholders.create()));
            return;
        }
        Optional<NetworkPlayer> target = core.network().player(args[0]);
        if (target.isEmpty()) {
            source.sendMessage(core.messages().component("command.player-not-found",
                    "%plugin-prefix% &cThat player is not online.",
                    Placeholders.create().set("player", args[0])));
            return;
        }
        long minutes = core.config().muteDefaultMinutes();
        int reasonStart = 1;
        if (args.length >= 2) {
            long parsed = parseDurationMinutes(args[1]);
            if (parsed != Long.MIN_VALUE) {
                minutes = parsed;
                reasonStart = 2;
            }
        }
        String reason = args.length > reasonStart ? String.join(" ", Arrays.copyOfRange(args, reasonStart, args.length)) : "No reason given";
        long expiresAt = minutes <= 0 ? 0L : System.currentTimeMillis() + minutes * 60_000L;

        NetworkPlayer player = target.get();
        core.mutes().mute(new MuteEntry(player.uuid(), player.name(), expiresAt, source.name(), reason));
        Placeholders placeholders = Placeholders.create()
                .set("player", player.name())
                .set("reason", reason)
                .set("duration", minutes <= 0 ? "permanent" : minutes + "m");
        core.network().broadcast(core.messages().component("command.mute-broadcast",
                "%plugin-prefix% &c%player% &7has been muted (&f%duration%&7).", placeholders),
                p -> p.hasPermission(Permissions.NOTIFY) || p.hasPermission(Permissions.STAFF));
        source.sendMessage(core.messages().component("command.mute-done",
                "%plugin-prefix% &cMuted &e%player% &cfor &e%duration%&c.", placeholders));
    }

    private void unmute(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_UNMUTE)) {
            noPermission(source);
            return;
        }
        if (args.length < 1) {
            source.sendMessage(core.messages().component("command.unmute-usage",
                    "%plugin-prefix% &cUsage: /csc unmute <player>", Placeholders.create()));
            return;
        }
        String name = args[0];
        Optional<MuteEntry> entry = core.mutes().all().stream()
                .filter(mute -> mute.name().equalsIgnoreCase(name))
                .findFirst();
        Optional<NetworkPlayer> online = core.network().player(name);
        UUID uuid = online.map(NetworkPlayer::uuid).orElse(entry.map(MuteEntry::uuid).orElse(null));
        if (uuid == null || !core.mutes().unmute(uuid)) {
            source.sendMessage(core.messages().component("command.unmute-none",
                    "%plugin-prefix% &cThat player is not muted.",
                    Placeholders.create().set("player", name)));
            return;
        }
        source.sendMessage(core.messages().component("command.unmute-done",
                "%plugin-prefix% &aUnmuted &e%player%&a.",
                Placeholders.create().set("player", name)));
    }

    private void muteList(CommandSource source) {
        if (!source.hasPermission(Permissions.COMMAND_MUTE)) {
            noPermission(source);
            return;
        }
        for (MuteEntry entry : core.mutes().all()) {
            source.sendMessage(Text.parse("&7- &e" + entry.name() + " &8(&f" + entry.remainingText()
                    + "&8) &7by &f" + entry.by() + " &7: &f" + entry.reason()));
        }
    }

    private void ignore(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_IGNORE)) {
            noPermission(source);
            return;
        }
        NetworkPlayer player = requirePlayer(source);
        if (player == null) {
            return;
        }
        if (args.length < 1) {
            source.sendMessage(core.messages().component("command.ignore-usage",
                    "%plugin-prefix% &cUsage: /csc ignore <player>", Placeholders.create()));
            return;
        }
        Optional<NetworkPlayer> target = core.network().player(args[0]);
        if (target.isEmpty()) {
            source.sendMessage(core.messages().component("command.player-not-found",
                    "%plugin-prefix% &cThat player is not online.",
                    Placeholders.create().set("player", args[0])));
            return;
        }
        boolean ignored = core.preferences().toggleIgnore(player.uuid(), target.get().uuid());
        source.sendMessage(core.messages().component(ignored ? "command.ignore-added" : "command.ignore-removed",
                ignored ? "%plugin-prefix% &7Now ignoring &e%player%&7." : "%plugin-prefix% &7No longer ignoring &e%player%&7.",
                Placeholders.create().set("player", target.get().name())));
    }

    private void socialSpy(CommandSource source) {
        if (!source.hasPermission(Permissions.COMMAND_SPY)) {
            noPermission(source);
            return;
        }
        NetworkPlayer player = requirePlayer(source);
        if (player == null) {
            return;
        }
        boolean enabled = core.preferences().toggleSocialSpy(player.uuid());
        source.sendMessage(core.messages().component(enabled ? "command.spy-on" : "command.spy-off",
                enabled ? "%plugin-prefix% &aSocial spy enabled." : "%plugin-prefix% &cSocial spy disabled.",
                Placeholders.create()));
    }

    private void chatLock(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_LOCK)) {
            noPermission(source);
            return;
        }
        if (args.length < 1) {
            source.sendMessage(core.messages().component("command.chatlock-usage",
                    "%plugin-prefix% &cUsage: /csc chatlock <lock|unlock> [all|server]",
                    Placeholders.create()));
            return;
        }
        boolean lock = args[0].equalsIgnoreCase("lock");
        boolean all = args.length >= 2 && args[1].equalsIgnoreCase("all");
        if (all) {
            if (lock) {
                core.locks().lockAll();
            } else {
                core.locks().unlockAll();
            }
        } else {
            String server = source.player().map(NetworkPlayer::serverName).orElse(null);
            if (server == null) {
                source.sendMessage(core.messages().component("command.chatlock-console",
                        "%plugin-prefix% &cConsole must specify a server or 'all'.", Placeholders.create()));
                return;
            }
            if (lock) {
                core.locks().lock(server);
            } else {
                core.locks().unlock(server);
            }
        }
        Placeholders placeholders = Placeholders.create().set("scope", all ? "all servers" : "this server");
        String key = (lock ? "command.chatlock-locked" : "command.chatlock-unlocked")
                + (all ? "-all" : "-single");
        source.sendMessage(core.messages().component(key,
                (lock ? "%plugin-prefix% &6%scope% &cwill no longer send proxy chat."
                        : "%plugin-prefix% &6%scope% &awill now send proxy chat."), placeholders));
    }

    private void channel(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_CHANNEL)) {
            noPermission(source);
            return;
        }
        NetworkPlayer player = requirePlayer(source);
        if (player == null) {
            return;
        }
        if (args.length == 0) {
            StringBuilder list = new StringBuilder();
            for (ChannelDefinition channel : core.config().channels().values()) {
                if (!channel.enabled()) {
                    continue;
                }
                if (!channel.permission().isEmpty() && !player.hasPermission(channel.permission())) {
                    continue;
                }
                if (list.length() > 0) {
                    list.append("&7, ");
                }
                boolean current = channel.id().equalsIgnoreCase(core.preferences().channel(player.uuid()));
                list.append(current ? "&a" : "&e").append(channel.id());
            }
            source.sendMessage(core.messages().component("command.channel-list",
                    "%plugin-prefix% &7Channels: %channels%",
                    Placeholders.create().set("channels", list.toString())));
            return;
        }
        ChannelDefinition channel = core.config().channel(args[0]);
        if (channel == null || !channel.enabled()) {
            source.sendMessage(core.messages().component("command.channel-unknown",
                    "%plugin-prefix% &cUnknown channel '&e%channel%&c'.",
                    Placeholders.create().set("channel", args[0])));
            return;
        }
        if (!channel.permission().isEmpty() && !player.hasPermission(channel.permission())) {
            noPermission(source);
            return;
        }
        core.preferences().setChannel(player.uuid(), channel.id());
        source.sendMessage(core.messages().component("command.channel-set",
                "%plugin-prefix% &7You are now chatting in &e%channel%&7.",
                Placeholders.create().set("channel", channel.id())));
    }

    private void toggle(CommandSource source) {
        if (!source.hasPermission(Permissions.COMMAND_TOGGLE)) {
            noPermission(source);
            return;
        }
        NetworkPlayer player = requirePlayer(source);
        if (player == null) {
            return;
        }
        boolean enabled = core.preferences().toggleChat(player.uuid());
        source.sendMessage(core.messages().component(enabled ? "command.toggle-on" : "command.toggle-off",
                enabled ? "%plugin-prefix% &aProxy chat enabled." : "%plugin-prefix% &cProxy chat disabled (local only).",
                Placeholders.create()));
    }

    private void history(CommandSource source, String[] args) {
        if (!source.hasPermission(Permissions.COMMAND_HISTORY)) {
            noPermission(source);
            return;
        }
        int amount = 10;
        if (args.length >= 1) {
            try {
                amount = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                // keep default
            }
        }
        source.sendMessage(core.messages().component("command.history-header",
                "&8&m        &r &7Last %amount% network messages &8&m        &r",
                Placeholders.create().set("amount", amount)));
        for (Component component : core.history().recent(amount)) {
            source.sendMessage(component);
        }
    }

    private void servers(CommandSource source) {
        Config config = core.config();
        source.sendMessage(Text.parse("&8&m        &r &7Servers &8&m        &r"));
        for (String server : core.network().serverNames()) {
            ServerGroup group = config.groupOf(server);
            String suffix = group == null ? "" : " &8[group: &f" + group.id() + "&8]";
            String separated = config.isSeparated(server) ? " &8(&cisolated&8)" : "";
            source.sendMessage(Text.parse("&7- &e" + server + " &8(&f" + config.alias(server) + "&8)" + suffix + separated));
        }
    }

    private NetworkPlayer requirePlayer(CommandSource source) {
        if (!source.isPlayer()) {
            source.sendMessage(core.messages().component("command.must-be-player",
                    "%plugin-prefix% &cYou must be a player to do that.", Placeholders.create()));
            return null;
        }
        return source.requirePlayer();
    }

    private void noPermission(CommandSource source) {
        source.sendMessage(core.messages().component("command.no-permission",
                "%plugin-prefix% &cYou do not have permission to do that.", Placeholders.create()));
    }

    /** @return minutes, 0 for permanent, or {@link Long#MIN_VALUE} when not a duration. */
    private static long parseDurationMinutes(String input) {
        if (input == null || input.isEmpty()) {
            return Long.MIN_VALUE;
        }
        String lower = input.toLowerCase(Locale.ROOT);
        if (lower.equals("perm") || lower.equals("permanent") || lower.equals("forever")) {
            return 0L;
        }
        char unit = lower.charAt(lower.length() - 1);
        String number = lower;
        long multiplier;
        switch (unit) {
            case 's' -> multiplier = 1;
            case 'm' -> multiplier = 60;
            case 'h' -> multiplier = 3600;
            case 'd' -> multiplier = 86400;
            default -> {
                multiplier = 60;
                number = lower;
            }
        }
        if (Character.isLetter(unit)) {
            number = lower.substring(0, lower.length() - 1);
        }
        try {
            long value = Long.parseLong(number.trim());
            // Convert to minutes (minimum 1 minute for any positive duration).
            long minutes = (value * multiplier) / 60L;
            return Math.max(1L, minutes);
        } catch (NumberFormatException ex) {
            return Long.MIN_VALUE;
        }
    }
}
