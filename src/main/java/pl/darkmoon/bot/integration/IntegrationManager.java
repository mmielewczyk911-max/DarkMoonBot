package pl.darkmoon.bot.integration;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pl.darkmoon.bot.DarkMoonBotPlugin;

/**
 * Centralny menedżer opcjonalnych integracji z zewnętrznymi pluginami i proxy.
 */
public final class IntegrationManager {

    private final DarkMoonBotPlugin plugin;
    private LuckPermsHook luckPermsHook;
    private DeluxeMenusHook deluxeMenusHook;
    private EssentialsHook essentialsHook;
    private VelocityHook velocityHook;
    private DarkMoonPlaceholderExpansion placeholderExpansion;
    private boolean placeholderApiEnabled;

    public IntegrationManager(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        this.velocityHook = new VelocityHook(plugin);
        this.velocityHook.register();

        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            this.luckPermsHook = new LuckPermsHook();
            plugin.getLogger().info("Wykryto LuckPerms - włączono integrację uprawnień.");
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.placeholderApiEnabled = true;
            this.placeholderExpansion = new DarkMoonPlaceholderExpansion(plugin);
            this.placeholderExpansion.register();
            plugin.getLogger().info("Wykryto PlaceholderAPI - zarejestrowano placeholdery %darkmoonbot_*%.");
        } else {
            this.placeholderApiEnabled = false;
        }

        boolean dmEnabled = Bukkit.getPluginManager().isPluginEnabled("DeluxeMenus");
        this.deluxeMenusHook = new DeluxeMenusHook(dmEnabled);
        if (dmEnabled) {
            plugin.getLogger().info("Wykryto DeluxeMenus - włączono otwieranie menu przez boty.");
        }

        this.essentialsHook = new EssentialsHook();
        if (essentialsHook.isAvailable()) {
            plugin.getLogger().info("Wykryto EssentialsX - włączono obsługę statusu vanish.");
        }
    }

    public void shutdown() {
        if (placeholderExpansion != null) {
            try {
                placeholderExpansion.unregister();
            } catch (Exception ignored) {
            }
            placeholderExpansion = null;
        }
        if (velocityHook != null) {
            velocityHook.unregister();
        }
    }

    public boolean hasPermission(CommandSender sender, String permission) {
        if (permission == null || permission.isEmpty()) {
            return true;
        }
        String adminPerm = plugin.getConfigManager().getPermAdmin();
        if (sender instanceof Player player && luckPermsHook != null && luckPermsHook.isAvailable()) {
            return luckPermsHook.hasPermission(player, adminPerm) || luckPermsHook.hasPermission(player, permission);
        }
        return sender.hasPermission(adminPerm) || sender.hasPermission(permission);
    }

    public String parsePlaceholders(Player player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (placeholderApiEnabled && player != null) {
            return DarkMoonPlaceholderExpansion.applyPlaceholders(player, text);
        }
        return text;
    }

    public boolean isVanished(Player player) {
        return essentialsHook != null && essentialsHook.isVanished(player);
    }

    public DeluxeMenusHook getDeluxeMenusHook() {
        return deluxeMenusHook;
    }

    public VelocityHook getVelocityHook() {
        return velocityHook;
    }

    public boolean isPlaceholderApiEnabled() {
        return placeholderApiEnabled;
    }
}
