package dev.crossserverchat.common.platform;

import java.util.Optional;
import net.kyori.adventure.text.Component;

/**
 * Something that can run a command: either a player or the proxy console.
 */
public interface CommandSource {

    String name();

    boolean isPlayer();

    Optional<NetworkPlayer> player();

    boolean hasPermission(String permission);

    void sendMessage(Component component);

    default NetworkPlayer requirePlayer() {
        return player().orElseThrow(() -> new IllegalStateException("Sender is not a player"));
    }
}
