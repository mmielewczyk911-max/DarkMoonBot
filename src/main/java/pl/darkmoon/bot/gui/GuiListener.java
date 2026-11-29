package pl.darkmoon.bot.gui;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.MainHand;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.behavior.AnimationType;
import pl.darkmoon.bot.behavior.BehaviorType;
import pl.darkmoon.bot.behavior.PatrolMode;
import pl.darkmoon.bot.model.ActionTrigger;
import pl.darkmoon.bot.model.ActionType;
import pl.darkmoon.bot.model.BotAction;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.BotLocation;
import pl.darkmoon.bot.model.Waypoint;
import pl.darkmoon.bot.util.InputValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Zabezpieczony listener obsługujący kliknięcia we wszystkich oknach GUI DarkMoonBot.
 */
public final class GuiListener implements Listener {

    private final DarkMoonBotPlugin plugin;

    public GuiListener(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof DarkMoonHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof DarkMoonHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getInventory())) {
            return;
        }

        if (!plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermEdit())) {
            player.closeInventory();
            plugin.getMessageService().send(player, "no-permission", "&cNie masz uprawnień do użycia tej funkcji.");
            return;
        }

        int slot = event.getSlot();
        switch (holder.getMenuType()) {
            case BOT_LIST -> handleBotListClick(player, holder, slot, event.getClick());
            case BOT_EDIT -> handleBotEditClick(player, holder.getBotId(), slot, event.getClick());
            case BEHAVIOR_SELECT -> handleBehaviorClick(player, holder.getBotId(), slot, event.getClick());
            case HOLOGRAM_EDIT -> handleHologramClick(player, holder.getBotId(), slot, event.getClick());
            case WAYPOINT_EDIT -> handleWaypointClick(player, holder.getBotId(), slot, event.getClick());
            case ACTION_EDIT -> handleActionClick(player, holder.getBotId(), slot, event.getClick());
            case DELETE_CONFIRM -> handleDeleteConfirmClick(player, holder.getBotId(), slot);
        }
    }

    private void handleBotListClick(Player player, DarkMoonHolder holder, int slot, ClickType click) {
        int page = holder.getPage();
        if (slot == 45 && page > 0) {
            plugin.getGuiManager().openBotListMenu(player, page - 1);
            return;
        }
        if (slot == 53) {
            plugin.getGuiManager().openBotListMenu(player, page + 1);
            return;
        }
        if (slot == 48) {
            if (!plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermCreate())) {
                plugin.getMessageService().send(player, "no-permission", "&cNie masz uprawnień.");
                return;
            }
            if (plugin.getBotManager().getBotCount() >= plugin.getConfigManager().getMaxBots()) {
                plugin.getMessageService().send(player, "bot-limit-reached", "&cOsiągnięto limit botów.",
                        Map.of("limit", String.valueOf(plugin.getConfigManager().getMaxBots())));
                return;
            }
            plugin.getChatInputManager().requestInput(player, "&bWpisz nick nowego bota (2-16 znaków):", input -> {
                if (!InputValidator.isValidBotId(input)) {
                    plugin.getMessageService().send(player, "invalid-name", "&cNieprawidłowa nazwa bota.");
                    return;
                }
                if (plugin.getBotManager().getBot(input) != null) {
                    plugin.getMessageService().send(player, "bot-already-exists", "&cBot już istnieje.", Map.of("bot", input));
                    return;
                }
                BotData created = plugin.getBotManager().createBot(input, player.getLocation());
                plugin.getMessageService().send(player, "bot-created", "&bBot został utworzony.", Map.of("bot", created.getId()));
                plugin.getGuiManager().openBotEditMenu(player, created);
            });
            return;
        }
        if (slot == 50) {
            if (!plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermReload())) {
                plugin.getMessageService().send(player, "no-permission", "&cNie masz uprawnień.");
                return;
            }
            plugin.reloadPlugin();
            plugin.getMessageService().send(player, "reloaded", "&bKonfiguracja została przeładowana.");
            plugin.getGuiManager().openBotListMenu(player, page);
            return;
        }

        int[] inner = GuiManager.getInnerGridSlots();
        int gridIdx = -1;
        for (int i = 0; i < inner.length; i++) {
            if (inner[i] == slot) {
                gridIdx = i;
                break;
            }
        }
        if (gridIdx == -1) {
            return;
        }

        List<BotData> allBots = new ArrayList<>(plugin.getBotManager().getAllBots());
        int botIdx = page * 28 + gridIdx;
        if (botIdx < 0 || botIdx >= allBots.size()) {
            return;
        }
        BotData bot = allBots.get(botIdx);

        if (click == ClickType.SHIFT_RIGHT) {
            bot.setEnabled(!bot.isEnabled());
            plugin.getBotManager().refreshBot(bot);
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openBotListMenu(player, page);
        } else if (click.isRightClick()) {
            Location loc = bot.getLocation().toBukkit();
            if (loc != null) {
                player.closeInventory();
                player.teleportAsync(loc);
                plugin.getMessageService().send(player, "bot-teleported", "&bPrzeteleportowano do bota &f{bot}&b.",
                        Map.of("bot", bot.getId()));
            }
        } else {
            plugin.getGuiManager().openBotEditMenu(player, bot);
        }
    }

    private void handleBotEditClick(Player player, String botId, int slot, ClickType click) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }

        switch (slot) {
            case 19 -> {
                bot.setEnabled(!bot.isEnabled());
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBotEditMenu(player, bot);
            }
            case 20 -> plugin.getChatInputManager().requestInput(player, "&bWpisz nick gracza do pobrania skina:", input -> {
                if (!InputValidator.isValidSkinName(input)) {
                    plugin.getMessageService().send(player, "bot-skin-failed", "&cNieprawidłowy nick skina.", Map.of("skin", input));
                    return;
                }
                bot.setSkin(input);
                bot.setSkinTextureValue(null);
                bot.setSkinTextureSignature(null);
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getMessageService().send(player, "bot-skin-updated", "&bZmieniono skin bota.",
                        Map.of("bot", bot.getId(), "skin", input));
                plugin.getGuiManager().openBotEditMenu(player, bot);
            });
            case 21 -> {
                if (click.isRightClick()) {
                    plugin.getChatInputManager().requestInput(player, "&dWpisz nowy prefix bota (np. &8[&bTryb&8] &7lub 'brak'):", input -> {
                        bot.setPrefix(input.equalsIgnoreCase("brak") ? "" : InputValidator.sanitizeDisplayText(input, 32));
                        plugin.getBotManager().refreshBot(bot);
                        plugin.getBotManager().saveBots();
                        plugin.getGuiManager().openBotEditMenu(player, bot);
                    });
                } else {
                    plugin.getChatInputManager().requestInput(player, "&bWpisz nową wyświetlaną nazwę bota:", input -> {
                        bot.setDisplayName(InputValidator.sanitizeDisplayText(input, 48));
                        plugin.getBotManager().refreshBot(bot);
                        plugin.getBotManager().saveBots();
                        plugin.getMessageService().send(player, "bot-name-updated", "&bZmieniono nazwę bota.",
                                Map.of("bot", bot.getId(), "name", bot.getDisplayName()));
                        plugin.getGuiManager().openBotEditMenu(player, bot);
                    });
                }
            }
            case 22 -> plugin.getGuiManager().openBehaviorMenu(player, bot);
            case 23 -> {
                if (click.isRightClick()) {
                    plugin.getBotManager().updateBotLocation(bot, player.getLocation());
                    plugin.getMessageService().sendDirect(player, "&bPrzeniesiono bota &f" + bot.getId() + " &bdo Twojej pozycji.");
                    plugin.getGuiManager().openBotEditMenu(player, bot);
                } else {
                    Location loc = bot.getLocation().toBukkit();
                    if (loc != null) {
                        player.closeInventory();
                        player.teleportAsync(loc);
                        plugin.getMessageService().send(player, "bot-teleported", "&bPrzeteleportowano do bota.",
                                Map.of("bot", bot.getId()));
                    }
                }
            }
            case 24 -> plugin.getGuiManager().openHologramMenu(player, bot);
            case 25 -> plugin.getGuiManager().openWaypointMenu(player, bot);
            case 30 -> plugin.getGuiManager().openActionMenu(player, bot);
            case 31 -> {
                bot.setNameVisible(!bot.isNameVisible());
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBotEditMenu(player, bot);
            }
            case 32 -> {
                if (click.isRightClick()) {
                    bot.setPose(bot.getPose() == Pose.CROUCHING ? Pose.STANDING : Pose.CROUCHING);
                } else {
                    bot.setMainHand(bot.getMainHand() == MainHand.RIGHT ? MainHand.LEFT : MainHand.RIGHT);
                }
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBotEditMenu(player, bot);
            }
            case 45 -> plugin.getGuiManager().openBotListMenu(player, 0);
            case 53 -> {
                if (!plugin.getIntegrationManager().hasPermission(player, plugin.getConfigManager().getPermRemove())) {
                    plugin.getMessageService().send(player, "no-permission", "&cNie masz uprawnień.");
                    return;
                }
                plugin.getGuiManager().openDeleteConfirmMenu(player, bot);
            }
        }
    }

    private void handleBehaviorClick(Player player, String botId, int slot, ClickType click) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }
        int[] slots = {10, 11, 12, 14, 15, 16};
        BehaviorType[] types = BehaviorType.values();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) {
                bot.setBehavior(types[i]);
                if (types[i] == BehaviorType.FOLLOW && bot.getFollowTargetName() == null) {
                    bot.setFollowTargetName(player.getName());
                }
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBehaviorMenu(player, bot);
                return;
            }
        }
        switch (slot) {
            case 29 -> {
                bot.setLookAtPlayers(!bot.isLookAtPlayers());
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBehaviorMenu(player, bot);
            }
            case 31 -> {
                AnimationType[] all = AnimationType.values();
                int nextIdx = (bot.getAnimation().ordinal() + 1) % all.length;
                bot.setAnimation(all[nextIdx]);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBehaviorMenu(player, bot);
            }
            case 33 -> {
                double delta = click.isRightClick() ? -0.02 : 0.02;
                bot.setMoveSpeed(bot.getMoveSpeed() + delta);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openBehaviorMenu(player, bot);
            }
            case 36 -> plugin.getGuiManager().openBotEditMenu(player, bot);
        }
    }

    private void handleHologramClick(Player player, String botId, int slot, ClickType click) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }
        if (slot == 45) {
            plugin.getGuiManager().openBotEditMenu(player, bot);
            return;
        }
        if (slot == 47) {
            bot.setHologramEnabled(!bot.isHologramEnabled());
            plugin.getBotManager().refreshBot(bot);
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openHologramMenu(player, bot);
            return;
        }
        if (slot == 49) {
            plugin.getChatInputManager().requestInput(player, "&bWpisz nową linię tekstu hologramu (obsługuje & kolory):", input -> {
                bot.getHologramLines().add(InputValidator.sanitizeDisplayText(input, 96));
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openHologramMenu(player, bot);
            });
            return;
        }
        if (slot == 51) {
            double delta = click.isRightClick() ? -0.1 : 0.1;
            bot.setHologramYOffset(bot.getHologramYOffset() + delta);
            plugin.getBotManager().refreshBot(bot);
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openHologramMenu(player, bot);
            return;
        }
        if (slot == 53) {
            bot.getHologramLines().clear();
            bot.markDirty();
            plugin.getBotManager().refreshBot(bot);
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openHologramMenu(player, bot);
            return;
        }

        int[] inner = GuiManager.getInnerGridSlots();
        for (int i = 0; i < inner.length; i++) {
            if (inner[i] == slot && i < bot.getHologramLines().size()) {
                bot.getHologramLines().remove(i);
                bot.markDirty();
                plugin.getBotManager().refreshBot(bot);
                plugin.getBotManager().saveBots();
                plugin.getGuiManager().openHologramMenu(player, bot);
                return;
            }
        }
    }

    private void handleWaypointClick(Player player, String botId, int slot, ClickType click) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }
        if (slot == 45) {
            plugin.getGuiManager().openBotEditMenu(player, bot);
            return;
        }
        if (slot == 48) {
            bot.getWaypoints().add(new Waypoint(BotLocation.fromBukkit(player.getLocation()), 20));
            bot.markDirty();
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openWaypointMenu(player, bot);
            return;
        }
        if (slot == 50) {
            bot.setPatrolMode(bot.getPatrolMode() == PatrolMode.LOOP ? PatrolMode.PING_PONG : PatrolMode.LOOP);
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openWaypointMenu(player, bot);
            return;
        }
        if (slot == 53) {
            bot.getWaypoints().clear();
            bot.setCurrentWaypointIndex(0);
            bot.markDirty();
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openWaypointMenu(player, bot);
            return;
        }

        int[] inner = GuiManager.getInnerGridSlots();
        for (int i = 0; i < inner.length; i++) {
            if (inner[i] == slot && i < bot.getWaypoints().size()) {
                if (click.isRightClick()) {
                    bot.getWaypoints().remove(i);
                    bot.markDirty();
                    plugin.getBotManager().saveBots();
                    plugin.getGuiManager().openWaypointMenu(player, bot);
                } else {
                    Location target = bot.getWaypoints().get(i).getLocation().toBukkit();
                    if (target != null) {
                        player.closeInventory();
                        player.teleportAsync(target);
                    }
                }
                return;
            }
        }
    }

    private void handleActionClick(Player player, String botId, int slot, ClickType click) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }
        if (slot == 45) {
            plugin.getGuiManager().openBotEditMenu(player, bot);
            return;
        }
        if (slot == 53) {
            bot.getActions().clear();
            bot.markDirty();
            plugin.getBotManager().saveBots();
            plugin.getGuiManager().openActionMenu(player, bot);
            return;
        }

        ActionType addType = switch (slot) {
            case 47 -> ActionType.MESSAGE;
            case 48 -> ActionType.PLAYER_COMMAND;
            case 49 -> ActionType.CONSOLE_COMMAND;
            case 50 -> ActionType.VELOCITY_SERVER;
            case 51 -> ActionType.OPEN_GUI;
            default -> null;
        };
        if (addType != null) {
            plugin.getChatInputManager().requestInput(player,
                    "&bPodaj wartość dla akcji &f" + addType.name() + " &7(np. tekst, komenda lub nazwa serwera):", input -> {
                        bot.getActions().add(new BotAction(ActionTrigger.RIGHT_CLICK, addType, input));
                        bot.markDirty();
                        plugin.getBotManager().saveBots();
                        plugin.getMessageService().send(player, "bot-action-added", "&bDodano akcję dla bota.",
                                Map.of("bot", bot.getId()));
                        plugin.getGuiManager().openActionMenu(player, bot);
                    });
            return;
        }

        int[] inner = GuiManager.getInnerGridSlots();
        for (int i = 0; i < inner.length; i++) {
            if (inner[i] == slot && i < bot.getActions().size()) {
                if (click.isRightClick()) {
                    bot.getActions().remove(i);
                    bot.markDirty();
                    plugin.getBotManager().saveBots();
                    plugin.getGuiManager().openActionMenu(player, bot);
                } else {
                    player.closeInventory();
                    plugin.getActionExecutor().executeSingle(player, bot, bot.getActions().get(i));
                }
                return;
            }
        }
    }

    private void handleDeleteConfirmClick(Player player, String botId, int slot) {
        BotData bot = plugin.getBotManager().getBot(botId);
        if (bot == null) {
            plugin.getGuiManager().openBotListMenu(player, 0);
            return;
        }
        if (slot == 11) {
            plugin.getBotManager().removeBot(bot.getId());
            plugin.getMessageService().send(player, "bot-removed", "&7Bot został usunięty.", Map.of("bot", bot.getId()));
            plugin.getGuiManager().openBotListMenu(player, 0);
        } else if (slot == 15) {
            plugin.getGuiManager().openBotEditMenu(player, bot);
        }
    }
}
