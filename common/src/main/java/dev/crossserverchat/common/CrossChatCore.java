package dev.crossserverchat.common;

import dev.crossserverchat.common.chat.ChatHistory;
import dev.crossserverchat.common.chat.ChatRouter;
import dev.crossserverchat.common.chat.ChatService;
import dev.crossserverchat.common.chat.EventService;
import dev.crossserverchat.common.chat.WhisperService;
import dev.crossserverchat.common.command.CommandDispatcher;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.Messages;
import dev.crossserverchat.common.integration.ChatLogger;
import dev.crossserverchat.common.integration.DiscordWebhook;
import dev.crossserverchat.common.moderation.ChatLockManager;
import dev.crossserverchat.common.moderation.CooldownManager;
import dev.crossserverchat.common.moderation.MuteManager;
import dev.crossserverchat.common.moderation.SpamGuard;
import dev.crossserverchat.common.moderation.TextFilter;
import dev.crossserverchat.common.net.PluginPayloads;
import dev.crossserverchat.common.platform.Network;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.state.PlayerPreferences;
import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import java.util.LinkedHashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;

/**
 * Wires every shared service together. Platform modules create exactly one of
 * these and forward their events into it.
 */
public final class CrossChatCore {

    private final Network network;
    private final String platformName;

    private volatile Config config;
    private volatile Messages messages;
    private volatile TextFilter textFilter;
    private volatile DiscordWebhook discord;

    private final MuteManager mutes;
    private final PlayerPreferences preferences;
    private final ChatLockManager locks;
    private final CooldownManager cooldowns;
    private final SpamGuard spamGuard;
    private final ChatHistory history;
    private final ChatLogger chatLogger;
    private final ChatRouter router;
    private final ChatService chatService;
    private final WhisperService whisperService;
    private final EventService eventService;
    private final CommandDispatcher commands;
    private volatile Runnable reloadHook = () -> {
    };

    public CrossChatCore(Network network, String platformName, Config config, Messages messages) {
        this.network = network;
        this.platformName = platformName;
        this.config = config;
        this.messages = messages;

        this.mutes = new MuteManager(network.dataFolder());
        this.preferences = new PlayerPreferences(network.dataFolder());
        this.locks = new ChatLockManager();
        this.cooldowns = new CooldownManager();
        this.spamGuard = new SpamGuard();
        this.history = new ChatHistory(config.chat().historySize());
        this.chatLogger = new ChatLogger(network.dataFolder(), config.chat().logFileName(), config.chat().logToFile());
        this.textFilter = new TextFilter(config.filters().globalFilters());
        this.discord = buildDiscord(config);
        this.router = new ChatRouter(network);
        this.chatService = new ChatService(this);
        this.whisperService = new WhisperService(this);
        this.eventService = new EventService(this);
        this.commands = new CommandDispatcher(this);

        registerChannels();
        network.log(CrossServerChat.NAME + " (" + platformName + ") enabled.");
    }

    private static DiscordWebhook buildDiscord(Config config) {
        return new DiscordWebhook(
                config.discord().enabled(),
                config.discord().webhookUrl(),
                config.discord().username(),
                config.discord().avatarUrl(),
                config.discord().useEmbed(),
                config.discord().embedColor());
    }

    private void registerChannels() {
        if (config.chat().pluginMessaging()) {
            network.registerChannel(CrossServerChat.MESSAGE_CHANNEL);
            network.listenChannel(CrossServerChat.MESSAGE_CHANNEL, this::handlePluginMessage);
        }
    }

    private void handlePluginMessage(String serverName, byte[] data) {
        PluginPayloads.Decoded decoded = PluginPayloads.decode(data);
        if (decoded == null || decoded.type() != PluginPayloads.TYPE_INJECT) {
            return;
        }
        String message = decoded.get("message");
        if (message.isBlank()) {
            return;
        }
        String playerName = decoded.get("player");
        String format = config.broadcastFormat();
        Placeholders placeholders = Placeholders.create()
                .set("message", message)
                .set("sender", playerName.isEmpty() ? serverName : playerName)
                .set("server", config.alias(serverName));
        Component component = Text.parse(placeholders.apply(format));
        network.broadcast(component);
        history.add(component);
        network.log(Text.plain(component));
        chatLogger.log(Text.plain(component));
    }

    public void reload(Config newConfig, Messages newMessages) {
        this.config = newConfig;
        this.messages = newMessages;
        this.textFilter = new TextFilter(newConfig.filters().globalFilters());
        this.discord = buildDiscord(newConfig);
        network.log(CrossServerChat.NAME + ": configuration reloaded.");
    }

    /** Platform modules use this to re-read their config files. */
    public void setReloadHook(Runnable hook) {
        this.reloadHook = hook == null ? () -> {
        } : hook;
    }

    /** Invoked by the reload command. */
    public void platformReload() {
        reloadHook.run();
    }

    public void shutdown() {
        preferences.save();
        chatLogger.close();
    }

    public void deliver(NetworkPlayer recipient, Component component) {
        recipient.sendMessage(component);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public Network network() {
        return network;
    }

    public String platformName() {
        return platformName;
    }

    public Config config() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public MuteManager mutes() {
        return mutes;
    }

    public PlayerPreferences preferences() {
        return preferences;
    }

    public ChatLockManager locks() {
        return locks;
    }

    public CooldownManager cooldowns() {
        return cooldowns;
    }

    public SpamGuard spamGuard() {
        return spamGuard;
    }

    public ChatHistory history() {
        return history;
    }

    public ChatLogger chatLogger() {
        return chatLogger;
    }

    public DiscordWebhook discord() {
        return discord;
    }

    public TextFilter textFilter() {
        return textFilter;
    }

    public ChatRouter router() {
        return router;
    }

    public ChatService chat() {
        return chatService;
    }

    public WhisperService whispers() {
        return whisperService;
    }

    public EventService events() {
        return eventService;
    }

    public CommandDispatcher commands() {
        return commands;
    }

    /** Convenience for building a plain map used by plugin payloads. */
    public static Map<String, String> fields(Object... keyValues) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), String.valueOf(keyValues[i + 1]));
        }
        return map;
    }
}
