package pl.darkmoon.bot.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Opcjonalna integracja z EssentialsX (wykrywanie vanish/AFK bez twardej zależności kompilacyjnej).
 */
public final class EssentialsHook {

    private final Plugin essentialsPlugin;
    private Method getUserMethod;
    private Method isVanishedMethod;

    public EssentialsHook() {
        this.essentialsPlugin = Bukkit.getPluginManager().getPlugin("Essentials");
        if (this.essentialsPlugin != null && this.essentialsPlugin.isEnabled()) {
            try {
                this.getUserMethod = essentialsPlugin.getClass().getMethod("getUser", Player.class);
                Class<?> userClass = Class.forName("com.earth2me.essentials.User");
                this.isVanishedMethod = userClass.getMethod("isVanished");
            } catch (ReflectiveOperationException ignored) {
                this.getUserMethod = null;
                this.isVanishedMethod = null;
            }
        }
    }

    public boolean isAvailable() {
        return essentialsPlugin != null && essentialsPlugin.isEnabled();
    }

    /**
     * Sprawdza, czy gracz jest ukryty (vanish), aby boty nie zdradzały jego pozycji.
     */
    public boolean isVanished(Player player) {
        for (MetadataValue meta : player.getMetadata("vanished")) {
            if (meta.asBoolean()) {
                return true;
            }
        }
        if (essentialsPlugin != null && getUserMethod != null && isVanishedMethod != null) {
            try {
                Object user = getUserMethod.invoke(essentialsPlugin, player);
                if (user != null) {
                    Object res = isVanishedMethod.invoke(user);
                    return res instanceof Boolean b && b;
                }
            } catch (ReflectiveOperationException ignored) {
                return false;
            }
        }
        return false;
    }
}
