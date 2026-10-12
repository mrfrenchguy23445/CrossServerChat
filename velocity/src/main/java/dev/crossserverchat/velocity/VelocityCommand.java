package dev.crossserverchat.velocity;

import com.velocitypowered.api.command.SimpleCommand;
import dev.crossserverchat.common.CrossChatCore;
import java.util.List;

/**
 * {@code /crossserverchat} (and aliases) for Velocity.
 */
public final class VelocityCommand implements SimpleCommand {

    private final CrossChatCore core;

    public VelocityCommand(CrossChatCore core) {
        this.core = core;
    }

    @Override
    public void execute(Invocation invocation) {
        core.commands().dispatch(
                new VelocityCommandSource(invocation.source()),
                invocation.alias(),
                invocation.arguments());
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        return core.commands().suggest(new VelocityCommandSource(invocation.source()), invocation.arguments());
    }
}
