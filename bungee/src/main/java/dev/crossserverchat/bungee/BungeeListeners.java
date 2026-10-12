package dev.crossserverchat.bungee;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.CrossServerChat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.md_5.bungee.api.connection.Connection;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

/**
 * All BungeeCord event wiring.
 */
public final class BungeeListeners implements Listener {

    private final CrossChatCore core;
    private final BungeeNetwork network;
    private final Set<UUID> seen = ConcurrentHashMap.newKeySet();
    private final Map<UUID, String> lastServer = new ConcurrentHashMap<>();

    public BungeeListeners(CrossChatCore core, BungeeNetwork network) {
        this.core = core;
        this.network = network;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(ChatEvent event) {
        if (event.isCancelled() || event.isCommand()) {
            return;
        }
        Connection sender = event.getSender();
        if (!(sender instanceof ProxiedPlayer player)) {
            return;
        }
        if (core.chat().handleChat(new BungeePlayer(player), event.getMessage())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onServerConnected(ServerConnectedEvent event) {
        ProxiedPlayer player = event.getPlayer();
        String to = event.getServer().getInfo().getName().toLowerCase(Locale.ROOT);
        String from = lastServer.put(player.getUniqueId(), to);
        if (seen.add(player.getUniqueId())) {
            core.events().join(new BungeePlayer(player));
        } else if (from != null && !from.equals(to)) {
            core.events().switched(new BungeePlayer(player), from, to);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onDisconnect(PlayerDisconnectEvent event) {
        ProxiedPlayer player = event.getPlayer();
        String server = lastServer.remove(player.getUniqueId());
        if (seen.remove(player.getUniqueId())) {
            core.events().leave(new BungeePlayer(player), server);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPluginMessage(PluginMessageEvent event) {
        if (!CrossServerChat.MESSAGE_CHANNEL.equals(event.getTag())) {
            return;
        }
        String server = "unknown";
        Connection sender = event.getSender();
        if (sender instanceof Server connection) {
            server = connection.getInfo().getName().toLowerCase(Locale.ROOT);
        } else if (sender instanceof ProxiedPlayer player) {
            Server connection = player.getServer();
            if (connection != null) {
                server = connection.getInfo().getName().toLowerCase(Locale.ROOT);
            }
        }
        network.dispatchPluginMessage(event.getTag(), event.getData(), server);
        // Stop the proxy forwarding our internal channel to the client.
        event.setCancelled(true);
    }
}
