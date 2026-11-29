package pl.darkmoon.bot.behavior;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.scheduler.BukkitTask;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.config.ConfigManager;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.BotLocation;
import pl.darkmoon.bot.model.Waypoint;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Centralny, zoptymalizowany kontroler zachowań i animacji wszystkich botów.
 * Wykorzystuje pojedyncze zadania harmonogramu zamiast osobnego taska dla każdego bota.
 */
public final class BotController {

    private final DarkMoonBotPlugin plugin;
    private BukkitTask movementTask;
    private BukkitTask animationTask;
    private BukkitTask maintenanceTask;

    public BotController(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        ConfigManager cfg = plugin.getConfigManager();

        long updateTicks = cfg.getUpdateIntervalTicks();
        this.movementTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickBehaviors, updateTicks, updateTicks);

        long animTicks = cfg.getAnimationIntervalTicks();
        this.animationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAnimations, animTicks, animTicks);

        long saveTicks = cfg.getAutoSaveIntervalSeconds() * 20L;
        int holoTicks = cfg.getHologramRefreshTicks();
        long maintPeriod = holoTicks > 0 ? Math.min(saveTicks, holoTicks) : saveTicks;
        this.maintenanceTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickMaintenance, maintPeriod, maintPeriod);
    }

    public void stop() {
        if (movementTask != null) {
            movementTask.cancel();
            movementTask = null;
        }
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
        if (maintenanceTask != null) {
            maintenanceTask.cancel();
            maintenanceTask = null;
        }
    }

    private void tickBehaviors() {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isPluginEnabled()) {
            return;
        }

        double maxActSq = cfg.getActivationRangeSquared();
        boolean dynamicDisabled = cfg.isDisableDynamicBehaviors();

        for (BotData bot : plugin.getBotManager().getAllBots()) {
            if (!bot.isEnabled() || !bot.isVisible()) {
                continue;
            }
            Mannequin mannequin = plugin.getBotManager().getEntity(bot);
            if (mannequin == null || !mannequin.isValid()) {
                continue;
            }

            Location currentLoc = mannequin.getLocation();
            World world = currentLoc.getWorld();
            if (world == null || world.getPlayerCount() == 0) {
                continue;
            }

            Player nearest = findNearestVisiblePlayer(currentLoc, maxActSq);
            if (nearest == null) {
                continue;
            }

            BehaviorType mode = bot.getBehavior();
            if (dynamicDisabled && mode.isMovementBehavior()) {
                mode = bot.isLookAtPlayers() ? BehaviorType.LOOK_AT_PLAYERS : BehaviorType.STATIC;
            }

            switch (mode) {
                case STATIC -> handleStatic(bot, mannequin, currentLoc, nearest);
                case LOOK_AT_PLAYERS -> handleLookAtPlayers(bot, mannequin, currentLoc, nearest);
                case WALK -> handleWalkOrPatrol(bot, mannequin, currentLoc, true);
                case PATROL -> handleWalkOrPatrol(bot, mannequin, currentLoc, false);
                case FOLLOW -> handleFollow(bot, mannequin, currentLoc, nearest);
                case RANDOM -> handleRandom(bot, mannequin, currentLoc, nearest);
            }
        }
    }

    private void tickAnimations() {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isPluginEnabled()) {
            return;
        }

        double maxActSq = cfg.getActivationRangeSquared();

        for (BotData bot : plugin.getBotManager().getAllBots()) {
            if (!bot.isEnabled() || !bot.isVisible()) {
                continue;
            }
            Mannequin mannequin = plugin.getBotManager().getEntity(bot);
            if (mannequin == null || !mannequin.isValid()) {
                continue;
            }
            Location loc = mannequin.getLocation();
            if (loc.getWorld() == null || loc.getWorld().getPlayerCount() == 0) {
                continue;
            }
            if (findNearestVisiblePlayer(loc, maxActSq) == null) {
                continue;
            }

            AnimationType anim = bot.getAnimation();
            if (anim == AnimationType.NONE && bot.getBehavior() == BehaviorType.RANDOM) {
                if (ThreadLocalRandom.current().nextInt(4) == 0) {
                    mannequin.swingMainHand();
                }
                continue;
            }

            switch (anim) {
                case SWING_MAIN_HAND -> mannequin.swingMainHand();
                case SWING_OFF_HAND -> mannequin.swingOffHand();
                case CROUCH_PULSE -> {
                    int step = bot.getAnimationTickCounter() + 1;
                    bot.setAnimationTickCounter(step);
                    Pose pulsePose = (step % 2 == 0) ? Pose.CROUCHING : bot.getPose();
                    if (Mannequin.validPoses().contains(pulsePose)) {
                        mannequin.setPose(pulsePose);
                    }
                }
                case HEAD_NOD -> {
                    int step = bot.getAnimationTickCounter() + 1;
                    bot.setAnimationTickCounter(step);
                    float pitchDelta = (step % 2 == 0) ? 14.0f : -6.0f;
                    mannequin.setRotation(loc.getYaw(), clampPitch(bot.getLocation().getPitch() + pitchDelta));
                }
                case NONE -> {
                    // Brak animacji
                }
            }
        }
    }

    private void tickMaintenance() {
        plugin.getBotManager().saveIfDirty();
        if (plugin.getConfigManager().getHologramRefreshTicks() > 0
                && plugin.getIntegrationManager().isPlaceholderApiEnabled()) {
            for (BotData bot : plugin.getBotManager().getAllBots()) {
                if (bot.isHologramEnabled() && plugin.getBotManager().isSpawned(bot)) {
                    plugin.getHologramService().refreshPlaceholders(bot);
                }
            }
        }
    }

    private void handleStatic(BotData bot, Mannequin mannequin, Location currentLoc, Player nearest) {
        if (bot.isLookAtPlayers()) {
            double lookRangeSq = bot.getLookRange() * bot.getLookRange();
            if (nearest.getLocation().distanceSquared(currentLoc) <= lookRangeSq) {
                lookHeadOnly(mannequin, currentLoc, nearest.getEyeLocation(), bot.getLocation().getYaw());
                return;
            }
        }
        mannequin.setRotation(bot.getLocation().getYaw(), bot.getLocation().getPitch());
        mannequin.setBodyYaw(bot.getLocation().getYaw());
    }

    private void handleLookAtPlayers(BotData bot, Mannequin mannequin, Location currentLoc, Player nearest) {
        if (!bot.isLookAtPlayers()) {
            mannequin.setRotation(bot.getLocation().getYaw(), bot.getLocation().getPitch());
            return;
        }
        double lookRangeSq = bot.getLookRange() * bot.getLookRange();
        if (nearest.getLocation().distanceSquared(currentLoc) <= lookRangeSq) {
            lookHeadOnly(mannequin, currentLoc, nearest.getEyeLocation(), bot.getLocation().getYaw());
        } else {
            mannequin.setRotation(bot.getLocation().getYaw(), bot.getLocation().getPitch());
        }
    }

    private void handleWalkOrPatrol(BotData bot, Mannequin mannequin, Location currentLoc, boolean walkMode) {
        List<Waypoint> waypoints = bot.getWaypoints();
        if (waypoints.isEmpty()) {
            handleLookAtPlayers(bot, mannequin, currentLoc, findNearestVisiblePlayer(currentLoc, bot.getLookRange() * bot.getLookRange()));
            return;
        }

        if (bot.getPauseTicksRemaining() > 0) {
            bot.setPauseTicksRemaining(bot.getPauseTicksRemaining() - plugin.getConfigManager().getUpdateIntervalTicks());
            if (bot.isLookAtPlayers()) {
                Player near = findNearestVisiblePlayer(currentLoc, bot.getLookRange() * bot.getLookRange());
                if (near != null) {
                    lookHeadOnly(mannequin, currentLoc, near.getEyeLocation(), currentLoc.getYaw());
                }
            }
            return;
        }

        int index = bot.getCurrentWaypointIndex();
        if (index < 0 || index >= waypoints.size()) {
            index = 0;
            bot.setCurrentWaypointIndex(0);
        }

        Waypoint wp = waypoints.get(index);
        Location target = wp.getLocation().toBukkit();
        if (target == null || !target.getWorld().equals(currentLoc.getWorld())) {
            advanceWaypoint(bot, waypoints, walkMode);
            return;
        }

        double step = bot.getMoveSpeed() * plugin.getConfigManager().getUpdateIntervalTicks();
        boolean arrived = moveToward(bot, mannequin, currentLoc, target, step);
        if (arrived) {
            bot.setPauseTicksRemaining(wp.getPauseTicks());
            advanceWaypoint(bot, waypoints, walkMode);
        }
    }

    private void advanceWaypoint(BotData bot, List<Waypoint> waypoints, boolean walkMode) {
        int size = waypoints.size();
        if (size <= 1) {
            bot.setCurrentWaypointIndex(0);
            return;
        }

        PatrolMode mode = walkMode && bot.isReturnToStart() ? PatrolMode.PING_PONG : bot.getPatrolMode();
        if (mode == PatrolMode.PING_PONG) {
            int next = bot.getCurrentWaypointIndex() + bot.getWaypointDirection();
            if (next >= size) {
                bot.setWaypointDirection(-1);
                next = Math.max(0, size - 2);
            } else if (next < 0) {
                bot.setWaypointDirection(1);
                next = Math.min(size - 1, 1);
            }
            bot.setCurrentWaypointIndex(next);
        } else {
            int next = (bot.getCurrentWaypointIndex() + 1) % size;
            bot.setCurrentWaypointIndex(next);
        }
    }

    private void handleFollow(BotData bot, Mannequin mannequin, Location currentLoc, Player fallbackNearest) {
        Player target = null;
        if (bot.getFollowTargetName() != null && !bot.getFollowTargetName().isBlank()) {
            target = Bukkit.getPlayerExact(bot.getFollowTargetName());
        }
        if (target == null || !target.isOnline() || !target.getWorld().equals(currentLoc.getWorld())
                || plugin.getIntegrationManager().isVanished(target)) {
            target = fallbackNearest;
        }
        if (target == null) {
            return;
        }

        Location targetLoc = target.getLocation();
        double distSq = currentLoc.distanceSquared(targetLoc);
        double stopDist = bot.getFollowDistance();

        if (distSq > 625.0) {
            // Jeśli gracz oddalił się o ponad 25 kratek, bezpieczne dogonienie teleportem
            Location safe = targetLoc.clone().add(-1.5, 0, -1.5);
            safe.setY(resolveSurfaceY(safe));
            mannequin.teleport(safe);
            plugin.getHologramService().reposition(bot, safe);
            return;
        }

        if (distSq <= stopDist * stopDist) {
            lookHeadOnly(mannequin, currentLoc, target.getEyeLocation(), currentLoc.getYaw());
            return;
        }

        double step = bot.getMoveSpeed() * plugin.getConfigManager().getUpdateIntervalTicks();
        moveToward(bot, mannequin, currentLoc, targetLoc, step);
    }

    private void handleRandom(BotData bot, Mannequin mannequin, Location currentLoc, Player nearest) {
        int cooldown = bot.getRandomTickCooldown();
        if (cooldown > 0) {
            bot.setRandomTickCooldown(cooldown - plugin.getConfigManager().getUpdateIntervalTicks());
            if (bot.isLookAtPlayers() && nearest != null) {
                double lookSq = bot.getLookRange() * bot.getLookRange();
                if (nearest.getLocation().distanceSquared(currentLoc) <= lookSq) {
                    lookHeadOnly(mannequin, currentLoc, nearest.getEyeLocation(), currentLoc.getYaw());
                }
            }
            return;
        }

        BotLocation target = bot.getRandomTarget();
        if (target == null) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            if (rng.nextInt(3) == 0) {
                // Krótki obrót głowy w losowym kierunku
                float yaw = bot.getLocation().getYaw() + (rng.nextFloat() * 90.0f - 45.0f);
                float pitch = rng.nextFloat() * 20.0f - 10.0f;
                mannequin.setRotation(yaw, pitch);
                bot.setRandomTickCooldown(30 + rng.nextInt(40));
                return;
            }
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double radius = 1.2 + rng.nextDouble() * Math.max(0.5, bot.getRandomRadius() - 1.2);
            double tx = bot.getLocation().getX() + Math.cos(angle) * radius;
            double tz = bot.getLocation().getZ() + Math.sin(angle) * radius;
            target = new BotLocation(bot.getLocation().getWorldName(), tx, bot.getLocation().getY(), tz, 0, 0);
            bot.setRandomTarget(target);
        }

        Location dest = target.toBukkit();
        if (dest == null || !dest.getWorld().equals(currentLoc.getWorld())) {
            bot.setRandomTarget(null);
            bot.setRandomTickCooldown(40);
            return;
        }

        double step = Math.max(0.08, bot.getMoveSpeed() * 0.75) * plugin.getConfigManager().getUpdateIntervalTicks();
        boolean arrived = moveToward(bot, mannequin, currentLoc, dest, step);
        if (arrived) {
            bot.setRandomTarget(null);
            bot.setRandomTickCooldown(40 + ThreadLocalRandom.current().nextInt(60));
        }
    }

    private boolean moveToward(BotData bot, Mannequin mannequin, Location current, Location target, double step) {
        double dx = target.getX() - current.getX();
        double dz = target.getZ() - current.getZ();
        double horizDist = Math.hypot(dx, dz);

        if (horizDist <= Math.max(0.25, step)) {
            return true;
        }

        double nx = current.getX() + (dx / horizDist) * step;
        double nz = current.getZ() + (dz / horizDist) * step;
        double ny = resolveSurfaceY(new Location(current.getWorld(), nx, current.getY(), nz));

        // Jeśli różnica wysokości jest zbyt duża (> 1.5 bloku), zatrzymaj ruch aby uniknąć wchodzenia w ściany
        if (Math.abs(ny - current.getY()) > 1.5) {
            return true;
        }

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        Location next = new Location(current.getWorld(), nx, ny, nz, yaw, 0.0f);
        mannequin.teleport(next);
        mannequin.setRotation(yaw, 0.0f);
        mannequin.setBodyYaw(yaw);
        plugin.getHologramService().reposition(bot, next);
        return false;
    }

    private double resolveSurfaceY(Location candidate) {
        World world = candidate.getWorld();
        if (world == null) {
            return candidate.getY();
        }
        int bx = candidate.getBlockX();
        int by = (int) Math.floor(candidate.getY());
        int bz = candidate.getBlockZ();

        Block feet = world.getBlockAt(bx, by, bz);
        Block head = world.getBlockAt(bx, by + 1, bz);
        Block below = world.getBlockAt(bx, by - 1, bz);

        if (!feet.getType().isSolid() && !head.getType().isSolid()) {
            if (below.getType().isSolid()) {
                return by;
            }
            Block belowTwo = world.getBlockAt(bx, by - 2, bz);
            if (belowTwo.getType().isSolid()) {
                return by - 1;
            }
            return candidate.getY();
        }

        // Krok o 1 blok w górę (schody / wzniesienie)
        Block upFeet = world.getBlockAt(bx, by + 1, bz);
        Block upHead = world.getBlockAt(bx, by + 2, bz);
        if (!upFeet.getType().isSolid() && !upHead.getType().isSolid() && feet.getType().isSolid()) {
            return by + 1;
        }
        return candidate.getY();
    }

    private void lookHeadOnly(Mannequin mannequin, Location botLoc, Location targetEye, float baseBodyYaw) {
        Location eye = botLoc.clone().add(0, 1.62, 0);
        double dx = targetEye.getX() - eye.getX();
        double dy = targetEye.getY() - eye.getY();
        double dz = targetEye.getZ() - eye.getZ();
        double horiz = Math.hypot(dx, dz);

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = clampPitch((float) -Math.toDegrees(Math.atan2(dy, horiz)));

        mannequin.setRotation(yaw, pitch);
        // Utrzymujemy stabilną pozycję ciała - obraca się sama głowa chyba że kąt jest duży
        float diff = wrapDegrees(yaw - baseBodyYaw);
        if (Math.abs(diff) > 55.0f) {
            mannequin.setBodyYaw(yaw - Math.signum(diff) * 45.0f);
        } else {
            mannequin.setBodyYaw(baseBodyYaw);
        }
    }

    private Player findNearestVisiblePlayer(Location origin, double maxDistSq) {
        World world = origin.getWorld();
        if (world == null) {
            return null;
        }
        Player best = null;
        double bestDistSq = maxDistSq;

        for (Player player : world.getPlayers()) {
            if (player.getGameMode().name().equals("SPECTATOR")) {
                continue;
            }
            if (plugin.getIntegrationManager().isVanished(player)) {
                continue;
            }
            double distSq = player.getLocation().distanceSquared(origin);
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                best = player;
            }
        }
        return best;
    }

    private static float clampPitch(float pitch) {
        return Math.max(-65.0f, Math.min(65.0f, pitch));
    }

    private static float wrapDegrees(float deg) {
        float wrapped = deg % 360.0f;
        if (wrapped >= 180.0f) {
            wrapped -= 360.0f;
        }
        if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }
}
