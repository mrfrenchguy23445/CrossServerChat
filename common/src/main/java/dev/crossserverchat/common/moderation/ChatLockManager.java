package dev.crossserverchat.common.moderation;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime chat locks (per-server or network-wide).
 */
public final class ChatLockManager {

    private volatile boolean allLocked = false;
    private final Set<String> lockedServers = ConcurrentHashMap.newKeySet();

    public boolean isAllLocked() {
        return allLocked;
    }

    public boolean isLocked(String server) {
        if (allLocked) {
            return true;
        }
        return server != null && lockedServers.contains(server.toLowerCase(Locale.ROOT));
    }

    public void lock(String server) {
        if (server != null) {
            lockedServers.add(server.toLowerCase(Locale.ROOT));
        }
    }

    public void unlock(String server) {
        if (server != null) {
            lockedServers.remove(server.toLowerCase(Locale.ROOT));
        }
    }

    public void lockAll() {
        allLocked = true;
    }

    public void unlockAll() {
        allLocked = false;
        lockedServers.clear();
    }

    public Set<String> lockedServers() {
        return new LinkedHashSet<>(lockedServers);
    }
}
