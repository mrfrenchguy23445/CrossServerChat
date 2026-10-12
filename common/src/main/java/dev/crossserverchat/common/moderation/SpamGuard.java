package dev.crossserverchat.common.moderation;

import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Detects duplicate messages, shouting and message flooding.
 */
public final class SpamGuard {

    private record Stamp(String message, long time) {
    }

    private final Map<UUID, Deque<Stamp>> history = new ConcurrentHashMap<>();

    public enum Verdict {
        OK,
        DUPLICATE,
        FLOODING,
        CAPS
    }

    public Verdict check(UUID player, String message, int duplicateWindowSeconds,
                         boolean duplicateBlock, int rateMax, int rateWindowSeconds,
                         int maxCapsPercent, int minLengthForCaps) {
        long now = System.currentTimeMillis();
        Deque<Stamp> stamps = history.computeIfAbsent(player, k -> new ConcurrentLinkedDeque<>());

        // Flooding
        if (rateMax > 0 && rateWindowSeconds > 0) {
            long window = rateWindowSeconds * 1000L;
            long count = 0L;
            for (Stamp stamp : stamps) {
                if (now - stamp.time() <= window) {
                    count++;
                }
            }
            if (count >= rateMax) {
                return Verdict.FLOODING;
            }
        }

        // Duplicate
        if (duplicateBlock && duplicateWindowSeconds > 0) {
            for (Stamp stamp : stamps) {
                if (now - stamp.time() <= duplicateWindowSeconds * 1000L
                        && stamp.message().equalsIgnoreCase(message.trim())) {
                    return Verdict.DUPLICATE;
                }
            }
        }

        // Caps
        if (maxCapsPercent > 0 && message.length() >= minLengthForCaps) {
            int letters = 0;
            int upper = 0;
            for (char c : message.toCharArray()) {
                if (Character.isLetter(c)) {
                    letters++;
                    if (Character.isUpperCase(c)) {
                        upper++;
                    }
                }
            }
            if (letters > 0 && (upper * 100 / letters) >= maxCapsPercent) {
                return Verdict.CAPS;
            }
        }

        stamps.addLast(new Stamp(message.trim().toLowerCase(Locale.ROOT), now));
        long cutoff = now - Math.max(duplicateWindowSeconds, rateWindowSeconds) * 1000L - 5000L;
        while (!stamps.isEmpty() && stamps.peekFirst().time() < cutoff) {
            stamps.removeFirst();
        }
        return Verdict.OK;
    }

    public void reset(UUID player) {
        history.remove(player);
    }
}
