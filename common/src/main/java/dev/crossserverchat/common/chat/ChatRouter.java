package dev.crossserverchat.common.chat;

import dev.crossserverchat.common.config.ChannelDefinition;
import dev.crossserverchat.common.config.ChatScope;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.ServerGroup;
import dev.crossserverchat.common.platform.Network;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Works out which backend servers should receive a message. This is the
 * "connect and separate" logic: server groups form isolated islands, and
 * separated servers only ever talk to themselves.
 */
public final class ChatRouter {

    private final Network network;

    public ChatRouter(Network network) {
        this.network = network;
    }

    public Set<String> targets(Config config, String senderServer, ChannelDefinition channel) {
        String sender = senderServer == null ? "" : senderServer.toLowerCase(Locale.ROOT);
        Set<String> targets = new LinkedHashSet<>();

        switch (channel.scope()) {
            case SERVER -> targets.add(sender);
            case GROUP -> {
                String groupId = channel.group();
                ServerGroup group = groupId == null || groupId.isEmpty()
                        ? config.groupOf(sender)
                        : group(config, groupId);
                if (group != null) {
                    group.servers().forEach(s -> targets.add(s.toLowerCase(Locale.ROOT)));
                } else {
                    targets.add(sender);
                }
            }
            case GLOBAL -> network.serverNames().forEach(s -> targets.add(s.toLowerCase(Locale.ROOT)));
        }

        // A server that belongs to a group only talks to its group-mates.
        ServerGroup ownGroup = config.groupOf(sender);
        if (ownGroup != null && channel.scope() == ChatScope.GLOBAL) {
            Set<String> members = new LinkedHashSet<>();
            ownGroup.servers().forEach(s -> members.add(s.toLowerCase(Locale.ROOT)));
            targets.removeIf(server -> !members.contains(server));
        }

        // Isolated servers only talk to themselves.
        if (config.isSeparated(sender)) {
            targets.clear();
            targets.add(sender);
        }

        // Do not deliver to separated servers (they are islands).
        targets.removeIf(server -> !server.equals(sender) && config.isSeparated(server));

        // Only deliver to servers that actually exist, plus always the sender.
        targets.removeIf(server -> !network.serverNames().contains(server));
        targets.add(sender);
        return targets;
    }

    private ServerGroup group(Config config, String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        return config.serverGroups().get(id.toLowerCase(Locale.ROOT));
    }
}
