package dev.crossserverchat.common.config;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A regex/text based chat filter.
 */
public record FilterDefinition(
        String id,
        boolean enabled,
        FilterAction action,
        String replacement,
        String blockMessage,
        boolean notifyStaff,
        List<Pattern> patterns
) {
}
