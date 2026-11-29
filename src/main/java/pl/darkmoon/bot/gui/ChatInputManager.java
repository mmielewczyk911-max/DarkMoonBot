package pl.darkmoon.bot.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;
import pl.darkmoon.bot.DarkMoonBotPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Bezpieczna obsługa wprowadzania tekstu na czacie z GUI z automatycznym timeoutem.
 */
public final class ChatInputManager implements Listener {

    private static final class PendingPrompt {
        final Consumer<String> callback;
        final BukkitTask timeoutTask;

        PendingPrompt(Consumer<String> callback, BukkitTask timeoutTask) {
            this.callback = callback;
            this.timeoutTask = timeoutTask;
        }
    }

    private final DarkMoonBotPlugin plugin;
    private final Map<UUID, PendingPrompt> prompts = new ConcurrentHashMap<>();

    public ChatInputManager(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void requestInput(Player player, String promptMessage, Consumer<String> callback) {
        UUID uuid = player.getUniqueId();
        cancelSilent(uuid);

        player.closeInventory();
        plugin.getMessageService().sendDirect(player, promptMessage);
        plugin.getMessageService().sendDirect(player, "&7Wpisz &canuluj&7, aby przerwać.");

        long timeoutTicks = plugin.getConfigManager().getChatInputTimeoutSeconds() * 20L;
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            PendingPrompt removed = prompts.remove(uuid);
            if (removed != null && player.isOnline()) {
                plugin.getMessageService().send(player, "chat-prompt-timeout", "&cUpłynął czas na wpisanie wartości.");
            }
        }, timeoutTicks);

        prompts.put(uuid, new PendingPrompt(callback, task));
    }

    public void cancelSilent(UUID uuid) {
        PendingPrompt old = prompts.remove(uuid);
        if (old != null) {
            old.timeoutTask.cancel();
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingPrompt prompt = prompts.remove(player.getUniqueId());
        if (prompt == null) {
            return;
        }

        event.setCancelled(true);
        prompt.timeoutTask.cancel();

        String rawText = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (rawText.equalsIgnoreCase("anuluj") || rawText.equalsIgnoreCase("cancel")) {
                plugin.getMessageService().send(player, "chat-prompt-cancelled", "&7Anulowano wprowadzanie danych.");
                return;
            }
            prompt.callback.accept(rawText);
        });
    }
}
