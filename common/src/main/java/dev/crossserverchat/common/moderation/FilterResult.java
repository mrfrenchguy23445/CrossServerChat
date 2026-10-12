package dev.crossserverchat.common.moderation;

/**
 * Outcome of running the chat filters over a message.
 *
 * @param blocked     whether the message should be cancelled entirely
 * @param text        the (possibly rewritten) message text
 * @param ruleId      id of the rule that matched, or {@code null}
 * @param blockMessage message to show the sender when blocked
 * @param notifyStaff  whether staff should be alerted about the block
 */
public record FilterResult(boolean blocked, String text, String ruleId, String blockMessage, boolean notifyStaff) {

    public static FilterResult pass(String text) {
        return new FilterResult(false, text, null, null, false);
    }

    public static FilterResult blocked(String ruleId, String blockMessage, boolean notifyStaff) {
        return new FilterResult(true, null, ruleId, blockMessage, notifyStaff);
    }

    public static FilterResult replaced(String text, String ruleId) {
        return new FilterResult(false, text, ruleId, null, false);
    }
}
