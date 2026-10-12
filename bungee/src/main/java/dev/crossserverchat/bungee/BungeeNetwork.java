package dev.crossserverchat.bungee;

import dev.crossserverchat.common.platform.Network;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.platform.PluginMessageHandler;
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
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * {@link Network} implementation for the BungeeCord / Waterfall proxy.
 */
public final class BungeeNetwork implements Network {

    private final Plugin plugin;
    private final ProxyServer proxy;
    private final Path dataFolder;
    private final Map<String, PluginMessageHandler> handlers = new ConcurrentHashMap<>();

    public BungeeNetwork(Plugin plugin) {
        this.plugin = plugin;
        this.proxy = plugin.getProxy();
        this.dataFolder = plugin.getDataFolder().toPath();
    }

    @Override
    public Collection<NetworkPlayer> players() {
        List<NetworkPlayer> list = new ArrayList<>();
        for (ProxiedPlayer player : proxy.getPlayers()) {
            list.add(new BungeePlayer(player));
        }
        return list;
    }

    @Override
    public Optional<NetworkPlayer> player(UUID uuid) {
        ProxiedPlayer player = proxy.getPlayer(uuid);
        return player == null ? Optional.empty() : Optional.of(new BungeePlayer(player));
    }

    @Override
    public Optional<NetworkPlayer> player(String name) {
        if (name == null) {
            return Optional.empty();
        }
        ProxiedPlayer player = proxy.getPlayer(name);
        return player == null ? Optional.empty() : Optional.of(new BungeePlayer(player));
    }

    @Override
    public Collection<String> serverNames() {
        List<String> names = new ArrayList<>();
        for (String name : proxy.getServers().keySet()) {
            names.add(name.toLowerCase(Locale.ROOT));
        }
        return names;
    }

    @Override
    public void broadcast(Component component) {
        for (ProxiedPlayer player : proxy.getPlayers()) {
            player.sendMessage(BungeeText.toBase(component));
        }
    }

    @Override
    public void broadcast(Component component, Predicate<NetworkPlayer> filter) {
        for (ProxiedPlayer player : proxy.getPlayers()) {
            NetworkPlayer wrapped = new BungeePlayer(player);
            if (filter.test(wrapped)) {
                player.sendMessage(BungeeText.toBase(component));
            }
        }
    }

    @Override
    public void log(String message) {
        plugin.getLogger().info(message);
    }

    @Override
    public void logError(String message, Throwable throwable) {
        plugin.getLogger().log(Level.SEVERE, message, throwable);
    }

    @Override
    public void runAsync(Runnable task) {
        proxy.getScheduler().runAsync(plugin, task);
    }

    @Override
    public void runSync(Runnable task) {
        // BungeeCord is thread-safe for chat operations; run on the scheduler.
        proxy.getScheduler().runAsync(plugin, task);
    }

    @Override
    public void runLater(Runnable task, long ticks) {
        proxy.getScheduler().schedule(plugin, task, ticks * 50L, TimeUnit.MILLISECONDS);
    }

    @Override
    public Path dataFolder() {
        return dataFolder;
    }

    @Override
    public void registerChannel(String channel) {
        proxy.registerChannel(channel);
    }

    @Override
    public boolean sendPluginMessage(String serverName, String channel, byte[] data) {
        ServerInfo info = proxy.getServerInfo(serverName);
        if (info == null) {
            return false;
        }
        info.sendData(channel, data);
        return true;
    }

    @Override
    public void listenChannel(String channel, PluginMessageHandler handler) {
        handlers.put(channel, handler);
    }

    /** Called by the plugin-message listener. */
    public void dispatchPluginMessage(String channel, byte[] data, String serverName) {
        PluginMessageHandler handler = handlers.get(channel);
        if (handler != null) {
            handler.onPluginMessage(serverName, data);
        }
    }
}
