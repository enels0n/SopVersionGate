package net.enelson.sopversiongate.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.enelson.sopversiongate.common.NotifyPayload;
import net.enelson.sopversiongate.common.SopVersionGateChannels;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

@Plugin(
        id = "sopversiongate",
        name = "SopVersionGateVelocity",
        version = "0.0.1-SNAPSHOT",
        authors = {"E_NeLsOn"}
)
public final class SopVersionGateVelocity {
    private final ProxyServer proxyServer;
    private final Logger logger;
    private final Path dataDirectory;
    private final LegacyComponentSerializer legacySerializer = LegacyComponentSerializer.legacyAmpersand();

    private VelocityConfig config;
    private MinecraftChannelIdentifier channelIdentifier;

    @Inject
    public SopVersionGateVelocity(ProxyServer proxyServer, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxyServer = proxyServer;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(com.velocitypowered.api.event.proxy.ProxyInitializeEvent event) {
        this.config = new VelocityConfig(this.dataDirectory, this.logger);
        reload();

        CommandManager commandManager = this.proxyServer.getCommandManager();
        commandManager.register(
                commandManager.metaBuilder("sopversiongate").build(),
                new SopVersionGateVelocityCommand(this)
        );
    }

    @Subscribe(order = PostOrder.LATE)
    public void onServerPreConnect(ServerPreConnectEvent event) {
        if (!event.getResult().isAllowed()) {
            return;
        }

        RegisteredServer target = event.getOriginalServer();
        VersionRule rule = this.config.getRules().get(target.getServerInfo().getName().toLowerCase());
        if (rule == null) {
            return;
        }

        Player player = event.getPlayer();
        ProtocolVersion protocolVersion = player.getProtocolVersion();
        if (rule.isAllowed(protocolVersion)) {
            return;
        }

        event.setResult(ServerPreConnectEvent.ServerResult.denied());
        sendNotify(player, event.getPreviousServer(), rule, protocolVersion);
    }

    public void reload() {
        this.config.reload();
        String configuredChannel = this.config.getChannelName();
        if (configuredChannel == null || configuredChannel.trim().isEmpty()) {
            configuredChannel = SopVersionGateChannels.NOTIFY_CHANNEL;
        }

        if (this.channelIdentifier != null) {
            this.proxyServer.getChannelRegistrar().unregister(this.channelIdentifier);
        }
        this.channelIdentifier = MinecraftChannelIdentifier.from(configuredChannel);
        this.proxyServer.getChannelRegistrar().register(this.channelIdentifier);
    }

    public Component color(String input) {
        return this.legacySerializer.deserialize(input);
    }

    public Logger getLogger() {
        return this.logger;
    }

    public void sendNotify(Player player, RegisteredServer previousServer, VersionRule rule, ProtocolVersion protocolVersion) {
        if (previousServer == null) {
            return;
        }

        String playerVersion = protocolVersion == null ? "Unknown" : protocolVersion.getMostRecentSupportedVersion();
        String minVersion = rule.getMinVersion() == null ? "" : rule.getMinVersion().getVersionIntroducedIn();
        String maxVersion = rule.getMaxVersion() == null ? "" : rule.getMaxVersion().getMostRecentSupportedVersion();

        NotifyPayload payload = new NotifyPayload(
                player.getUniqueId(),
                rule.getMessageKey(),
                rule.getServerName(),
                rule.getDisplayName(),
                playerVersion,
                rule.getMode().name().toLowerCase(),
                minVersion,
                maxVersion,
                rule.getAllowedVersionsDisplay()
        );

        previousServer.sendPluginMessage(this.channelIdentifier, payload.toBytes());
    }

    public Map<String, VersionRule> getRules() {
        return this.config.getRules();
    }
}
