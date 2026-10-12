package dev.crossserverchat.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.crossserverchat.common.CrossChatCore;
import dev.crossserverchat.common.config.Config;
import dev.crossserverchat.common.config.Messages;
import java.nio.file.Path;
import org.slf4j.Logger;

/**
 * Velocity entry point for CrossServerChat.
 */
@Plugin(
        id = "crossserverchat",
        name = "CrossServerChat",
        version = "1.0.0",
        description = "Cross-server chat sync with channels, filters, mutes and Discord.",
        authors = {"CrossServerChat"}
)
public final class CrossServerChatVelocity {

    private final ProxyServer server;
    private final Logger logger;
    private final Path dataDirectory;

    private CrossChatCore core;

    @Inject
    public CrossServerChatVelocity(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        this.server = server;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        try {
            Config config = VelocityConfigLoader.loadConfig(dataDirectory, logger);
            Messages messages = VelocityConfigLoader.loadMessages(dataDirectory, logger);

            VelocityNetwork network = new VelocityNetwork(this, server, logger, dataDirectory);
            core = new CrossChatCore(network, "Velocity", config, messages);
            core.setReloadHook(() -> core.reload(
                    VelocityConfigLoader.loadConfig(dataDirectory, logger),
                    VelocityConfigLoader.loadMessages(dataDirectory, logger)));

            server.getEventManager().register(this, new VelocityListeners(core, network));

            CommandMeta meta = server.getCommandManager().metaBuilder("crossserverchat")
                    .aliases("csc", "xsc")
                    .plugin(this)
                    .build();
            server.getCommandManager().register(meta, new VelocityCommand(core));
        } catch (Throwable throwable) {
            logger.error("CrossServerChat failed to enable", throwable);
        }
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        if (core != null) {
            core.shutdown();
        }
    }
}
