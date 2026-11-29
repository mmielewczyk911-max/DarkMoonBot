package pl.darkmoon.bot.model;

/**
 * Rodzaj akcji wykonywanej przez bota po interakcji gracza.
 */
public enum ActionType {
    MESSAGE("Wyślij wiadomość"),
    TITLE("Wyświetl tytuł"),
    ACTIONBAR("Wyświetl actionbar"),
    PLAYER_COMMAND("Komenda gracza"),
    CONSOLE_COMMAND("Komenda konsoli"),
    TELEPORT("Teleportuj gracza"),
    OPEN_GUI("Otwórz menu (GUI / DeluxeMenus)"),
    VELOCITY_SERVER("Przekieruj na serwer Velocity"),
    SOUND("Odtwórz dźwięk");

    private final String polishLabel;

    ActionType(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public static ActionType fromString(String value, ActionType fallback) {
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
