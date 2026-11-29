package pl.darkmoon.bot.service;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.util.TextUtil;

import java.util.List;
import java.util.UUID;

/**
 * Zarządza hologramami nad głowami botów z użyciem natywnych encji TextDisplay (Paper 26.3).
 */
public final class HologramService {

    private final DarkMoonBotPlugin plugin;
    private final NamespacedKey hologramKey;

    public HologramService(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
        this.hologramKey = new NamespacedKey(plugin, "hologram_bot_id");
    }

    public NamespacedKey getHologramKey() {
        return hologramKey;
    }

    public void spawnOrUpdate(BotData bot, Location botLocation) {
        if (!plugin.getConfigManager().isHologramsEnabled()
                || !bot.isHologramEnabled()
                || !bot.isVisible()
                || bot.getHologramLines().isEmpty()) {
            despawn(bot);
            return;
        }

        World world = botLocation.getWorld();
        if (world == null) {
            return;
        }

        Location holoLoc = botLocation.clone().add(0.0, bot.getHologramYOffset(), 0.0);
        TextDisplay existing = getEntity(bot);
        if (existing != null && existing.isValid()) {
            if (!existing.getWorld().equals(world)) {
                existing.remove();
            } else {
                existing.teleport(holoLoc);
                applyProperties(existing, bot);
                return;
            }
        }

        TextDisplay display = world.spawn(holoLoc, TextDisplay.class, entity -> {
            entity.setPersistent(false);
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setAlignment(TextDisplay.TextAlignment.CENTER);
            entity.setShadowed(true);
            entity.setSeeThrough(false);
            entity.setLineWidth(240);
            entity.setBackgroundColor(plugin.getConfigManager().getHologramBackgroundColor());
            entity.getPersistentDataContainer().set(hologramKey, PersistentDataType.STRING, bot.getId());
            applyProperties(entity, bot);
        });
        bot.setHologramUuid(display.getUniqueId());
    }

    public void reposition(BotData bot, Location botLocation) {
        TextDisplay display = getEntity(bot);
        if (display != null && display.isValid()) {
            Location holoLoc = botLocation.clone().add(0.0, bot.getHologramYOffset(), 0.0);
            display.teleport(holoLoc);
        }
    }

    public void refreshPlaceholders(BotData bot) {
        if (!plugin.getIntegrationManager().isPlaceholderApiEnabled()) {
            return;
        }
        TextDisplay display = getEntity(bot);
        if (display != null && display.isValid()) {
            applyProperties(display, bot);
        }
    }

    public void despawn(BotData bot) {
        TextDisplay display = getEntity(bot);
        if (display != null && display.isValid()) {
            display.remove();
        }
        bot.setHologramUuid(null);
    }

    public void cleanupOrphansInWorld(World world) {
        for (TextDisplay entity : world.getEntitiesByClass(TextDisplay.class)) {
            if (entity.getPersistentDataContainer().has(hologramKey, PersistentDataType.STRING)) {
                entity.remove();
            }
        }
    }

    private TextDisplay getEntity(BotData bot) {
        UUID uuid = bot.getHologramUuid();
        if (uuid == null) {
            return null;
        }
        Entity entity = Bukkit.getEntity(uuid);
        return entity instanceof TextDisplay td ? td : null;
    }

    private void applyProperties(TextDisplay display, BotData bot) {
        List<String> lines = bot.getHologramLines();
        if (lines.isEmpty()) {
            display.text(Component.empty());
            return;
        }

        Player samplePlayer = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (samplePlayer != null && plugin.getIntegrationManager().isPlaceholderApiEnabled()) {
                line = plugin.getIntegrationManager().parsePlaceholders(samplePlayer, line);
            }
            joined.append(line);
            if (i < lines.size() - 1) {
                joined.append("\n");
            }
        }
        display.text(TextUtil.colorize(joined.toString()));
        display.setBackgroundColor(plugin.getConfigManager().getHologramBackgroundColor());
    }
}
