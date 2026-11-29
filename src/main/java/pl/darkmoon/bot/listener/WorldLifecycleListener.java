package pl.darkmoon.bot.listener;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.BotData;

/**
 * Zarządza optymalizacją spawnu/despawnu botów w oparciu o obecność graczy w światach i chunkach.
 */
public final class WorldLifecycleListener implements Listener {

    private final DarkMoonBotPlugin plugin;

    public WorldLifecycleListener(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!plugin.getConfigManager().isAutoDespawnEmptyWorlds()) {
            return;
        }
        World world = event.getPlayer().getWorld();
        if (world.getPlayerCount() <= 1) {
            plugin.getBotManager().spawnInWorld(world);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        if (!plugin.getConfigManager().isAutoDespawnEmptyWorlds()) {
            return;
        }
        World from = event.getFrom();
        if (from.getPlayerCount() == 0) {
            plugin.getBotManager().despawnInWorld(from);
        }
        World to = event.getPlayer().getWorld();
        if (to.getPlayerCount() <= 1) {
            plugin.getBotManager().spawnInWorld(to);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getActionExecutor().clearCooldown(event.getPlayer().getUniqueId());
        plugin.getChatInputManager().cancelSilent(event.getPlayer().getUniqueId());

        if (!plugin.getConfigManager().isAutoDespawnEmptyWorlds()) {
            return;
        }
        World world = event.getPlayer().getWorld();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (world.getPlayerCount() == 0) {
                plugin.getBotManager().despawnInWorld(world);
            }
        }, 2L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!plugin.getConfigManager().isPluginEnabled()) {
            return;
        }
        int cx = event.getChunk().getX();
        int cz = event.getChunk().getZ();
        String worldName = event.getWorld().getName();

        for (BotData bot : plugin.getBotManager().getAllBots()) {
            if (!bot.getLocation().getWorldName().equalsIgnoreCase(worldName)) {
                continue;
            }
            int botCx = ((int) Math.floor(bot.getLocation().getX())) >> 4;
            int botCz = ((int) Math.floor(bot.getLocation().getZ())) >> 4;
            if (botCx == cx && botCz == cz && !plugin.getBotManager().isSpawned(bot)
                    && plugin.getBotManager().shouldBeSpawned(bot)) {
                plugin.getBotManager().spawnBot(bot);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        plugin.getBotManager().despawnInWorld(event.getWorld());
    }
}
