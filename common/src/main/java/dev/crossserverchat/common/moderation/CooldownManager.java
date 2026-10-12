package dev.crossserverchat.common.moderation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple per-player chat cooldowns.
 */
public final class CooldownManager {

    private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();

    public long remainingMillis(UUID uuid, long cooldownMillis) {
        if (cooldownMillis <= 0L) {
            return 0L;
        }
        Long last = lastUse.get(uuid);
        if (last == null) {
            return 0L;
        }
        long elapsed = System.currentTimeMillis() - last;
        return Math.max(0L, cooldownMillis - elapsed);
    }

    public boolean check(UUID uuid, long cooldownMillis) {
        return remainingMillis(uuid, cooldownMillis) <= 0L;
    }

    public void mark(UUID uuid) {
        lastUse.put(uuid, System.currentTimeMillis());
    }

    public void reset(UUID uuid) {
        lastUse.remove(uuid);
    }
}
