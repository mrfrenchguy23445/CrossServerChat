package dev.crossserverchat.common.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Strongly typed view of {@code config.yml}.
 */
public final class Config {

    public record ChatOptions(
            boolean enabled,
            String defaultChannel,
            boolean allowPlayerColors,
            boolean allowPlayerMiniMessage,
            boolean sendToConsole,
            boolean logToFile,
            String logFileName,
            boolean mentionsEnabled,
            String mentionSound,
            String mentionFormat,
            boolean pluginMessaging,
            int historySize,
            boolean requireReadPermission,
            boolean requireChatPermission
    ) {
    }

    public record JoinLeaveOptions(
            boolean joinEnabled,
            String joinMessage,
            String firstJoinMessage,
            boolean leaveEnabled,
            String leaveMessage,
            boolean switchEnabled,
            String switchMessage,
            boolean sendToConsole
    ) {
    }

    public record FilterOptions(
            long cooldownMillis,
            int duplicateWindowSeconds,
            boolean duplicateBlock,
            int maxCapsPercent,
            int minLengthForCaps,
            int rateMax,
            int rateWindowSeconds,
            List<FilterDefinition> globalFilters
    ) {
    }

    public record DiscordOptions(
            boolean enabled,
            String webhookUrl,
            String username,
            String avatarUrl,
            String chatFormat,
            String joinFormat,
            String leaveFormat,
            String switchFormat,
            boolean useEmbed,
            String embedColor
    ) {
    }

    public record WhisperOptions(
            String sendFormat,
            String receiveFormat,
            String socialSpyFormat,
            String errorNoPlayer,
            String errorSelf
    ) {
    }

    private final boolean separatedMode;
    private final Set<String> separatedServers;
    private final Map<String, String> aliases;
    private final Map<String, ChannelDefinition> channels;
    private final List<FormatRule> formats;
    private final Map<String, ServerGroup> serverGroups;
    private final Map<String, String> serverGroupsByServer;
    private final ChatOptions chat;
    private final JoinLeaveOptions joinLeave;
    private final FilterOptions filters;
    private final DiscordOptions discord;
    private final WhisperOptions whisper;
    private final long muteDefaultMinutes;
    private final String broadcastFormat;
    private final String broadcastPermission;

    private Config(
            boolean separatedMode,
            Set<String> separatedServers,
            Map<String, String> aliases,
            Map<String, ChannelDefinition> channels,
            List<FormatRule> formats,
            Map<String, ServerGroup> serverGroups,
            Map<String, String> serverGroupsByServer,
            ChatOptions chat,
            JoinLeaveOptions joinLeave,
            FilterOptions filters,
            DiscordOptions discord,
            WhisperOptions whisper,
            long muteDefaultMinutes,
            String broadcastFormat,
            String broadcastPermission
    ) {
        this.separatedMode = separatedMode;
        this.separatedServers = separatedServers;
        this.aliases = aliases;
        this.channels = channels;
        this.formats = formats;
        this.serverGroups = serverGroups;
        this.serverGroupsByServer = serverGroupsByServer;
        this.chat = chat;
        this.joinLeave = joinLeave;
        this.filters = filters;
        this.discord = discord;
        this.whisper = whisper;
        this.muteDefaultMinutes = muteDefaultMinutes;
        this.broadcastFormat = broadcastFormat;
        this.broadcastPermission = broadcastPermission;
    }

    public static Config load(YamlSection root) {
        YamlSection chatSec = root.section("chat");
        YamlSection mentionSec = chatSec.section("mentions");
        YamlSection jl = root.section("join-leave");
        YamlSection filterSec = root.section("filters");
        YamlSection discordSec = root.section("discord");
        YamlSection whisperSec = root.section("whisper");

        Map<String, ChannelDefinition> channels = loadChannels(root.section("channels"));
        List<FormatRule> formats = loadFormats(root.section("formats"));
        Map<String, ServerGroup> groups = loadGroups(root.section("server-groups"));
        Map<String, String> groupsByServer = new LinkedHashMap<>();
        for (ServerGroup group : groups.values()) {
            for (String server : group.servers()) {
                groupsByServer.put(server, group.id());
            }
        }

        Map<String, String> aliases = new LinkedHashMap<>();
        YamlSection aliasSec = root.section("aliases");
        for (String key : aliasSec.keys()) {
            aliases.put(key.toLowerCase(Locale.ROOT), aliasSec.string(key, key));
        }

        Set<String> separated = new LinkedHashSet<>();
        for (String server : root.stringList("separated-servers")) {
            separated.add(server.toLowerCase(Locale.ROOT));
        }

        ChatOptions chat = new ChatOptions(
                chatSec.bool("enabled", true),
                chatSec.string("default-channel", "global"),
                chatSec.bool("allow-player-colors", false),
                chatSec.bool("allow-player-mini-message", false),
                chatSec.bool("send-to-console", true),
                chatSec.bool("log-to-file", true),
                chatSec.string("log-file", "chat.log"),
                mentionSec.bool("enabled", true),
                mentionSec.string("sound", "minecraft:block.note_block.pling"),
                mentionSec.string("format", "&e&l@%player%"),
                root.bool("plugin-messaging.enabled", true),
                chatSec.integer("history-size", 100),
                chatSec.bool("require-read-permission", false),
                chatSec.bool("require-chat-permission", false)
        );

        JoinLeaveOptions joinLeave = new JoinLeaveOptions(
                jl.bool("join.enabled", true),
                jl.string("join.message", "&e%player% &ajoined the network &7(%server%)&a."),
                jl.string("join.first-join", "&d&lNEW! &e%player% &djoined for the first time!"),
                jl.bool("leave.enabled", true),
                jl.string("leave.message", "&e%player% &cleft the network &7(%server%)&c."),
                jl.bool("switch.enabled", true),
                jl.string("switch.message", "&e%player% &7moved from &c%from% &7to &a%to%&7."),
                jl.bool("send-to-console", true)
        );

        FilterOptions filters = new FilterOptions(
                filterSec.longValue("cooldown-millis", 0L),
                filterSec.integer("anti-spam.duplicate-window-seconds", 10),
                filterSec.bool("anti-spam.duplicate-block", true),
                filterSec.integer("anti-spam.max-caps-percent", 70),
                filterSec.integer("anti-spam.min-length-for-caps", 6),
                filterSec.integer("anti-spam.rate.max-messages", 5),
                filterSec.integer("anti-spam.rate.window-seconds", 3),
                loadFilters(filterSec.section("rules"), filterSec.section("rules.anti-advert"))
        );

        DiscordOptions discord = new DiscordOptions(
                discordSec.bool("enabled", false),
                discordSec.string("webhook-url", ""),
                discordSec.string("username", "CrossServerChat"),
                discordSec.string("avatar-url", ""),
                discordSec.string("chat-format", "**%server%** %player% » %message%"),
                discordSec.string("join-format", "%player% joined (%server%)"),
                discordSec.string("leave-format", "%player% left (%server%)"),
                discordSec.string("switch-format", "%player% moved from %from% to %to%"),
                discordSec.bool("embed", false),
                discordSec.string("embed-color", "#7B61FF")
        );

        WhisperOptions whisper = new WhisperOptions(
                whisperSec.string("send", "&8[&dyou &7→ &d%receiver%&8] &f%message%"),
                whisperSec.string("receive", "&8[&d%sender% &7→ &dyou&8] &f%message%"),
                whisperSec.string("social-spy", "&8[&cSPY&8] &7%sender% &7→ &7%receiver%&7: &f%message%"),
                whisperSec.string("error-no-player", "%plugin-prefix% &cThat player is not online."),
                whisperSec.string("error-self", "%plugin-prefix% &cYou cannot message yourself.")
        );

        return new Config(
                root.bool("separated-mode.whitelist", false),
                separated,
                aliases,
                channels,
                formats,
                groups,
                groupsByServer,
                chat,
                joinLeave,
                filters,
                discord,
                whisper,
                root.longValue("mute.default-minutes", 30L),
                root.string("broadcast.format", "&8[&a&lBROADCAST&r&8] &6%message%"),
                root.string("broadcast.permission", "crossserverchat.broadcast")
        );
    }

    private static Map<String, ChannelDefinition> loadChannels(YamlSection section) {
        Map<String, ChannelDefinition> out = new LinkedHashMap<>();
        for (String id : section.keys()) {
            YamlSection c = section.section(id);
            if (c.raw().isEmpty()) {
                continue;
            }
            ChatScope scope;
            try {
                scope = ChatScope.valueOf(c.string("scope", "GLOBAL").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                scope = ChatScope.GLOBAL;
            }
            out.put(id.toLowerCase(Locale.ROOT), new ChannelDefinition(
                    id.toLowerCase(Locale.ROOT),
                    c.bool("enabled", true),
                    c.string("permission", ""),
                    c.string("format", "&8[&3%server%&8] &e%player% &9» &7%message%"),
                    scope,
                    c.string("group", ""),
                    c.longValue("cooldown-millis", 0L),
                    c.bool("log-console", true),
                    c.bool("discord", true),
                    c.string("sound", ""),
                    lowercase(c.stringList("aliases"))
            ));
        }
        if (out.isEmpty()) {
            out.put("global", new ChannelDefinition("global", true, "",
                    "&8[&3%server%&8] &e%player% &9» &7%message%",
                    ChatScope.GLOBAL, "", 0L, true, true, "", List.of("g")));
        }
        return out;
    }

    private static List<FormatRule> loadFormats(YamlSection section) {
        List<FormatRule> out = new ArrayList<>();
        for (YamlSection rule : section.list()) {
            out.add(new FormatRule(
                    rule.integer("priority", 0),
                    rule.string("permission", ""),
                    rule.string("format", ""),
                    rule.string("channel", "")
            ));
        }
        out.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        return out;
    }

    private static Map<String, ServerGroup> loadGroups(YamlSection section) {
        Map<String, ServerGroup> out = new LinkedHashMap<>();
        for (String id : section.keys()) {
            Set<String> servers = new LinkedHashSet<>(lowercase(section.stringList(id)));
            out.put(id.toLowerCase(Locale.ROOT), new ServerGroup(id.toLowerCase(Locale.ROOT), servers));
        }
        return out;
    }

    private static List<FilterDefinition> loadFilters(YamlSection rules, YamlSection antiAdvert) {
        List<FilterDefinition> out = new ArrayList<>();

        YamlSection words = rules.section("word-filter");
        if (words.bool("enabled", true)) {
            List<Pattern> patterns = new ArrayList<>();
            for (String word : words.stringList("words")) {
                patterns.add(Pattern.compile("(?i)\\b" + Pattern.quote(word) + "\\b"));
            }
            for (String regex : words.stringList("regex")) {
                try {
                    patterns.add(Pattern.compile(regex));
                } catch (PatternSyntaxException ignored) {
                    // skip invalid pattern
                }
            }
            if (!patterns.isEmpty()) {
                FilterAction action = words.bool("block", false) ? FilterAction.BLOCK : FilterAction.REPLACE;
                out.add(new FilterDefinition("word-filter", true, action,
                        words.string("replacement", "***"),
                        words.string("message", "%plugin-prefix% &cThat word is not allowed."),
                        words.bool("notify-staff", true), patterns));
            }
        }

        if (antiAdvert.bool("enabled", true)) {
            List<Pattern> patterns = new ArrayList<>();
            for (String regex : antiAdvert.stringList("regex")) {
                try {
                    patterns.add(Pattern.compile(regex));
                } catch (PatternSyntaxException ignored) {
                    // skip invalid pattern
                }
            }
            if (!patterns.isEmpty()) {
                FilterAction action = antiAdvert.bool("block", true) ? FilterAction.BLOCK : FilterAction.REPLACE;
                out.add(new FilterDefinition("anti-advert", true, action,
                        antiAdvert.string("replacement", "***"),
                        antiAdvert.string("message", "%plugin-prefix% &cAdvertising is not allowed."),
                        antiAdvert.bool("notify-staff", true), patterns));
            }
        }
        return out;
    }

    private static List<String> lowercase(List<String> input) {
        List<String> out = new ArrayList<>(input.size());
        for (String value : input) {
            out.add(value.toLowerCase(Locale.ROOT));
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public ChatOptions chat() {
        return chat;
    }

    public JoinLeaveOptions joinLeave() {
        return joinLeave;
    }

    public FilterOptions filters() {
        return filters;
    }

    public DiscordOptions discord() {
        return discord;
    }

    public WhisperOptions whisper() {
        return whisper;
    }

    public Map<String, ChannelDefinition> channels() {
        return channels;
    }

    public ChannelDefinition channel(String id) {
        return id == null ? null : channels.get(id.toLowerCase(Locale.ROOT));
    }

    public ChannelDefinition defaultChannel() {
        return channels.getOrDefault(chat.defaultChannel().toLowerCase(Locale.ROOT),
                channels.values().iterator().next());
    }

    public List<FormatRule> formats() {
        return formats;
    }

    public Map<String, ServerGroup> serverGroups() {
        return serverGroups;
    }

    public ServerGroup groupOf(String server) {
        if (server == null) {
            return null;
        }
        String id = serverGroupsByServer.get(server.toLowerCase(Locale.ROOT));
        return id == null ? null : serverGroups.get(id);
    }

    public Map<String, String> aliases() {
        return aliases;
    }

    public String alias(String server) {
        if (server == null) {
            return "";
        }
        return aliases.getOrDefault(server.toLowerCase(Locale.ROOT), server);
    }

    public boolean isSeparated(String server) {
        if (server == null) {
            return separatedMode;
        }
        boolean listed = separatedServers.contains(server.toLowerCase(Locale.ROOT));
        return separatedMode != listed;
    }

    public Set<String> separatedServers() {
        return separatedServers;
    }

    public long muteDefaultMinutes() {
        return muteDefaultMinutes;
    }

    public String broadcastFormat() {
        return broadcastFormat;
    }

    public String broadcastPermission() {
        return broadcastPermission;
    }
}
