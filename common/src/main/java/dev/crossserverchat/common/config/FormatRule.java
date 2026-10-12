package dev.crossserverchat.common.config;

/**
 * A permission-gated chat format. Higher priority wins.
 */
public record FormatRule(int priority, String permission, String format, String channel) {

    public boolean matchesChannel(String channelId) {
        return channel == null || channel.isEmpty() || channel.equalsIgnoreCase(channelId);
    }
}
