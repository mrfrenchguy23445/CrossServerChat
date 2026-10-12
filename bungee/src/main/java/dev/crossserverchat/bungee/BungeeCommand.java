package dev.crossserverchat.bungee;

import dev.crossserverchat.common.CrossChatCore;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.TabExecutor;

/**
 * {@code /crossserverchat} (and aliases) for BungeeCord.
 */
public final class BungeeCommand extends Command implements TabExecutor {

    private final CrossChatCore core;

    public BungeeCommand(CrossChatCore core, String name, String permission, String... aliases) {
        super(name, permission, aliases);
        this.core = core;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        core.commands().dispatch(new BungeeCommandSource(sender), getName(), args);
    }

    @Override
    public Iterable<String> onTabComplete(CommandSender sender, String[] args) {
        return core.commands().suggest(new BungeeCommandSource(sender), args);
    }
}
