package pl.darkmoon.bot.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import pl.darkmoon.bot.util.InputValidator;

/**
 * Opcjonalna integracja z pluginem DeluxeMenus.
 */
public final class DeluxeMenusHook {

    private final boolean enabled;

    public DeluxeMenusHook(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean openMenu(Player player, String menuName) {
        if (!enabled || menuName == null || menuName.isBlank()) {
            return false;
        }
        String sanitized = InputValidator.sanitizeDisplayText(menuName, 48).replace(" ", "");
        if (sanitized.isEmpty()) {
            return false;
        }
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "dm open " + sanitized + " " + player.getName());
    }
}
