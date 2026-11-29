package pl.darkmoon.bot.config;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.util.TextUtil;

import java.util.Map;

/**
 * Obsługuje komunikaty pluginu pobierane z config.yml wraz z podstawianiem zmiennych.
 */
public final class MessageService {

    private final DarkMoonBotPlugin plugin;

    public MessageService(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public String getRaw(String key, String fallback) {
        return plugin.getConfig().getString("messages." + key, fallback);
    }

    public void send(CommandSender sender, String key, String fallback) {
        send(sender, key, fallback, Map.of());
    }

    public void send(CommandSender sender, String key, String fallback, Map<String, String> placeholders) {
        String prefix = plugin.getConfigManager().getPrefix();
        String message = getRaw(key, fallback);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        Component component = TextUtil.colorize(prefix + message);
        sender.sendMessage(component);
    }

    public void sendDirect(CommandSender sender, String formattedText) {
        String prefix = plugin.getConfigManager().getPrefix();
        sender.sendMessage(TextUtil.colorize(prefix + formattedText));
    }

    public void sendRaw(CommandSender sender, String formattedText) {
        sender.sendMessage(TextUtil.colorize(formattedText));
    }
}
