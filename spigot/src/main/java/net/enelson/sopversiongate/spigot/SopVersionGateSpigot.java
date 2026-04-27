package net.enelson.sopversiongate.spigot;

import net.enelson.sopversiongate.common.NotifyPayload;
import net.enelson.sopversiongate.common.SopVersionGateChannels;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.lang.reflect.Method;

public final class SopVersionGateSpigot extends JavaPlugin implements PluginMessageListener, CommandExecutor {
    private Method placeholderMethod;
    private String channelName;
    private String messagePlaceholderFormat;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupPlaceholderApi();
        reloadLocalConfig();
        if (getCommand("sopversiongate") != null) {
            getCommand("sopversiongate").setExecutor(this);
        }
    }

    @Override
    public void onDisable() {
        unregisterChannels();
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!this.channelName.equalsIgnoreCase(channel)) {
            return;
        }

        try {
            NotifyPayload payload = NotifyPayload.fromBytes(message);
            Player target = Bukkit.getPlayer(payload.getPlayerUniqueId());
            if (target == null || !target.isOnline()) {
                return;
            }
            target.sendMessage(buildLocalizedMessage(target, payload));
        } catch (Exception exception) {
            getLogger().warning("Failed to handle version gate payload: " + exception.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sopversiongate.admin")) {
            sender.sendMessage(color(getConfig().getString("messages.no-permission", "&cNo permission.")));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            setupPlaceholderApi();
            reloadLocalConfig();
            sender.sendMessage(color(getConfig().getString("messages.reloaded", "&aSopVersionGateSpigot reloaded.")));
            return true;
        }

        sender.sendMessage(color("&e/sopversiongate reload"));
        return true;
    }

    private void reloadLocalConfig() {
        unregisterChannels();
        this.channelName = getConfig().getString("settings.plugin-message-channel", SopVersionGateChannels.NOTIFY_CHANNEL);
        this.messagePlaceholderFormat = getConfig().getString("settings.message-placeholder-format", "%soplocales_%message_key%%");
        getServer().getMessenger().registerIncomingPluginChannel(this, this.channelName, this);
    }

    private void unregisterChannels() {
        if (this.channelName != null) {
            getServer().getMessenger().unregisterIncomingPluginChannel(this, this.channelName, this);
        } else {
            getServer().getMessenger().unregisterIncomingPluginChannel(this);
        }
    }

    private String buildLocalizedMessage(Player player, NotifyPayload payload) {
        String raw = this.messagePlaceholderFormat.replace("%message_key%", payload.getMessageKey());
        String resolved = resolvePlaceholders(player, raw);
        resolved = applyPayloadReplacements(resolved, payload);
        resolved = resolvePlaceholders(player, resolved);
        resolved = applyPayloadReplacements(resolved, payload);
        return color(resolved);
    }

    private String applyPayloadReplacements(String input, NotifyPayload payload) {
        String message = input == null ? "" : input;
        message = message.replace("%target_server%", payload.getTargetServer());
        message = message.replace("%target_display_name%", payload.getTargetDisplayName());
        message = message.replace("%player_version%", payload.getPlayerVersion());
        message = message.replace("%mode%", payload.getMode());
        message = message.replace("%min_version%", payload.getMinVersion());
        message = message.replace("%max_version%", payload.getMaxVersion());
        message = message.replace("%allowed_versions%", payload.getAllowedVersions());
        return message;
    }

    public String resolvePlaceholders(Player player, String input) {
        if (player == null || input == null || input.isEmpty() || this.placeholderMethod == null) {
            return input;
        }
        try {
            Object resolved = this.placeholderMethod.invoke(null, player, input);
            return resolved instanceof String ? (String) resolved : input;
        } catch (Throwable ignored) {
            return input;
        }
    }

    private void setupPlaceholderApi() {
        Plugin placeholderApi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (placeholderApi == null || !placeholderApi.isEnabled()) {
            this.placeholderMethod = null;
            return;
        }

        try {
            Class<?> placeholderApiClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            this.placeholderMethod = placeholderApiClass.getMethod("setPlaceholders", Player.class, String.class);
            getLogger().info("Hooked into PlaceholderAPI.");
        } catch (Throwable throwable) {
            this.placeholderMethod = null;
            getLogger().warning("Failed to hook PlaceholderAPI: " + throwable.getMessage());
        }
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }
}
