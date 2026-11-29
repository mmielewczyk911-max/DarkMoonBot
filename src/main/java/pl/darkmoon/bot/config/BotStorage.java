package pl.darkmoon.bot.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.MainHand;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.behavior.AnimationType;
import pl.darkmoon.bot.behavior.BehaviorType;
import pl.darkmoon.bot.behavior.PatrolMode;
import pl.darkmoon.bot.model.ActionTrigger;
import pl.darkmoon.bot.model.ActionType;
import pl.darkmoon.bot.model.BotAction;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.BotLocation;
import pl.darkmoon.bot.model.Waypoint;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Odpowiada za trwały zapis oraz odczyt botów w pliku bots.yml.
 */
public final class BotStorage {

    private final DarkMoonBotPlugin plugin;
    private final File file;

    public BotStorage(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bots.yml");
    }

    public void ensureDefaultFile() {
        if (!file.exists()) {
            plugin.saveResource("bots.yml", false);
        } else if (plugin.getConfigManager().isBackupOnStartup()) {
            File backup = new File(plugin.getDataFolder(), "bots.yml.bak");
            try {
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                plugin.getLogger().log(Level.WARNING, "Nie udało się utworzyć kopii zapasowej bots.yml.", ex);
            }
        }
    }

    public Map<String, BotData> loadAll() {
        ensureDefaultFile();
        Map<String, BotData> loaded = new LinkedHashMap<>();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection botsSection = yaml.getConfigurationSection("bots");
        if (botsSection == null) {
            return loaded;
        }

        for (String botId : botsSection.getKeys(false)) {
            ConfigurationSection sec = botsSection.getConfigurationSection(botId);
            if (sec == null) {
                continue;
            }
            try {
                BotData bot = deserializeBot(botId, sec);
                loaded.put(botId.toLowerCase(), bot);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Pominięto uszkodzoną konfigurację bota: " + botId, ex);
            }
        }
        return loaded;
    }

    private BotData deserializeBot(String botId, ConfigurationSection sec) {
        ConfigurationSection locSec = sec.getConfigurationSection("location");
        BotLocation location = new BotLocation(
                locSec != null ? locSec.getString("world", "world") : "world",
                locSec != null ? locSec.getDouble("x", 0.5) : 0.5,
                locSec != null ? locSec.getDouble("y", 65.0) : 65.0,
                locSec != null ? locSec.getDouble("z", 0.5) : 0.5,
                locSec != null ? (float) locSec.getDouble("yaw", 0.0) : 0.0f,
                locSec != null ? (float) locSec.getDouble("pitch", 0.0) : 0.0f
        );

        BotData bot = new BotData(botId, location);
        bot.setDisplayName(sec.getString("display-name", botId));
        bot.setPrefix(sec.getString("prefix", ""));
        bot.setDescription(sec.getString("description", ""));
        bot.setSkin(sec.getString("skin", botId));
        bot.setSkinTextureValue(sec.getString("skin-texture-value", null));
        bot.setSkinTextureSignature(sec.getString("skin-texture-signature", null));
        bot.setEnabled(sec.getBoolean("enabled", true));
        bot.setVisible(sec.getBoolean("visible", true));
        bot.setNameVisible(sec.getBoolean("name-visible", true));
        bot.setImmovable(sec.getBoolean("immovable", true));

        bot.setBehavior(BehaviorType.fromString(sec.getString("behavior"), BehaviorType.LOOK_AT_PLAYERS));
        bot.setLookAtPlayers(sec.getBoolean("look-at-players", true));
        bot.setLookRange(sec.getDouble("look-range", 10.0));
        bot.setMoveSpeed(sec.getDouble("move-speed", 0.16));
        bot.setFollowDistance(sec.getDouble("follow-distance", 3.0));
        bot.setFollowTargetName(sec.getString("follow-target", null));
        bot.setRandomRadius(sec.getDouble("random-radius", 5.0));
        bot.setReturnToStart(sec.getBoolean("return-to-start", true));
        bot.setAnimation(AnimationType.fromString(sec.getString("animation"), AnimationType.NONE));
        bot.setPatrolMode(PatrolMode.fromString(sec.getString("patrol-mode"), PatrolMode.LOOP));

        String handStr = sec.getString("main-hand", "RIGHT");
        bot.setMainHand("LEFT".equalsIgnoreCase(handStr) ? MainHand.LEFT : MainHand.RIGHT);

        String poseStr = sec.getString("pose", "STANDING");
        try {
            bot.setPose(Pose.valueOf(poseStr.toUpperCase()));
        } catch (IllegalArgumentException ignored) {
            bot.setPose(Pose.STANDING);
        }

        bot.setHologramEnabled(sec.getBoolean("hologram-enabled", true));
        bot.setHologramYOffset(sec.getDouble("hologram-y-offset", 2.35));
        bot.getHologramLines().addAll(sec.getStringList("hologram"));

        ConfigurationSection equipSec = sec.getConfigurationSection("equipment");
        if (equipSec != null) {
            putEquipment(bot, EquipmentSlot.HAND, equipSec.getString("main-hand"));
            putEquipment(bot, EquipmentSlot.OFF_HAND, equipSec.getString("off-hand"));
            putEquipment(bot, EquipmentSlot.HEAD, equipSec.getString("helmet"));
            putEquipment(bot, EquipmentSlot.CHEST, equipSec.getString("chestplate"));
            putEquipment(bot, EquipmentSlot.LEGS, equipSec.getString("leggings"));
            putEquipment(bot, EquipmentSlot.FEET, equipSec.getString("boots"));
        }

        List<Map<?, ?>> wpList = sec.getMapList("waypoints");
        for (Map<?, ?> map : wpList) {
            String world = map.containsKey("world") ? String.valueOf(map.get("world")) : location.getWorldName();
            double x = toDouble(map.get("x"), location.getX());
            double y = toDouble(map.get("y"), location.getY());
            double z = toDouble(map.get("z"), location.getZ());
            float yaw = (float) toDouble(map.get("yaw"), 0.0);
            float pitch = (float) toDouble(map.get("pitch"), 0.0);
            int pause = (int) toDouble(map.get("pause-ticks"), 20.0);
            bot.getWaypoints().add(new Waypoint(new BotLocation(world, x, y, z, yaw, pitch), pause));
        }

        List<Map<?, ?>> actionList = sec.getMapList("actions");
        for (Map<?, ?> map : actionList) {
            ActionTrigger trigger = ActionTrigger.fromString(
                    map.get("trigger") != null ? String.valueOf(map.get("trigger")) : null,
                    ActionTrigger.RIGHT_CLICK
            );
            ActionType type = ActionType.fromString(
                    map.get("type") != null ? String.valueOf(map.get("type")) : null,
                    ActionType.MESSAGE
            );
            String value = map.get("value") != null ? String.valueOf(map.get("value")) : "";
            Material requiredItem = null;
            if (map.get("required-item") != null) {
                requiredItem = Material.matchMaterial(String.valueOf(map.get("required-item")));
            }
            bot.getActions().add(new BotAction(trigger, type, value, requiredItem));
        }

        bot.setDirty(false);
        return bot;
    }

    public synchronized void saveAll(Collection<BotData> bots) {
        YamlConfiguration yaml = new YamlConfiguration();
        for (BotData bot : bots) {
            String base = "bots." + bot.getId();
            yaml.set(base + ".display-name", bot.getDisplayName());
            yaml.set(base + ".prefix", bot.getPrefix());
            yaml.set(base + ".description", bot.getDescription());
            yaml.set(base + ".skin", bot.getSkin());
            if (bot.getSkinTextureValue() != null) {
                yaml.set(base + ".skin-texture-value", bot.getSkinTextureValue());
            }
            if (bot.getSkinTextureSignature() != null) {
                yaml.set(base + ".skin-texture-signature", bot.getSkinTextureSignature());
            }
            yaml.set(base + ".enabled", bot.isEnabled());
            yaml.set(base + ".visible", bot.isVisible());
            yaml.set(base + ".name-visible", bot.isNameVisible());
            yaml.set(base + ".immovable", bot.isImmovable());
            yaml.set(base + ".behavior", bot.getBehavior().name());
            yaml.set(base + ".look-at-players", bot.isLookAtPlayers());
            yaml.set(base + ".look-range", bot.getLookRange());
            yaml.set(base + ".move-speed", bot.getMoveSpeed());
            yaml.set(base + ".follow-distance", bot.getFollowDistance());
            if (bot.getFollowTargetName() != null) {
                yaml.set(base + ".follow-target", bot.getFollowTargetName());
            }
            yaml.set(base + ".random-radius", bot.getRandomRadius());
            yaml.set(base + ".return-to-start", bot.isReturnToStart());
            yaml.set(base + ".animation", bot.getAnimation().name());
            yaml.set(base + ".main-hand", bot.getMainHand().name());
            yaml.set(base + ".pose", bot.getPose().name());
            yaml.set(base + ".patrol-mode", bot.getPatrolMode().name());
            yaml.set(base + ".hologram-enabled", bot.isHologramEnabled());
            yaml.set(base + ".hologram-y-offset", bot.getHologramYOffset());
            yaml.set(base + ".hologram", new ArrayList<>(bot.getHologramLines()));

            BotLocation loc = bot.getLocation();
            yaml.set(base + ".location.world", loc.getWorldName());
            yaml.set(base + ".location.x", round(loc.getX()));
            yaml.set(base + ".location.y", round(loc.getY()));
            yaml.set(base + ".location.z", round(loc.getZ()));
            yaml.set(base + ".location.yaw", round(loc.getYaw()));
            yaml.set(base + ".location.pitch", round(loc.getPitch()));

            saveEquip(yaml, base + ".equipment.main-hand", bot.getEquipment().get(EquipmentSlot.HAND));
            saveEquip(yaml, base + ".equipment.off-hand", bot.getEquipment().get(EquipmentSlot.OFF_HAND));
            saveEquip(yaml, base + ".equipment.helmet", bot.getEquipment().get(EquipmentSlot.HEAD));
            saveEquip(yaml, base + ".equipment.chestplate", bot.getEquipment().get(EquipmentSlot.CHEST));
            saveEquip(yaml, base + ".equipment.leggings", bot.getEquipment().get(EquipmentSlot.LEGS));
            saveEquip(yaml, base + ".equipment.boots", bot.getEquipment().get(EquipmentSlot.FEET));

            List<Map<String, Object>> wpSerialized = new ArrayList<>();
            for (Waypoint wp : bot.getWaypoints()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("world", wp.getLocation().getWorldName());
                m.put("x", round(wp.getLocation().getX()));
                m.put("y", round(wp.getLocation().getY()));
                m.put("z", round(wp.getLocation().getZ()));
                m.put("yaw", round(wp.getLocation().getYaw()));
                m.put("pitch", round(wp.getLocation().getPitch()));
                m.put("pause-ticks", wp.getPauseTicks());
                wpSerialized.add(m);
            }
            yaml.set(base + ".waypoints", wpSerialized);

            List<Map<String, Object>> actionsSerialized = new ArrayList<>();
            for (BotAction action : bot.getActions()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("trigger", action.getTrigger().name());
                m.put("type", action.getType().name());
                m.put("value", action.getValue());
                if (action.getRequiredItem() != null) {
                    m.put("required-item", action.getRequiredItem().name());
                }
                actionsSerialized.add(m);
            }
            yaml.set(base + ".actions", actionsSerialized);
            bot.setDirty(false);
        }

        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Nie udało się zapisać pliku bots.yml.", ex);
        }
    }

    private static void putEquipment(BotData bot, EquipmentSlot slot, String matName) {
        if (matName == null || matName.isBlank()) {
            return;
        }
        Material mat = Material.matchMaterial(matName);
        if (mat != null) {
            bot.getEquipment().put(slot, mat);
        }
    }

    private static void saveEquip(YamlConfiguration yaml, String path, Material mat) {
        if (mat != null && mat != Material.AIR) {
            yaml.set(path, mat.name());
        }
    }

    private static double toDouble(Object obj, double fallback) {
        if (obj instanceof Number num) {
            return num.doubleValue();
        }
        if (obj != null) {
            try {
                return Double.parseDouble(obj.toString());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static double round(double val) {
        return Math.round(val * 1000.0) / 1000.0;
    }
}
