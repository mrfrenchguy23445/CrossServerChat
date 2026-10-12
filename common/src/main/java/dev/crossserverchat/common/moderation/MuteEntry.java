package dev.crossserverchat.common.moderation;

import java.util.UUID;

/**
 * A proxy-wide mute. {@code expiresAt <= 0} means permanent.
 */
public record MuteEntry(UUID uuid, String name, long expiresAt, String by, String reason) {

    public boolean permanent() {
        return expiresAt <= 0L;
    }

    public boolean expired() {
        return !permanent() && System.currentTimeMillis() >= expiresAt;
    }

    public long remainingMillis() {
        return permanent() ? -1L : Math.max(0L, expiresAt - System.currentTimeMillis());
    }

    public String remainingText() {
        if (permanent()) {
            return "permanent";
        }
        long total = remainingMillis() / 1000L;
        long hours = total / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }
}
