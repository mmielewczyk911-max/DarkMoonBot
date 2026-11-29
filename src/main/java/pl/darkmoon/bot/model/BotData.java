package pl.darkmoon.bot.model;

import org.bukkit.Material;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.MainHand;
import pl.darkmoon.bot.behavior.AnimationType;
import pl.darkmoon.bot.behavior.BehaviorType;
import pl.darkmoon.bot.behavior.PatrolMode;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pełny model konfiguracji i stanu bota DarkMoonBot.
 */
public final class BotData {

    private final String id;
    private String displayName;
    private String prefix;
    private String description;
    private String skin;
    private String skinTextureValue;
    private String skinTextureSignature;

    private boolean enabled;
    private boolean visible;
    private boolean nameVisible;
    private boolean immovable;

    private BehaviorType behavior;
    private boolean lookAtPlayers;
    private double lookRange;
    private double moveSpeed;
    private double followDistance;
    private String followTargetName;
    private double randomRadius;
    private boolean returnToStart;
    private AnimationType animation;
    private MainHand mainHand;
    private Pose pose;
    private PatrolMode patrolMode;

    private boolean hologramEnabled;
    private double hologramYOffset;
    private final List<String> hologramLines;

    private BotLocation location;
    private final Map<EquipmentSlot, Material> equipment;
    private final List<Waypoint> waypoints;
    private final List<BotAction> actions;

    // Dane runtime (niezapisywane do pliku)
    private transient UUID entityUuid;
    private transient UUID hologramUuid;
    private transient int currentWaypointIndex;
    private transient int waypointDirection = 1;
    private transient int pauseTicksRemaining;
    private transient int animationTickCounter;
    private transient int randomTickCooldown;
    private transient BotLocation randomTarget;
    private transient boolean dirty;

    public BotData(String id, BotLocation location) {
        this.id = id;
        this.displayName = id;
        this.prefix = "";
        this.description = "";
        this.skin = id;
        this.enabled = true;
        this.visible = true;
        this.nameVisible = true;
        this.immovable = true;
        this.behavior = BehaviorType.LOOK_AT_PLAYERS;
        this.lookAtPlayers = true;
        this.lookRange = 10.0;
        this.moveSpeed = 0.16;
        this.followDistance = 3.0;
        this.randomRadius = 5.0;
        this.returnToStart = true;
        this.animation = AnimationType.NONE;
        this.mainHand = MainHand.RIGHT;
        this.pose = Pose.STANDING;
        this.patrolMode = PatrolMode.LOOP;
        this.hologramEnabled = true;
        this.hologramYOffset = 2.35;
        this.hologramLines = new ArrayList<>();
        this.location = location;
        this.equipment = new EnumMap<>(EquipmentSlot.class);
        this.waypoints = new ArrayList<>();
        this.actions = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName != null ? displayName : id;
        this.dirty = true;
    }

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix != null ? prefix : "";
        this.dirty = true;
    }

    public String getFullFormattedName() {
        if (prefix == null || prefix.isEmpty()) {
            return displayName;
        }
        return prefix + displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description != null ? description : "";
        this.dirty = true;
    }

    public String getSkin() {
        return skin;
    }

    public void setSkin(String skin) {
        this.skin = skin != null ? skin : "";
        this.dirty = true;
    }

    public String getSkinTextureValue() {
        return skinTextureValue;
    }

    public void setSkinTextureValue(String skinTextureValue) {
        this.skinTextureValue = skinTextureValue;
        this.dirty = true;
    }

    public String getSkinTextureSignature() {
        return skinTextureSignature;
    }

    public void setSkinTextureSignature(String skinTextureSignature) {
        this.skinTextureSignature = skinTextureSignature;
        this.dirty = true;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        this.dirty = true;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
        this.dirty = true;
    }

    public boolean isNameVisible() {
        return nameVisible;
    }

    public void setNameVisible(boolean nameVisible) {
        this.nameVisible = nameVisible;
        this.dirty = true;
    }

    public boolean isImmovable() {
        return immovable;
    }

    public void setImmovable(boolean immovable) {
        this.immovable = immovable;
        this.dirty = true;
    }

    public BehaviorType getBehavior() {
        return behavior;
    }

    public void setBehavior(BehaviorType behavior) {
        this.behavior = behavior != null ? behavior : BehaviorType.STATIC;
        this.dirty = true;
    }

    public boolean isLookAtPlayers() {
        return lookAtPlayers;
    }

    public void setLookAtPlayers(boolean lookAtPlayers) {
        this.lookAtPlayers = lookAtPlayers;
        this.dirty = true;
    }

    public double getLookRange() {
        return lookRange;
    }

    public void setLookRange(double lookRange) {
        this.lookRange = Math.max(1.0, Math.min(64.0, lookRange));
        this.dirty = true;
    }

    public double getMoveSpeed() {
        return moveSpeed;
    }

    public void setMoveSpeed(double moveSpeed) {
        this.moveSpeed = Math.max(0.05, Math.min(0.6, moveSpeed));
        this.dirty = true;
    }

    public double getFollowDistance() {
        return followDistance;
    }

    public void setFollowDistance(double followDistance) {
        this.followDistance = Math.max(1.2, Math.min(20.0, followDistance));
        this.dirty = true;
    }

    public String getFollowTargetName() {
        return followTargetName;
    }

    public void setFollowTargetName(String followTargetName) {
        this.followTargetName = followTargetName;
        this.dirty = true;
    }

    public double getRandomRadius() {
        return randomRadius;
    }

    public void setRandomRadius(double randomRadius) {
        this.randomRadius = Math.max(1.0, Math.min(24.0, randomRadius));
        this.dirty = true;
    }

    public boolean isReturnToStart() {
        return returnToStart;
    }

    public void setReturnToStart(boolean returnToStart) {
        this.returnToStart = returnToStart;
        this.dirty = true;
    }

    public AnimationType getAnimation() {
        return animation;
    }

    public void setAnimation(AnimationType animation) {
        this.animation = animation != null ? animation : AnimationType.NONE;
        this.dirty = true;
    }

    public MainHand getMainHand() {
        return mainHand;
    }

    public void setMainHand(MainHand mainHand) {
        this.mainHand = mainHand != null ? mainHand : MainHand.RIGHT;
        this.dirty = true;
    }

    public Pose getPose() {
        return pose;
    }

    public void setPose(Pose pose) {
        this.pose = pose != null ? pose : Pose.STANDING;
        this.dirty = true;
    }

    public PatrolMode getPatrolMode() {
        return patrolMode;
    }

    public void setPatrolMode(PatrolMode patrolMode) {
        this.patrolMode = patrolMode != null ? patrolMode : PatrolMode.LOOP;
        this.dirty = true;
    }

    public boolean isHologramEnabled() {
        return hologramEnabled;
    }

    public void setHologramEnabled(boolean hologramEnabled) {
        this.hologramEnabled = hologramEnabled;
        this.dirty = true;
    }

    public double getHologramYOffset() {
        return hologramYOffset;
    }

    public void setHologramYOffset(double hologramYOffset) {
        this.hologramYOffset = Math.max(1.5, Math.min(6.0, hologramYOffset));
        this.dirty = true;
    }

    public List<String> getHologramLines() {
        return hologramLines;
    }

    public BotLocation getLocation() {
        return location;
    }

    public void setLocation(BotLocation location) {
        this.location = location;
        this.dirty = true;
    }

    public Map<EquipmentSlot, Material> getEquipment() {
        return equipment;
    }

    public List<Waypoint> getWaypoints() {
        return waypoints;
    }

    public List<BotAction> getActions() {
        return actions;
    }

    public UUID getEntityUuid() {
        return entityUuid;
    }

    public void setEntityUuid(UUID entityUuid) {
        this.entityUuid = entityUuid;
    }

    public UUID getHologramUuid() {
        return hologramUuid;
    }

    public void setHologramUuid(UUID hologramUuid) {
        this.hologramUuid = hologramUuid;
    }

    public int getCurrentWaypointIndex() {
        return currentWaypointIndex;
    }

    public void setCurrentWaypointIndex(int currentWaypointIndex) {
        this.currentWaypointIndex = currentWaypointIndex;
    }

    public int getWaypointDirection() {
        return waypointDirection;
    }

    public void setWaypointDirection(int waypointDirection) {
        this.waypointDirection = waypointDirection;
    }

    public int getPauseTicksRemaining() {
        return pauseTicksRemaining;
    }

    public void setPauseTicksRemaining(int pauseTicksRemaining) {
        this.pauseTicksRemaining = pauseTicksRemaining;
    }

    public int getAnimationTickCounter() {
        return animationTickCounter;
    }

    public void setAnimationTickCounter(int animationTickCounter) {
        this.animationTickCounter = animationTickCounter;
    }

    public int getRandomTickCooldown() {
        return randomTickCooldown;
    }

    public void setRandomTickCooldown(int randomTickCooldown) {
        this.randomTickCooldown = randomTickCooldown;
    }

    public BotLocation getRandomTarget() {
        return randomTarget;
    }

    public void setRandomTarget(BotLocation randomTarget) {
        this.randomTarget = randomTarget;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }
}
