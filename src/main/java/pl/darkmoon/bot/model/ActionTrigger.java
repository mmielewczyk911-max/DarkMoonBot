package pl.darkmoon.bot.model;

/**
 * Typ interakcji gracza z botem wywołujący akcję.
 */
public enum ActionTrigger {
    RIGHT_CLICK("Kliknięcie PPM"),
    LEFT_CLICK("Kliknięcie LPM"),
    SHIFT_RIGHT_CLICK("Shift + PPM"),
    SHIFT_LEFT_CLICK("Shift + LPM"),
    ITEM_CLICK("Kliknięcie przedmiotem");

    private final String polishLabel;

    ActionTrigger(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public static ActionTrigger fromString(String value, ActionTrigger fallback) {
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
