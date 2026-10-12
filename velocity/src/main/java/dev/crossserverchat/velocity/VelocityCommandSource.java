package dev.crossserverchat.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import dev.crossserverchat.common.platform.NetworkPlayer;
import java.util.Optional;
import net.kyori.adventure.text.Component;

/**
 * {@link dev.crossserverchat.common.platform.CommandSource} backed by a
 * Velocity {@link CommandSource}.
 */
public final class VelocityCommandSource implements dev.crossserverchat.common.platform.CommandSource {

    private final CommandSource source;

    public VelocityCommandSource(CommandSource source) {
        this.source = source;
    }

    @Override
    public String name() {
        return source instanceof Player player ? player.getUsername() : "Console";
    }

    @Override
    public boolean isPlayer() {
        return source instanceof Player;
    }

    @Override
    public Optional<NetworkPlayer> player() {
        return source instanceof Player player
                ? Optional.of(new VelocityPlayer(player))
                : Optional.empty();
    }

    @Override
    public boolean hasPermission(String permission) {
        return source.hasPermission(permission);
    }

    @Override
    public void sendMessage(Component component) {
        source.sendMessage(component);
    }
}
