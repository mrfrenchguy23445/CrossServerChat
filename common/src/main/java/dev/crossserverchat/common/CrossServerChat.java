package dev.crossserverchat.common;

/**
 * Shared constants for the CrossServerChat plugin.
 */
public final class CrossServerChat {

    /** The name shown in plugin listings and messages. */
    public static final String NAME = "CrossServerChat";

    /** Plugin id used by platforms (lowercase, no spaces). */
    public static final String ID = "crossserverchat";

    /** Internal plugin-messaging channel used for proxy &lt;-&gt; backend transport. */
    public static final String MESSAGE_CHANNEL = "crossserverchat:main";

    /** Legacy BungeeCord channel name (server -&gt; proxy forwarding). */
    public static final String LEGACY_CHANNEL = "BungeeCord";

    private CrossServerChat() {
    }
}
