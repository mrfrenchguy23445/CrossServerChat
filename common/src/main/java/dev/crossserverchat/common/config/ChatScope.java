package dev.crossserverchat.common.config;

/**
 * Determines who receives a message sent on a channel.
 */
public enum ChatScope {
    /** Every connected server that is not isolated. */
    GLOBAL,
    /** Only servers inside the channel's configured group. */
    GROUP,
    /** Only the sender's own server. */
    SERVER
}
