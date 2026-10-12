package dev.crossserverchat.common.config;

/**
 * What happens when a chat filter matches a message.
 */
public enum FilterAction {
    /** Do nothing. */
    ALLOW,
    /** Replace the matched text with the configured replacement. */
    REPLACE,
    /** Cancel the whole message. */
    BLOCK
}
