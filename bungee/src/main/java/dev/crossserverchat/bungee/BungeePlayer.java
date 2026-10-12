package dev.crossserverchat.bungee;

import dev.crossserverchat.common.integration.LuckPermsHook;
import dev.crossserverchat.common.platform.NetworkPlayer;
import java.util.Locale;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;

/**
 * {@link NetworkPlayer} backed by a BungeeCord {@link ProxiedPlayer}.
 */
public final class BungeePlayer implements NetworkPlayer {

    private final ProxiedPlayer player;

    public BungeePlayer(ProxiedPlayer player) {
        this.player = player;
    }

    public ProxiedPlayer handle() {
        return player;
    }

    @Override
    public UUID uuid() {
        return player.getUniqueId();
    }

    @Override
    public String name() {
        return player.getName();
    }

    @Override
    public String serverName() {
        Server server = player.getServer();
        return server == null ? "" : server.getInfo().getName().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public String primaryGroup() {
        return LuckPermsHook.group(player.getUniqueId());
    }

    @Override
    public String prefix() {
        return LuckPermsHook.prefix(player.getUniqueId());
    }

    @Override
    public String suffix() {
        return LuckPermsHook.suffix(player.getUniqueId());
    }

    @Override
    public void sendMessage(Component component) {
        player.sendMessage(BungeeText.toBase(component));
    }

    @Override
    public void sendActionBar(Component component) {
        player.sendMessage(ChatMessageType.ACTION_BAR, BungeeText.toBase(component));
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        return type.cast(player);
    }
}
