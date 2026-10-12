package dev.crossserverchat.common.platform;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;

/**
 * Platform-agnostic view of the proxy network. Implemented by the BungeeCord
 * and Velocity modules.
 */
public interface Network {

    Collection<NetworkPlayer> players();

    Optional<NetworkPlayer> player(UUID uuid);

    Optional<NetworkPlayer> player(String name);

    /** Names of every backend server registered with the proxy. */
    Collection<String> serverNames();

    void broadcast(Component component);

    void broadcast(Component component, Predicate<NetworkPlayer> filter);

    void log(String message);

    void logError(String message, Throwable throwable);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    /** Run a task later on the main thread (1 tick = 50ms). */
    void runLater(Runnable task, long ticks);

    Path dataFolder();

    // ------------------------------------------------------------------
    // Plugin messaging (the cross-server transport)
    // ------------------------------------------------------------------

    /** Register an outgoing channel so the proxy will forward it to backends. */
    void registerChannel(String channel);

    /** Send raw bytes to a named backend server over a channel. */
    boolean sendPluginMessage(String serverName, String channel, byte[] data);

    /** Register a listener for a channel that backend servers send to the proxy. */
    void listenChannel(String channel, PluginMessageHandler handler);
}
