package pl.darkmoon.bot.integration;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.bukkit.entity.Player;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.util.InputValidator;

/**
 * Integracja z proxy Velocity/BungeeCord poprzez kanał plugin messaging "BungeeCord".
 */
public final class VelocityHook {

    public static final String CHANNEL = "BungeeCord";
    private final DarkMoonBotPlugin plugin;

    public VelocityHook(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        if (!plugin.getServer().getMessenger().isOutgoingChannelRegistered(plugin, CHANNEL)) {
            plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        }
    }

    public void unregister() {
        if (plugin.getServer().getMessenger().isOutgoingChannelRegistered(plugin, CHANNEL)) {
            plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
        }
    }

    public boolean connectPlayer(Player player, String targetServer) {
        if (!InputValidator.isValidServerName(targetServer)) {
            return false;
        }
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(targetServer);
        player.sendPluginMessage(plugin, CHANNEL, out.toByteArray());
        return true;
    }
}
