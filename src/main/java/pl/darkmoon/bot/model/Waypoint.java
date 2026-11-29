package pl.darkmoon.bot.model;

/**
 * Punkt patrolowy na trasie bota (WALK / PATROL).
 */
public final class Waypoint {

    private BotLocation location;
    private int pauseTicks;

    public Waypoint(BotLocation location, int pauseTicks) {
        this.location = location;
        this.pauseTicks = Math.max(0, pauseTicks);
    }

    public BotLocation getLocation() {
        return location;
    }

    public void setLocation(BotLocation location) {
        this.location = location;
    }

    public int getPauseTicks() {
        return pauseTicks;
    }

    public void setPauseTicks(int pauseTicks) {
        this.pauseTicks = Math.max(0, pauseTicks);
    }
}
