package dev.crossserverchat.velocity;

import dev.crossserverchat.common.platform.Network;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.platform.PluginMessageHandler;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

/**
 * {@link Network} implementation for the Velocity proxy.
 */
public final class VelocityNetwork implements Network {

    private final Object plugin;
    private final ProxyServer server;
    private final Logger logger;
    private final Path dataFolder;
    private final Map<String, ChannelIdentifier> identifiers = new ConcurrentHashMap<>();
    private final Map<String, PluginMessageHandler> handlers = new ConcurrentHashMap<>();

    public VelocityNetwork(Object plugin, ProxyServer server, Logger logger, Path dataFolder) {
        this.plugin = plugin;
        this.server = server;
        this.logger = logger;
        this.dataFolder = dataFolder;
    }

    @Override
    public Collection<NetworkPlayer> players() {
        List<NetworkPlayer> list = new ArrayList<>();
        for (Player player : server.getAllPlayers()) {
            list.add(new VelocityPlayer(player));
        }
        return list;
    }

    @Override
    public Optional<NetworkPlayer> player(UUID uuid) {
        return server.getPlayer(uuid).map(VelocityPlayer::new);
    }

    @Override
    public Optional<NetworkPlayer> player(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return server.getPlayer(name).map(VelocityPlayer::new);
    }

    @Override
    public Collection<String> serverNames() {
        List<String> names = new ArrayList<>();
        for (RegisteredServer registered : server.getAllServers()) {
            names.add(registered.getServerInfo().getName().toLowerCase(Locale.ROOT));
        }
        return names;
    }

    @Override
    public void broadcast(Component component) {
        for (Player player : server.getAllPlayers()) {
            player.sendMessage(component);
        }
    }

    @Override
    public void broadcast(Component component, Predicate<NetworkPlayer> filter) {
        for (Player player : server.getAllPlayers()) {
            if (filter.test(new VelocityPlayer(player))) {
                player.sendMessage(component);
            }
        }
    }

    @Override
    public void log(String message) {
        logger.info(message);
    }

    @Override
    public void logError(String message, Throwable throwable) {
        logger.error(message, throwable);
    }

    @Override
    public void runAsync(Runnable task) {
        server.getScheduler().buildTask(plugin, task).schedule();
    }

    @Override
    public void runSync(Runnable task) {
        server.getScheduler().buildTask(plugin, task).schedule();
    }

    @Override
    public void runLater(Runnable task, long ticks) {
        server.getScheduler().buildTask(plugin, task).delay(ticks * 50L, TimeUnit.MILLISECONDS).schedule();
    }

    @Override
    public Path dataFolder() {
        return dataFolder;
    }

    @Override
    public void registerChannel(String channel) {
        ChannelIdentifier identifier = MinecraftChannelIdentifier.from(channel);
        identifiers.put(channel, identifier);
        server.getChannelRegistrar().register(identifier);
    }

    @Override
    public boolean sendPluginMessage(String serverName, String channel, byte[] data) {
        ChannelIdentifier identifier = identifiers.get(channel);
        if (identifier == null) {
            return false;
        }
        Optional<RegisteredServer> target = server.getServer(serverName);
        if (target.isEmpty()) {
            return false;
        }
        return target.get().sendPluginMessage(identifier, data);
    }

    @Override
    public void listenChannel(String channel, PluginMessageHandler handler) {
        handlers.put(channel, handler);
    }

    public String channelId(String channel) {
        ChannelIdentifier identifier = identifiers.get(channel);
        return identifier == null ? channel : identifier.getId();
    }

    public void dispatchPluginMessage(String channel, byte[] data, String serverName) {
        PluginMessageHandler handler = handlers.get(channel);
        if (handler != null) {
            handler.onPluginMessage(serverName, data);
        }
    }
}
