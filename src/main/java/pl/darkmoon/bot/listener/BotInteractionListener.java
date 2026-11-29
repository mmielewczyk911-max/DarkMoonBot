package pl.darkmoon.bot.listener;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.model.ActionTrigger;
import pl.darkmoon.bot.model.BotData;

/**
 * Obsługuje kliknięcia graczy na boty oraz chroni boty przed obrażeniami i exploitami.
 */
public final class BotInteractionListener implements Listener {

    private final DarkMoonBotPlugin plugin;

    public BotInteractionListener(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onRightClickBot(PlayerInteractAtEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Entity clicked = event.getRightClicked();
        BotData bot = plugin.getBotManager().getBotByEntity(clicked);
        if (bot == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        ActionTrigger trigger = player.isSneaking()
                ? ActionTrigger.SHIFT_RIGHT_CLICK
                : ActionTrigger.RIGHT_CLICK;
        plugin.getActionExecutor().handleInteraction(player, bot, trigger);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onLeftClickBot(EntityDamageByEntityEvent event) {
        Entity target = event.getEntity();
        BotData bot = plugin.getBotManager().getBotByEntity(target);
        if (bot == null) {
            return;
        }
        event.setCancelled(true);
        if (event.getDamager() instanceof Player player) {
            ActionTrigger trigger = player.isSneaking()
                    ? ActionTrigger.SHIFT_LEFT_CLICK
                    : ActionTrigger.LEFT_CLICK;
            plugin.getActionExecutor().handleInteraction(player, bot, trigger);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onAnyDamageToBot(EntityDamageEvent event) {
        if (plugin.getBotManager().getBotByEntity(event.getEntity()) != null) {
            event.setCancelled(true);
        }
    }
}
