package dev.crossserverchat.common.platform;

import java.util.UUID;
import net.kyori.adventure.text.Component;

/**
 * Platform-agnostic view of a connected player.
 *
 * <p>Implementations wrap a BungeeCord {@code ProxiedPlayer} or a Velocity
 * {@code Player}. All common-module code talks to this interface only.</p>
 */
public interface NetworkPlayer {

    UUID uuid();

    String name();

    /** Lower-case name of the backend server this player is currently on. */
    String serverName();

    boolean hasPermission(String permission);

    /** Primary LuckPerms group, or an empty string when unavailable. */
    default String primaryGroup() {
        return "";
    }

    /** LuckPerms prefix (already parsed/plain), or an empty string. */
    default String prefix() {
        return "";
    }

    /** LuckPerms suffix (already parsed/plain), or an empty string. */
    default String suffix() {
        return "";
    }

    /** Whether the player is currently vanished (proxy-side knowledge). */
    default boolean isVanished() {
        return false;
    }

    void sendMessage(Component component);

    default void sendActionBar(Component component) {
    }

    default void playSound(String key, float volume, float pitch) {
    }

    /** Unwrap the underlying platform player object. */
    <T> T unwrap(Class<T> type);
}
