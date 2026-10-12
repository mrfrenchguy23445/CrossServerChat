package dev.crossserverchat.common.moderation;

import dev.crossserverchat.common.config.FilterAction;
import dev.crossserverchat.common.config.FilterDefinition;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Applies the configured regex/text filters to a chat message.
 */
public final class TextFilter {

    private final List<FilterDefinition> definitions;

    public TextFilter(List<FilterDefinition> definitions) {
        this.definitions = definitions;
    }

    public FilterResult apply(String input) {
        String text = input;
        String lastRuleId = null;
        String lastBlockMessage = null;
        boolean lastNotify = false;

        for (FilterDefinition definition : definitions) {
            if (!definition.enabled()) {
                continue;
            }
            boolean matched = matches(definition.patterns(), text);
            if (!matched) {
                continue;
            }
            lastRuleId = definition.id();
            lastBlockMessage = definition.blockMessage();
            lastNotify = definition.notifyStaff();
            if (definition.action() == FilterAction.BLOCK) {
                return FilterResult.blocked(definition.id(), definition.blockMessage(), definition.notifyStaff());
            }
            if (definition.action() == FilterAction.REPLACE) {
                text = replace(definition.patterns(), text, definition.replacement());
            }
        }

        if (lastRuleId != null && !text.equals(input)) {
            return FilterResult.replaced(text, lastRuleId);
        }
        return FilterResult.pass(text);
    }

    private static boolean matches(List<Pattern> patterns, String text) {
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    private static String replace(List<Pattern> patterns, String text, String replacement) {
        String out = text;
        String safe = java.util.regex.Matcher.quoteReplacement(replacement == null ? "" : replacement);
        for (Pattern pattern : patterns) {
            out = pattern.matcher(out).replaceAll(safe);
        }
        return out;
    }
}
