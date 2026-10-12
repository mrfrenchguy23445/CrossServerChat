package dev.crossserverchat.common.integration;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

/**
 * Fire-and-forget Discord webhook sender (no external dependencies).
 */
public final class DiscordWebhook {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final boolean enabled;
    private final String url;
    private final String username;
    private final String avatar;
    private final boolean embed;
    private final int color;

    public DiscordWebhook(boolean enabled, String url, String username, String avatar,
                          boolean embed, String colorHex) {
        this.enabled = enabled && url != null && !url.isBlank();
        this.url = url;
        this.username = username == null || username.isBlank() ? "CrossServerChat" : username;
        this.avatar = avatar == null ? "" : avatar;
        this.embed = embed;
        this.color = parseColor(colorHex);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void send(String content, String embedTitle) {
        if (!enabled || content == null || content.isBlank()) {
            return;
        }
        String body;
        if (embed) {
            StringBuilder sb = new StringBuilder(256);
            sb.append("{\"username\":\"").append(json(username)).append("\",");
            if (!avatar.isBlank()) {
                sb.append("\"avatar_url\":\"").append(json(avatar)).append("\",");
            }
            sb.append("\"embeds\":[{");
            if (embedTitle != null && !embedTitle.isBlank()) {
                sb.append("\"title\":\"").append(json(truncate(embedTitle, 250))).append("\",");
            }
            sb.append("\"description\":\"").append(json(truncate(content, 4000))).append("\",");
            sb.append("\"color\":").append(color);
            sb.append("}]}");
            body = sb.toString();
        } else {
            StringBuilder sb = new StringBuilder(160);
            sb.append("{\"username\":\"").append(json(username)).append("\",");
            if (!avatar.isBlank()) {
                sb.append("\"avatar_url\":\"").append(json(avatar)).append("\",");
            }
            sb.append("\"content\":\"").append(json(truncate(content, 2000))).append("\"}");
            body = sb.toString();
        }
        post(body);
    }

    private void post(String body) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            client.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                    .exceptionally(ignored -> null);
        } catch (IllegalArgumentException ignored) {
            // malformed URL
        }
    }

    private static int parseColor(String hex) {
        if (hex == null || hex.isBlank()) {
            return 0x7B61FF;
        }
        String cleaned = hex.startsWith("#") ? hex.substring(1) : hex;
        try {
            return Integer.parseInt(cleaned, 16) & 0xFFFFFF;
        } catch (NumberFormatException ex) {
            return 0x7B61FF;
        }
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private static String json(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
