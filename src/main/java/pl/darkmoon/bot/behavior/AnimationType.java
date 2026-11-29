package pl.darkmoon.bot.behavior;

/**
 * Animacje wykonywane cyklicznie przez bota.
 */
public enum AnimationType {
    NONE("Brak"),
    SWING_MAIN_HAND("Machnięcie główną ręką"),
    SWING_OFF_HAND("Machnięcie drugą ręką"),
    CROUCH_PULSE("Krótkie kucnięcie"),
    HEAD_NOD("Kiwanie głową");

    private final String polishName;

    AnimationType(String polishName) {
        this.polishName = polishName;
    }

    public String getPolishName() {
        return polishName;
    }

    public static AnimationType fromString(String value, AnimationType fallback) {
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
