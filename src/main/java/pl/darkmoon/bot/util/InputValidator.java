package pl.darkmoon.bot.util;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Walidacja danych wejściowych pod kątem bezpieczeństwa serwera.
 */
public final class InputValidator {

    private static final Pattern BOT_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{2,16}$");
    private static final Pattern SKIN_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{1,16}$");
    private static final Pattern SERVER_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");

    private InputValidator() {
    }

    public static boolean isValidBotId(String id) {
        return id != null && BOT_ID_PATTERN.matcher(id).matches();
    }

    public static boolean isValidSkinName(String skin) {
        return skin != null && SKIN_NAME_PATTERN.matcher(skin).matches();
    }

    public static boolean isValidServerName(String serverName) {
        return serverName != null && SERVER_NAME_PATTERN.matcher(serverName).matches();
    }

    public static boolean isCommandBlocked(String rawCommand, List<String> blockedPrefixes) {
        if (rawCommand == null || rawCommand.isBlank()) {
            return true;
        }
        String normalized = rawCommand.trim();
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1).trim();
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        String root = lower.split("\\s+")[0];

        for (String blocked : blockedPrefixes) {
            if (blocked == null || blocked.isBlank()) {
                continue;
            }
            String b = blocked.trim().toLowerCase(Locale.ROOT);
            if (root.equals(b) || root.endsWith(":" + b)) {
                return true;
            }
        }
        return false;
    }

    public static String sanitizeDisplayText(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replace("\n", " ").replace("\r", " ").trim();
        if (cleaned.length() > maxLength) {
            return cleaned.substring(0, maxLength);
        }
        return cleaned;
    }
}
