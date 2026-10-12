package dev.crossserverchat.bungee;

import dev.crossserverchat.common.platform.CommandSource;
import dev.crossserverchat.common.platform.NetworkPlayer;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;

/**
 * {@link CommandSource} backed by a BungeeCord {@link CommandSender}.
 */
public final class BungeeCommandSource implements CommandSource {

    private final CommandSender sender;

    public BungeeCommandSource(CommandSender sender) {
        this.sender = sender;
    }

    @Override
    public String name() {
        return sender.getName();
    }

    @Override
    public boolean isPlayer() {
        return sender instanceof ProxiedPlayer;
    }

    @Override
    public Optional<NetworkPlayer> player() {
        return sender instanceof ProxiedPlayer proxied
                ? Optional.of(new BungeePlayer(proxied))
                : Optional.empty();
    }

    @Override
    public boolean hasPermission(String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public void sendMessage(Component component) {
        sender.sendMessage(BungeeText.toBase(component));
    }
}
