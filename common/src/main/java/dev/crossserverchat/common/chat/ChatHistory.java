package dev.crossserverchat.common.chat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.kyori.adventure.text.Component;

/**
 * A bounded ring buffer of recently rendered chat messages.
 */
public final class ChatHistory {

    private final int max;
    private final Deque<Component> recent = new ArrayDeque<>();

    public ChatHistory(int max) {
        this.max = Math.max(1, max);
    }

    public synchronized void add(Component component) {
        recent.addLast(component);
        while (recent.size() > max) {
            recent.removeFirst();
        }
    }

    /** The most recent {@code amount} messages, oldest first. */
    public synchronized List<Component> recent(int amount) {
        if (recent.isEmpty()) {
            return new ArrayList<>();
        }
        int wanted = Math.max(1, Math.min(amount, recent.size()));
        List<Component> all = new ArrayList<>(recent);
        return new ArrayList<>(all.subList(all.size() - wanted, all.size()));
    }

    public synchronized int size() {
        return recent.size();
    }

    public synchronized void clear() {
        recent.clear();
    }
}
