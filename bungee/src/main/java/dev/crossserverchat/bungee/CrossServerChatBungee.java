package dev.crossserverchat.bungee;

import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.Messages;
import java.util.logging.Level;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * BungeeCord entry point for CrossServerChat.
 */
public final class CrossServerChatBungee extends Plugin {

    private CrossChatCore core;

    @Override
    public void onEnable() {
        try {
            Config config = BungeeConfigLoader.loadConfig(this);
            Messages messages = BungeeConfigLoader.loadMessages(this);

            BungeeNetwork network = new BungeeNetwork(this);
            core = new CrossChatCore(network, "BungeeCord", config, messages);
            core.setReloadHook(() -> core.reload(
                    BungeeConfigLoader.loadConfig(this),
                    BungeeConfigLoader.loadMessages(this)));

            BungeeListeners listeners = new BungeeListeners(core, network);
            getProxy().getPluginManager().registerListener(this, listeners);
            getProxy().getPluginManager().registerCommand(this,
                    new BungeeCommand(core, "crossserverchat", null, "csc", "xsc"));
        } catch (Throwable throwable) {
            getLogger().log(Level.SEVERE, "CrossServerChat failed to enable", throwable);
        }
    }

    @Override
    public void onDisable() {
        if (core != null) {
            core.shutdown();
        }
    }
}
