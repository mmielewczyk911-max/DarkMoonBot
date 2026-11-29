package pl.darkmoon.bot.config;

import org.bukkit.Color;
import org.bukkit.configuration.file.FileConfiguration;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.behavior.AnimationType;
import pl.darkmoon.bot.behavior.BehaviorType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Zarządza wczytywaniem, walidacją oraz bezpiecznym dostępem do pliku config.yml.
 */
public final class ConfigManager {

    private final DarkMoonBotPlugin plugin;

    private boolean pluginEnabled;
    private String prefix;
    private boolean debug;
    private int maxBots;

    private BehaviorType defaultBehavior;
    private double defaultLookRange;
    private double defaultMoveSpeed;
    private double defaultFollowDistance;
    private double defaultRandomRadius;
    private AnimationType defaultAnimation;
    private boolean defaultLookAtPlayers;
    private boolean defaultNameVisible;
    private String defaultDescription;

    private boolean hologramsEnabled;
    private double defaultHologramYOffset;
    private int hologramRefreshTicks;
    private Color hologramBackgroundColor;

    private boolean skinAutoFetch;
    private int skinCacheMinutes;
    private int skinHttpTimeoutMs;
    private String defaultSkin;

    private boolean guiEnabled;
    private String guiMainTitle;
    private int chatInputTimeoutSeconds;

    private boolean interactionsEnabled;
    private long interactionCooldownMs;
    private List<String> blockedConsoleCommands;

    private int updateIntervalTicks;
    private int animationIntervalTicks;
    private double activationRangeSquared;
    private boolean disableDynamicBehaviors;
    private boolean autoDespawnEmptyWorlds;
    private int startupSpawnDelayTicks;
    private final Set<String> disabledWorlds = new HashSet<>();

    private boolean autoSpawnOnEnable;
    private boolean loadChunkOnSpawn;

    private int autoSaveIntervalSeconds;
    private boolean backupOnStartup;

    private String permAdmin;
    private String permCreate;
    private String permRemove;
    private String permEdit;
    private String permReload;
    private String permUse;

    public ConfigManager(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        this.pluginEnabled = cfg.getBoolean("plugin.enabled", true);
        this.prefix = cfg.getString("plugin.prefix", "&8[&b&lDARKMOON&8] &7");
        this.debug = cfg.getBoolean("plugin.debug", false);
        this.maxBots = Math.max(1, Math.min(500, cfg.getInt("plugin.max-bots", 64)));

        this.defaultBehavior = BehaviorType.fromString(
                cfg.getString("defaults.behavior", "LOOK_AT_PLAYERS"), BehaviorType.LOOK_AT_PLAYERS);
        this.defaultLookRange = clamp(cfg.getDouble("defaults.look-range", 10.0), 1.0, 64.0);
        this.defaultMoveSpeed = clamp(cfg.getDouble("defaults.move-speed", 0.16), 0.05, 0.6);
        this.defaultFollowDistance = clamp(cfg.getDouble("defaults.follow-distance", 3.0), 1.2, 20.0);
        this.defaultRandomRadius = clamp(cfg.getDouble("defaults.random-radius", 5.0), 1.0, 24.0);
        this.defaultAnimation = AnimationType.fromString(
                cfg.getString("defaults.animation", "NONE"), AnimationType.NONE);
        this.defaultLookAtPlayers = cfg.getBoolean("defaults.look-at-players", true);
        this.defaultNameVisible = cfg.getBoolean("defaults.name-visible", true);
        this.defaultDescription = cfg.getString("defaults.description", "");

        this.hologramsEnabled = cfg.getBoolean("holograms.enabled", true);
        this.defaultHologramYOffset = clamp(cfg.getDouble("holograms.default-y-offset", 2.35), 1.5, 6.0);
        this.hologramRefreshTicks = Math.max(0, cfg.getInt("holograms.placeholder-refresh-ticks", 40));
        this.hologramBackgroundColor = parseArgbColor(cfg.getString("holograms.background-argb", "160,12,14,22"));

        this.skinAutoFetch = cfg.getBoolean("skins.auto-fetch", true);
        this.skinCacheMinutes = Math.max(5, cfg.getInt("skins.cache-minutes", 180));
        this.skinHttpTimeoutMs = Math.max(1000, Math.min(15000, cfg.getInt("skins.http-timeout-ms", 4000)));
        this.defaultSkin = cfg.getString("skins.default-skin", "Steve");

        this.guiEnabled = cfg.getBoolean("gui.enabled", true);
        this.guiMainTitle = cfg.getString("gui.main-title", "&8[&bDarkMoon&5Bot&8] &fPanel Zarządzania");
        this.chatInputTimeoutSeconds = Math.max(10, Math.min(300, cfg.getInt("gui.chat-input-timeout-seconds", 45)));

        this.interactionsEnabled = cfg.getBoolean("interactions.enabled", true);
        this.interactionCooldownMs = Math.max(100L, cfg.getLong("interactions.cooldown-ms", 500L));
        this.blockedConsoleCommands = cfg.getStringList("interactions.blocked-console-commands");

        this.updateIntervalTicks = Math.max(1, Math.min(20, cfg.getInt("optimization.update-interval-ticks", 2)));
        this.animationIntervalTicks = Math.max(5, Math.min(200, cfg.getInt("optimization.animation-interval-ticks", 20)));
        double activationRange = clamp(cfg.getDouble("optimization.activation-range", 36.0), 8.0, 128.0);
        this.activationRangeSquared = activationRange * activationRange;
        this.disableDynamicBehaviors = cfg.getBoolean("optimization.disable-dynamic-behaviors", false);
        this.autoDespawnEmptyWorlds = cfg.getBoolean("optimization.auto-despawn-empty-worlds", true);
        this.startupSpawnDelayTicks = Math.max(1, cfg.getInt("optimization.startup-spawn-delay-ticks", 20));

        this.disabledWorlds.clear();
        for (String world : cfg.getStringList("optimization.disabled-worlds")) {
            if (world != null && !world.isBlank()) {
                this.disabledWorlds.add(world.trim().toLowerCase());
            }
        }

        this.autoSpawnOnEnable = cfg.getBoolean("spawns.auto-spawn-on-enable", true);
        this.loadChunkOnSpawn = cfg.getBoolean("spawns.load-chunk-on-spawn", false);

        this.autoSaveIntervalSeconds = Math.max(15, cfg.getInt("storage.auto-save-interval-seconds", 120));
        this.backupOnStartup = cfg.getBoolean("storage.backup-on-startup", true);

        this.permAdmin = cfg.getString("permissions.admin", "dmb.admin");
        this.permCreate = cfg.getString("permissions.create", "dmb.create");
        this.permRemove = cfg.getString("permissions.remove", "dmb.remove");
        this.permEdit = cfg.getString("permissions.edit", "dmb.edit");
        this.permReload = cfg.getString("permissions.reload", "dmb.reload");
        this.permUse = cfg.getString("permissions.use", "dmb.use");
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static Color parseArgbColor(String raw) {
        if (raw == null || raw.isBlank()) {
            return Color.fromARGB(160, 12, 14, 22);
        }
        String[] parts = raw.split(",");
        if (parts.length == 4) {
            try {
                int a = Math.max(0, Math.min(255, Integer.parseInt(parts[0].trim())));
                int r = Math.max(0, Math.min(255, Integer.parseInt(parts[1].trim())));
                int g = Math.max(0, Math.min(255, Integer.parseInt(parts[2].trim())));
                int b = Math.max(0, Math.min(255, Integer.parseInt(parts[3].trim())));
                return Color.fromARGB(a, r, g, b);
            } catch (NumberFormatException ignored) {
                return Color.fromARGB(160, 12, 14, 22);
            }
        }
        return Color.fromARGB(160, 12, 14, 22);
    }

    public boolean isWorldDisabled(String worldName) {
        return worldName != null && disabledWorlds.contains(worldName.toLowerCase());
    }

    public boolean isPluginEnabled() {
        return pluginEnabled;
    }

    public String getPrefix() {
        return prefix;
    }

    public boolean isDebug() {
        return debug;
    }

    public int getMaxBots() {
        return maxBots;
    }

    public BehaviorType getDefaultBehavior() {
        return defaultBehavior;
    }

    public double getDefaultLookRange() {
        return defaultLookRange;
    }

    public double getDefaultMoveSpeed() {
        return defaultMoveSpeed;
    }

    public double getDefaultFollowDistance() {
        return defaultFollowDistance;
    }

    public double getDefaultRandomRadius() {
        return defaultRandomRadius;
    }

    public AnimationType getDefaultAnimation() {
        return defaultAnimation;
    }

    public boolean isDefaultLookAtPlayers() {
        return defaultLookAtPlayers;
    }

    public boolean isDefaultNameVisible() {
        return defaultNameVisible;
    }

    public String getDefaultDescription() {
        return defaultDescription;
    }

    public boolean isHologramsEnabled() {
        return hologramsEnabled;
    }

    public double getDefaultHologramYOffset() {
        return defaultHologramYOffset;
    }

    public int getHologramRefreshTicks() {
        return hologramRefreshTicks;
    }

    public Color getHologramBackgroundColor() {
        return hologramBackgroundColor;
    }

    public boolean isSkinAutoFetch() {
        return skinAutoFetch;
    }

    public int getSkinCacheMinutes() {
        return skinCacheMinutes;
    }

    public int getSkinHttpTimeoutMs() {
        return skinHttpTimeoutMs;
    }

    public String getDefaultSkin() {
        return defaultSkin;
    }

    public boolean isGuiEnabled() {
        return guiEnabled;
    }

    public String getGuiMainTitle() {
        return guiMainTitle;
    }

    public int getChatInputTimeoutSeconds() {
        return chatInputTimeoutSeconds;
    }

    public boolean isInteractionsEnabled() {
        return interactionsEnabled;
    }

    public long getInteractionCooldownMs() {
        return interactionCooldownMs;
    }

    public List<String> getBlockedConsoleCommands() {
        return blockedConsoleCommands;
    }

    public int getUpdateIntervalTicks() {
        return updateIntervalTicks;
    }

    public int getAnimationIntervalTicks() {
        return animationIntervalTicks;
    }

    public double getActivationRangeSquared() {
        return activationRangeSquared;
    }

    public boolean isDisableDynamicBehaviors() {
        return disableDynamicBehaviors;
    }

    public boolean isAutoDespawnEmptyWorlds() {
        return autoDespawnEmptyWorlds;
    }

    public int getStartupSpawnDelayTicks() {
        return startupSpawnDelayTicks;
    }

    public boolean isAutoSpawnOnEnable() {
        return autoSpawnOnEnable;
    }

    public boolean isLoadChunkOnSpawn() {
        return loadChunkOnSpawn;
    }

    public int getAutoSaveIntervalSeconds() {
        return autoSaveIntervalSeconds;
    }

    public boolean isBackupOnStartup() {
        return backupOnStartup;
    }

    public String getPermAdmin() {
        return permAdmin;
    }

    public String getPermCreate() {
        return permCreate;
    }

    public String getPermRemove() {
        return permRemove;
    }

    public String getPermEdit() {
        return permEdit;
    }

    public String getPermReload() {
        return permReload;
    }

    public String getPermUse() {
        return permUse;
    }
}
