package pl.darkmoon.bot.integration;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.entity.Player;

/**
 * Bezpieczna integracja z pluginem LuckPerms.
 */
public final class LuckPermsHook {

    private final LuckPerms luckPerms;

    public LuckPermsHook() {
        LuckPerms instance;
        try {
            instance = LuckPermsProvider.get();
        } catch (IllegalStateException ex) {
            instance = null;
        }
        this.luckPerms = instance;
    }

    public boolean isAvailable() {
        return luckPerms != null;
    }

    public boolean hasPermission(Player player, String node) {
        if (luckPerms == null) {
            return player.hasPermission(node);
        }
        User user = luckPerms.getPlayerAdapter(Player.class).getUser(player);
        return user.getCachedData().getPermissionData().checkPermission(node).asBoolean()
                || player.hasPermission(node);
    }

    public String getPrimaryGroup(Player player) {
        if (luckPerms == null) {
            return "";
        }
        User user = luckPerms.getPlayerAdapter(Player.class).getUser(player);
        return user.getPrimaryGroup();
    }
}
