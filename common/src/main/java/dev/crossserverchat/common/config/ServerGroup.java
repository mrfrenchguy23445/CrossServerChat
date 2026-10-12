package dev.crossserverchat.common.config;

import java.util.Set;

/**
 * A set of backend servers that share a private chat channel.
 */
public record ServerGroup(String id, Set<String> servers) {

    public boolean contains(String server) {
        return server != null && servers.contains(server.toLowerCase());
    }
}
