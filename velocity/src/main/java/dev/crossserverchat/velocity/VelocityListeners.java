package dev.crossserverchat.velocity;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.CrossServerChat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All Velocity event wiring.
 */
public final class VelocityListeners {

    private final CrossChatCore core;
    private final VelocityNetwork network;
    private final Set<UUID> seen = ConcurrentHashMap.newKeySet();
    private final Map<UUID, String> lastServer = new ConcurrentHashMap<>();

    public VelocityListeners(CrossChatCore core, VelocityNetwork network) {
        this.core = core;
        this.network = network;
    }

    @Subscribe
    @SuppressWarnings("deprecation")
    public void onChat(PlayerChatEvent event) {
        if (!event.getResult().isAllowed()) {
            return;
        }
        Player player = event.getPlayer();
        if (core.chat().handleChat(new VelocityPlayer(player), event.getMessage())) {
            event.setResult(PlayerChatEvent.ChatResult.denied());
        }
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        Player player = event.getPlayer();
        String to = event.getServer().getServerInfo().getName().toLowerCase(Locale.ROOT);
        lastServer.put(player.getUniqueId(), to);
        if (event.getPreviousServer().isPresent()) {
            String from = event.getPreviousServer().get().getServerInfo().getName().toLowerCase(Locale.ROOT);
            core.events().switched(new VelocityPlayer(player), from, to);
        } else {
            core.events().join(new VelocityPlayer(player));
        }
        seen.add(player.getUniqueId());
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        Player player = event.getPlayer();
        String server = lastServer.remove(player.getUniqueId());
        if (seen.remove(player.getUniqueId())) {
            core.events().leave(new VelocityPlayer(player), server);
        }
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!CrossServerChat.MESSAGE_CHANNEL.equals(event.getIdentifier().getId())) {
            return;
        }
        String server = "unknown";
        if (event.getSource() instanceof ServerConnection connection) {
            server = connection.getServerInfo().getName().toLowerCase(Locale.ROOT);
        } else if (event.getSource() instanceof Player player) {
            server = player.getCurrentServer()
                    .map(session -> session.getServerInfo().getName().toLowerCase(Locale.ROOT))
                    .orElse("unknown");
        }
        network.dispatchPluginMessage(CrossServerChat.MESSAGE_CHANNEL, event.getData(), server);
        // Do not forward our internal channel any further.
        event.setResult(PluginMessageEvent.ForwardResult.handled());
    }
}
