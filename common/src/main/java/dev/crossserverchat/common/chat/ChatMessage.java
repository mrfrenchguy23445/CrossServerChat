package dev.crossserverchat.common.chat;

import java.util.UUID;

/**
 * A single chat message travelling across the network.
 */
public record ChatMessage(
        UUID senderId,
        String playerName,
        String server,
        String channelId,
        String message,
        long timestamp
) {
}
