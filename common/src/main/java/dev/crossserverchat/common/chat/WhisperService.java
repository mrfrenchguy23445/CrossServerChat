package dev.crossserverchat.common.chat;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.Permissions;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.platform.CommandSource;
import dev.crossserverchat.common.platform.NetworkPlayer;
import dev.crossserverchat.common.text.Placeholders;
import dev.crossserverchat.common.text.Text;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;

/**
 * Private messaging with reply and social-spy support.
 */
public final class WhisperService {

    private final CrossChatCore core;
    private final java.util.Map<UUID, UUID> lastPartner = new ConcurrentHashMap<>();

    public WhisperService(CrossChatCore core) {
        this.core = core;
    }

    public void whisper(CommandSource source, String targetName, String message) {
        Config config = core.config();
        NetworkPlayer sender = source.player().orElse(null);
        UUID senderId = sender != null ? sender.uuid() : null;
        String senderServer = sender != null ? sender.serverName() : "proxy";

        Optional<NetworkPlayer> targetOpt = core.network().player(targetName);
        if (targetOpt.isEmpty()) {
            source.sendMessage(core.messages().component("whisper.no-player",
                    config.whisper().errorNoPlayer(), Placeholders.create().set("target", targetName)));
            return;
        }
        NetworkPlayer target = targetOpt.get();
        if (sender != null && target.uuid().equals(sender.uuid())) {
            source.sendMessage(core.messages().component("whisper.self",
                    config.whisper().errorSelf(), Placeholders.create()));
            return;
        }
        if (sender != null && core.preferences().isIgnoring(target.uuid(), sender.uuid())) {
            source.sendMessage(core.messages().component("whisper.ignored",
                    "%plugin-prefix%&cThat player is ignoring you.",
                    Placeholders.create().set("receiver", target.name())));
            return;
        }

        Placeholders base = Placeholders.create()
                .set("sender", source.name())
                .set("receiver", target.name())
                .set("message", Text.escape(message, false, false))
                .set("sender_server", senderServer)
                .set("receiver_server", target.serverName());

        Component toSender = Text.parse(base.apply(config.whisper().sendFormat()));
        Component toTarget = Text.parse(base.apply(config.whisper().receiveFormat()));

        source.sendMessage(toSender);
        if (sender == null) {
            core.network().log("[Whisper] " + source.name() + " -> " + target.name() + ": " + message);
        }
        target.sendMessage(toTarget);

        if (sender != null) {
            lastPartner.put(sender.uuid(), target.uuid());
            lastPartner.put(target.uuid(), sender.uuid());
        }
        core.chatLogger().log("[MSG] " + source.name() + " -> " + target.name() + ": " + message);

        // Social spy
        Placeholders spy = Placeholders.create()
                .set("sender", source.name())
                .set("receiver", target.name())
                .set("message", Text.escape(message, false, false));
        Component spyComponent = Text.parse(spy.apply(config.whisper().socialSpyFormat()));
        for (NetworkPlayer watcher : core.network().players()) {
            if (sender != null && watcher.uuid().equals(sender.uuid())) {
                continue;
            }
            if (watcher.uuid().equals(target.uuid())) {
                continue;
            }
            if (core.preferences().isSocialSpy(watcher.uuid()) && watcher.hasPermission(Permissions.COMMAND_SPY)) {
                watcher.sendMessage(spyComponent);
            }
        }
    }

    public void reply(CommandSource source, String message) {
        NetworkPlayer sender = source.player().orElse(null);
        if (sender == null) {
            source.sendMessage(core.messages().component("command.must-be-player",
                    "%plugin-prefix% &cYou must be a player to do that.", Placeholders.create()));
            return;
        }
        UUID partner = lastPartner.get(sender.uuid());
        if (partner == null) {
            source.sendMessage(core.messages().component("whisper.no-reply",
                    "%plugin-prefix% &cYou have nobody to reply to.", Placeholders.create()));
            return;
        }
        Optional<NetworkPlayer> target = core.network().player(partner);
        if (target.isEmpty()) {
            source.sendMessage(core.messages().component("whisper.no-player",
                    core.config().whisper().errorNoPlayer(), Placeholders.create()));
            return;
        }
        whisper(source, target.get().name(), message);
    }
}
