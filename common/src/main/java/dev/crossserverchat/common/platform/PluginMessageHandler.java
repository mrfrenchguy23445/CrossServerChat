package dev.crossserverchat.common.platform;

/**
 * Receives raw plugin messages forwarded to the proxy by backend servers.
 */
@FunctionalInterface
public interface PluginMessageHandler {

    /**
     * @param serverName the backend server that sent (or forwarded) the message
     * @param data       the raw payload
     */
    void onPluginMessage(String serverName, byte[] data);
}
