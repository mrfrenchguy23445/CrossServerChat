package dev.crossserverchat.velocity;

import dev.crossserverchat.common.integration.LuckPermsHook;
import dev.crossserverchat.common.platform.NetworkPlayer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import java.util.Locale;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;

/**
 * {@link NetworkPlayer} backed by a Velocity {@link Player}.
 */
public final class VelocityPlayer implements NetworkPlayer {

    private final Player player;

    public VelocityPlayer(Player player) {
        this.player = player;
    }

    public Player handle() {
        return player;
    }

    @Override
    public UUID uuid() {
        return player.getUniqueId();
    }

    @Override
    public String name() {
        return player.getUsername();
    }

    @Override
    public String serverName() {
        return player.getCurrentServer()
                .map(ServerConnection::getServerInfo)
                .map(info -> info.getName().toLowerCase(Locale.ROOT))
                .orElse("");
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
        player.sendMessage(component);
    }

    @Override
    public void sendActionBar(Component component) {
        player.sendActionBar(component);
    }

    @Override
    public void playSound(String key, float volume, float pitch) {
        try {
            player.playSound(Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch));
        } catch (Throwable ignored) {
            // invalid sound key - ignore
        }
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        return type.cast(player);
    }
}
