package pl.darkmoon.bot.behavior;

/**
 * Tryb kolejności przechodzenia przez punkty trasy (PATROL / WALK).
 */
public enum PatrolMode {
    LOOP("Pętla (1 -> 2 -> 3 -> 1)"),
    PING_PONG("Tam i z powrotem (1 -> 2 -> 3 -> 2 -> 1)");

    private final String polishName;

    PatrolMode(String polishName) {
        this.polishName = polishName;
    }

    public String getPolishName() {
        return polishName;
    }

    public static PatrolMode fromString(String value, PatrolMode fallback) {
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
