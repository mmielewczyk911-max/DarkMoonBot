package pl.darkmoon.bot.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.List;

/**
 * Narzędzia formatowania tekstu Adventure (Legacy '&' + MiniMessage).
 */
public final class TextUtil {

    private static final LegacyComponentSerializer LEGACY_AMPERSAND =
            LegacyComponentSerializer.legacyAmpersand();
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private TextUtil() {
    }

    /**
     * Konwertuje tekst z kodami '&' lub tagami MiniMessage na Component bez domyślnej kursywy w GUI.
     */
    public static Component colorize(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        Component parsed;
        if (input.contains("<") && input.contains(">") && !input.contains("&")) {
            parsed = MINI_MESSAGE.deserialize(input);
        } else {
            parsed = LEGACY_AMPERSAND.deserialize(input);
        }
        return parsed.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> colorizeList(List<String> lines) {
        List<Component> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(colorize(line));
        }
        return result;
    }

    public static String stripColor(String input) {
        if (input == null) {
            return "";
        }
        return LEGACY_AMPERSAND.serialize(colorize(input)).replaceAll("(?i)&[0-9A-FK-ORX]", "");
    }
}
