package pl.darkmoon.bot.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.ActionTrigger;
import pl.darkmoon.bot.model.BotAction;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.util.InputValidator;
import pl.darkmoon.bot.util.TextUtil;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wykonuje sekwencje akcji po interakcji gracza z botem z ochroną przed spamem i exploitami.
 */
public final class ActionExecutor {

    private final DarkMoonBotPlugin plugin;
    private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();

    public ActionExecutor(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void handleInteraction(Player player, BotData bot, ActionTrigger trigger) {
        if (!plugin.getConfigManager().isInteractionsEnabled() || !bot.isEnabled()) {
            return;
        }

        String cooldownKey = player.getUniqueId() + ":" + bot.getId();
        long now = System.currentTimeMillis();
        long last = cooldowns.getOrDefault(cooldownKey, 0L);
        if (now - last < plugin.getConfigManager().getInteractionCooldownMs()) {
            return;
        }
        cooldowns.put(cooldownKey, now);

        List<BotAction> actions = bot.getActions();
        if (actions.isEmpty()) {
            return;
        }

        Material held = player.getInventory().getItemInMainHand().getType();

        for (BotAction action : actions) {
            if (action.getTrigger() == ActionTrigger.ITEM_CLICK) {
                if (action.getRequiredItem() != null && held != action.getRequiredItem()) {
                    continue;
                }
            } else if (action.getTrigger() != trigger) {
                continue;
            }
            executeSingle(player, bot, action);
        }
    }

    public void executeSingle(Player player, BotData bot, BotAction action) {
        String raw = applyVariables(player, bot, action.getValue());
        switch (action.getType()) {
            case MESSAGE -> player.sendMessage(TextUtil.colorize(raw));
            case ACTIONBAR -> player.sendActionBar(TextUtil.colorize(raw));
            case TITLE -> {
                String[] parts = raw.split("\\|", 2);
                Component title = TextUtil.colorize(parts[0]);
                Component subtitle = parts.length > 1 ? TextUtil.colorize(parts[1]) : Component.empty();
                Title.Times times = Title.Times.times(
                        Duration.ofMillis(250),
                        Duration.ofSeconds(2),
                        Duration.ofMillis(350)
                );
                player.showTitle(Title.title(title, subtitle, times));
            }
            case PLAYER_COMMAND -> {
                String cmd = raw.startsWith("/") ? raw.substring(1).trim() : raw.trim();
                if (!cmd.isEmpty()) {
                    player.performCommand(cmd);
                }
            }
            case CONSOLE_COMMAND -> {
                String cmd = raw.startsWith("/") ? raw.substring(1).trim() : raw.trim();
                if (InputValidator.isCommandBlocked(cmd, plugin.getConfigManager().getBlockedConsoleCommands())) {
                    plugin.getLogger().warning("Zablokowano niebezpieczną komendę konsoli na bocie "
                            + bot.getId() + ": " + cmd);
                    if (plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermAdmin())) {
                        plugin.getMessageService().send(player, "action-blocked-command",
                                "&cZablokowano niebezpieczną komendę konsoli: &f{command}",
                                Map.of("command", cmd));
                    }
                    return;
                }
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            }
            case TELEPORT -> executeTeleport(player, raw);
            case OPEN_GUI -> {
                if (!plugin.getIntegrationManager().getDeluxeMenusHook().openMenu(player, raw)) {
                    if (plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermEdit())) {
                        plugin.getGuiManager().openBotEditMenu(player, bot);
                    }
                }
            }
            case VELOCITY_SERVER -> {
                if (!plugin.getIntegrationManager().getVelocityHook().connectPlayer(player, raw.trim())) {
                    plugin.getLogger().warning("Nieprawidłowa nazwa serwera Velocity na bocie " + bot.getId() + ": " + raw);
                }
            }
            case SOUND -> playSound(player, raw);
        }
    }

    private void executeTeleport(Player player, String spec) {
        // Format: world,x,y,z[,yaw,pitch]
        String[] parts = spec.split(",");
        if (parts.length < 4) {
            return;
        }
        try {
            World world = Bukkit.getWorld(parts[0].trim());
            if (world == null) {
                return;
            }
            double x = Double.parseDouble(parts[1].trim());
            double y = Double.parseDouble(parts[2].trim());
            double z = Double.parseDouble(parts[3].trim());
            float yaw = parts.length > 4 ? Float.parseFloat(parts[4].trim()) : player.getLocation().getYaw();
            float pitch = parts.length > 5 ? Float.parseFloat(parts[5].trim()) : player.getLocation().getPitch();
            player.teleportAsync(new Location(world, x, y, z, yaw, pitch));
        } catch (NumberFormatException ignored) {
        }
    }

    private void playSound(Player player, String soundName) {
        if (soundName == null || soundName.isBlank()) {
            return;
        }
        String normalized = soundName.trim().toLowerCase(Locale.ROOT).replace("_", ".");
        NamespacedKey key = NamespacedKey.minecraft(normalized);
        Sound sound = Registry.SOUNDS.get(key);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
    }

    private String applyVariables(Player player, BotData bot, String text) {
        if (text == null) {
            return "";
        }
        String replaced = text
                .replace("%player%", player.getName())
                .replace("{player}", player.getName())
                .replace("%bot%", bot.getId())
                .replace("{bot}", bot.getId());
        return plugin.getIntegrationManager().parsePlaceholders(player, replaced);
    }

    public void clearCooldown(UUID playerUuid) {
        String prefix = playerUuid.toString() + ":";
        cooldowns.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
