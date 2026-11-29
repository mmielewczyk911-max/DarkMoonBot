package pl.darkmoon.bot.behavior;

/**
 * Tryb zachowania bota NPC.
 */
public enum BehaviorType {
    STATIC("Statyczny", "Bot stoi w miejscu i wykonuje opcjonalne animacje."),
    LOOK_AT_PLAYERS("Obserwacja graczy", "Bot obraca głowę w stronę pobliskich graczy."),
    WALK("Spacer", "Bot porusza się pomiędzy punktami i wraca do startu."),
    PATROL("Patrol", "Bot patroluje zapisaną trasę waypointów."),
    FOLLOW("Podążanie", "Bot podąża za wybranym graczem w określonym dystansie."),
    RANDOM("Losowe", "Bot wykonuje losowe krótkie ruchy, spojrzenia i animacje.");

    private final String polishName;
    private final String description;

    BehaviorType(String polishName, String description) {
        this.polishName = polishName;
        this.description = description;
    }

    public String getPolishName() {
        return polishName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isMovementBehavior() {
        return this == WALK || this == PATROL || this == FOLLOW || this == RANDOM;
    }

    public static BehaviorType fromString(String value, BehaviorType fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
