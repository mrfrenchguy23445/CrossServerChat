package dev.crossserverchat.common.config;

import java.util.List;

/**
 * A named chat channel (global, server-local, staff, a server group's channel, ...).
 */
public record ChannelDefinition(
        String id,
        boolean enabled,
        String permission,
        String format,
        ChatScope scope,
        String group,
        long cooldownMillis,
        boolean logConsole,
        boolean discord,
        String sound,
        List<String> aliases
) {
}
