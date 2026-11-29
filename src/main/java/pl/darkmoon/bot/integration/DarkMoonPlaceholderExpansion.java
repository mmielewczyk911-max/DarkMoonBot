package pl.darkmoon.bot.integration;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.BotData;

/**
 * Integracja PlaceholderAPI dla pluginu DarkMoonBot.
 * Obsługiwane placeholdery:
 * - %darkmoonbot_count%
 * - %darkmoonbot_active_count%
 * - %darkmoonbot_name% / %darkmoonbot_name_<id>%
 * - %darkmoonbot_behavior% / %darkmoonbot_behavior_<id>%
 * - %darkmoonbot_world% / %darkmoonbot_world_<id>%
 * - %darkmoonbot_status% / %darkmoonbot_status_<id>%
 */
public final class DarkMoonPlaceholderExpansion extends PlaceholderExpansion {

    private final DarkMoonBotPlugin plugin;

    public DarkMoonPlaceholderExpansion(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "darkmoonbot";
    }

    @Override
    public @NotNull String getAuthor() {
        return "DarkMoon";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        String key = params.toLowerCase();

        if (key.equals("count")) {
            return String.valueOf(plugin.getBotManager().getBotCount());
        }
        if (key.equals("active_count")) {
            return String.valueOf(plugin.getBotManager().getSpawnedCount());
        }

        if (key.equals("name")) {
            BotData bot = resolveContextBot(player, null);
            return bot != null ? bot.getDisplayName() : "Brak";
        }
        if (key.startsWith("name_")) {
            BotData bot = resolveContextBot(player, params.substring(5));
            return bot != null ? bot.getDisplayName() : "Brak";
        }

        if (key.equals("behavior")) {
            BotData bot = resolveContextBot(player, null);
            return bot != null ? bot.getBehavior().name() : "BRAK";
        }
        if (key.startsWith("behavior_")) {
            BotData bot = resolveContextBot(player, params.substring(9));
            return bot != null ? bot.getBehavior().name() : "BRAK";
        }

        if (key.equals("world")) {
            BotData bot = resolveContextBot(player, null);
            return bot != null ? bot.getLocation().getWorldName() : "Brak";
        }
        if (key.startsWith("world_")) {
            BotData bot = resolveContextBot(player, params.substring(6));
            return bot != null ? bot.getLocation().getWorldName() : "Brak";
        }

        if (key.equals("status")) {
            BotData bot = resolveContextBot(player, null);
            return formatStatus(bot);
        }
        if (key.startsWith("status_")) {
            BotData bot = resolveContextBot(player, params.substring(7));
            return formatStatus(bot);
        }

        return null;
    }

    private String formatStatus(BotData bot) {
        if (bot == null) {
            return "Nieznany";
        }
        if (!bot.isEnabled()) {
            return "Wyłączony";
        }
        return plugin.getBotManager().isSpawned(bot) ? "Aktywny" : "Oczekujący";
    }

    private BotData resolveContextBot(Player player, String explicitId) {
        if (explicitId != null && !explicitId.isBlank()) {
            return plugin.getBotManager().getBot(explicitId);
        }
        if (player != null) {
            BotData nearest = null;
            double bestDist = Double.MAX_VALUE;
            Location pLoc = player.getLocation();
            for (BotData bot : plugin.getBotManager().getAllBots()) {
                if (!bot.getLocation().getWorldName().equals(pLoc.getWorld().getName())) {
                    continue;
                }
                double dx = bot.getLocation().getX() - pLoc.getX();
                double dy = bot.getLocation().getY() - pLoc.getY();
                double dz = bot.getLocation().getZ() - pLoc.getZ();
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq < bestDist) {
                    bestDist = distSq;
                    nearest = bot;
                }
            }
            if (nearest != null) {
                return nearest;
            }
        }
        return plugin.getBotManager().getAllBots().stream().findFirst().orElse(null);
    }

    public static String applyPlaceholders(Player player, String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return PlaceholderAPI.setPlaceholders(player, input);
    }
}
