package pl.darkmoon.bot.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.config.ConfigManager;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.BotLocation;
import pl.darkmoon.bot.util.TextUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Zarządza cyklem życia, spawnowaniem, konfiguracją oraz trwałością wszystkich botów DarkMoonBot.
 */
public final class BotManager {

    private final DarkMoonBotPlugin plugin;
    private final NamespacedKey botKey;
    private final Map<String, BotData> bots = new LinkedHashMap<>();

    public BotManager(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
        this.botKey = new NamespacedKey(plugin, "bot_id");
    }

    public NamespacedKey getBotKey() {
        return botKey;
    }

    public void loadBots() {
        despawnAll();
        bots.clear();
        cleanupOrphansAcrossWorlds();
        bots.putAll(plugin.getBotStorage().loadAll());
    }

    public void saveBots() {
        plugin.getBotStorage().saveAll(bots.values());
    }

    public void saveIfDirty() {
        boolean anyDirty = false;
        for (BotData bot : bots.values()) {
            if (bot.isDirty()) {
                anyDirty = true;
                break;
            }
        }
        if (anyDirty) {
            saveBots();
        }
    }

    public BotData createBot(String id, Location location) {
        ConfigManager cfg = plugin.getConfigManager();
        BotData bot = new BotData(id, BotLocation.fromBukkit(location));
        bot.setDisplayName("&b" + id);
        bot.setSkin(id);
        bot.setBehavior(cfg.getDefaultBehavior());
        bot.setLookRange(cfg.getDefaultLookRange());
        bot.setMoveSpeed(cfg.getDefaultMoveSpeed());
        bot.setFollowDistance(cfg.getDefaultFollowDistance());
        bot.setRandomRadius(cfg.getDefaultRandomRadius());
        bot.setAnimation(cfg.getDefaultAnimation());
        bot.setLookAtPlayers(cfg.isDefaultLookAtPlayers());
        bot.setNameVisible(cfg.isDefaultNameVisible());
        bot.setDescription(cfg.getDefaultDescription());
        bot.setHologramYOffset(cfg.getDefaultHologramYOffset());
        bot.getHologramLines().add("&b&l" + id);
        bot.getHologramLines().add("&7Kliknij, aby wejść w interakcję");
        bot.markDirty();

        bots.put(id.toLowerCase(), bot);
        spawnBot(bot);
        saveBots();
        return bot;
    }

    public boolean removeBot(String id) {
        BotData bot = getBot(id);
        if (bot == null) {
            return false;
        }
        despawnBot(bot);
        bots.remove(bot.getId().toLowerCase());
        saveBots();
        return true;
    }

    public BotData getBot(String id) {
        if (id == null) {
            return null;
        }
        return bots.get(id.toLowerCase());
    }

    public BotData getBotByEntity(Entity entity) {
        if (entity == null) {
            return null;
        }
        String botId = entity.getPersistentDataContainer().get(botKey, PersistentDataType.STRING);
        return botId != null ? getBot(botId) : null;
    }

    public Collection<BotData> getAllBots() {
        return Collections.unmodifiableCollection(new ArrayList<>(bots.values()));
    }

    public int getBotCount() {
        return bots.size();
    }

    public int getSpawnedCount() {
        int count = 0;
        for (BotData bot : bots.values()) {
            if (isSpawned(bot)) {
                count++;
            }
        }
        return count;
    }

    public boolean isSpawned(BotData bot) {
        Mannequin entity = getEntity(bot);
        return entity != null && entity.isValid();
    }

    public Mannequin getEntity(BotData bot) {
        UUID uuid = bot.getEntityUuid();
        if (uuid == null) {
            return null;
        }
        Entity entity = Bukkit.getEntity(uuid);
        return entity instanceof Mannequin m ? m : null;
    }

    public void spawnAllEligible() {
        if (!plugin.getConfigManager().isPluginEnabled() || !plugin.getConfigManager().isAutoSpawnOnEnable()) {
            return;
        }
        for (BotData bot : bots.values()) {
            if (shouldBeSpawned(bot)) {
                spawnBot(bot);
            }
        }
    }

    public boolean shouldBeSpawned(BotData bot) {
        if (!plugin.getConfigManager().isPluginEnabled() || !bot.isEnabled() || !bot.isVisible()) {
            return false;
        }
        String worldName = bot.getLocation().getWorldName();
        if (plugin.getConfigManager().isWorldDisabled(worldName)) {
            return false;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return false;
        }
        if (plugin.getConfigManager().isAutoDespawnEmptyWorlds() && world.getPlayerCount() == 0) {
            return false;
        }
        return true;
    }

    public boolean spawnBot(BotData bot) {
        if (!plugin.getConfigManager().isPluginEnabled() || !bot.isEnabled() || !bot.isVisible()) {
            return false;
        }
        Location loc = bot.getLocation().toBukkit();
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        if (plugin.getConfigManager().isWorldDisabled(loc.getWorld().getName())) {
            return false;
        }

        if (!plugin.getConfigManager().isLoadChunkOnSpawn()
                && !loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            return false;
        }

        despawnBot(bot);

        Mannequin mannequin = loc.getWorld().spawn(loc, Mannequin.class, entity -> {
            entity.setPersistent(false);
            entity.setRemoveWhenFarAway(false);
            entity.setInvulnerable(true);
            entity.setSilent(true);
            entity.setImmovable(bot.isImmovable());
            entity.setCollidable(false);
            entity.setCanPickupItems(false);
            entity.getPersistentDataContainer().set(botKey, PersistentDataType.STRING, bot.getId());
            applyVisuals(entity, bot);
        });

        bot.setEntityUuid(mannequin.getUniqueId());
        plugin.getSkinService().applySkinAsync(bot, mannequin);
        plugin.getHologramService().spawnOrUpdate(bot, loc);
        return true;
    }

    public void despawnBot(BotData bot) {
        Mannequin entity = getEntity(bot);
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
        bot.setEntityUuid(null);
        plugin.getHologramService().despawn(bot);
    }

    public void despawnAll() {
        for (BotData bot : bots.values()) {
            despawnBot(bot);
        }
    }

    public void despawnInWorld(World world) {
        String worldName = world.getName();
        for (BotData bot : bots.values()) {
            if (bot.getLocation().getWorldName().equalsIgnoreCase(worldName)) {
                despawnBot(bot);
            }
        }
    }

    public void spawnInWorld(World world) {
        String worldName = world.getName();
        if (plugin.getConfigManager().isWorldDisabled(worldName)) {
            return;
        }
        for (BotData bot : bots.values()) {
            if (bot.getLocation().getWorldName().equalsIgnoreCase(worldName) && shouldBeSpawned(bot)) {
                spawnBot(bot);
            }
        }
    }

    public void refreshBot(BotData bot) {
        if (!bot.isEnabled() || !bot.isVisible()) {
            despawnBot(bot);
            return;
        }
        Mannequin entity = getEntity(bot);
        if (entity == null || !entity.isValid()) {
            spawnBot(bot);
            return;
        }
        applyVisuals(entity, bot);
        plugin.getHologramService().spawnOrUpdate(bot, entity.getLocation());
    }

    public void updateBotLocation(BotData bot, Location newLocation) {
        bot.setLocation(BotLocation.fromBukkit(newLocation));
        Mannequin entity = getEntity(bot);
        if (entity != null && entity.isValid()) {
            entity.teleport(newLocation);
            entity.setRotation(newLocation.getYaw(), newLocation.getPitch());
            entity.setBodyYaw(newLocation.getYaw());
            plugin.getHologramService().reposition(bot, newLocation);
        } else if (shouldBeSpawned(bot)) {
            spawnBot(bot);
        }
        saveBots();
    }

    public void applyVisuals(Mannequin mannequin, BotData bot) {
        mannequin.customName(TextUtil.colorize(bot.getFullFormattedName()));
        mannequin.setCustomNameVisible(bot.isNameVisible());
        mannequin.setImmovable(bot.isImmovable());
        mannequin.setMainHand(bot.getMainHand());

        if (Mannequin.validPoses().contains(bot.getPose())) {
            mannequin.setPose(bot.getPose());
        }

        if (bot.getDescription() == null || bot.getDescription().isBlank()) {
            mannequin.setHideDescription(true);
        } else {
            mannequin.setHideDescription(false);
            mannequin.setDescription(TextUtil.colorize(bot.getDescription()));
        }

        mannequin.setRotation(bot.getLocation().getYaw(), bot.getLocation().getPitch());
        mannequin.setBodyYaw(bot.getLocation().getYaw());

        EntityEquipment eq = mannequin.getEquipment();
        if (eq != null) {
            eq.clear();
            for (Map.Entry<EquipmentSlot, Material> entry : bot.getEquipment().entrySet()) {
                if (entry.getValue() != null && entry.getValue() != Material.AIR) {
                    eq.setItem(entry.getKey(), new ItemStack(entry.getValue()));
                }
            }
        }
    }

    public void cleanupOrphansAcrossWorlds() {
        for (World world : Bukkit.getWorlds()) {
            for (Mannequin entity : world.getEntitiesByClass(Mannequin.class)) {
                if (entity.getPersistentDataContainer().has(botKey, PersistentDataType.STRING)) {
                    entity.remove();
                }
            }
            plugin.getHologramService().cleanupOrphansInWorld(world);
        }
    }
}
