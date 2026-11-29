package pl.darkmoon.bot.command;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.behavior.BehaviorType;
import pl.darkmoon.bot.config.ConfigManager;
import pl.darkmoon.bot.config.MessageService;
import pl.darkmoon.bot.model.ActionTrigger;
import pl.darkmoon.bot.model.ActionType;
import pl.darkmoon.bot.model.BotAction;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.BotLocation;
import pl.darkmoon.bot.model.Waypoint;
import pl.darkmoon.bot.util.InputValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Obsługa komend /darkmoonbot i /dmb wraz z pełnym autouzupełnianiem (TabCompleter) po polsku.
 */
public final class DarkMoonCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "create", "remove", "list", "tp", "skin", "setskin",
            "behavior", "look", "patrol", "stop", "reload", "edit",
            "spawn", "despawn", "info", "setname", "sethologram",
            "waypoint", "action", "gui", "tphere", "follow", "help"
    );

    private final DarkMoonBotPlugin plugin;

    public DarkMoonCommand(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        ConfigManager cfg = plugin.getConfigManager();
        MessageService msg = plugin.getMessageService();

        if (!plugin.getIntegrationManager().hasPermission(sender, cfg.getPermUse())) {
            msg.send(sender, "no-permission", "&cNie masz uprawnień do użycia tej funkcji.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create" -> handleCreate(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "list" -> handleList(sender);
            case "tp" -> handleTeleport(sender, args);
            case "tphere" -> handleTeleportHere(sender, args);
            case "skin", "setskin" -> handleSkin(sender, args);
            case "behavior" -> handleBehavior(sender, args);
            case "look" -> handleLook(sender, args);
            case "patrol" -> handlePatrol(sender, args);
            case "stop" -> handleStop(sender, args);
            case "follow" -> handleFollow(sender, args);
            case "reload" -> handleReload(sender);
            case "edit" -> handleEdit(sender, args);
            case "spawn" -> handleSpawn(sender, args);
            case "despawn" -> handleDespawn(sender, args);
            case "info" -> handleInfo(sender, args);
            case "setname" -> handleSetName(sender, args);
            case "sethologram" -> handleSetHologram(sender, args);
            case "waypoint" -> handleWaypoint(sender, args);
            case "action" -> handleAction(sender, args);
            case "gui" -> handleGui(sender);
            default -> sendHelp(sender, label);
        }
        return true;
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermCreate())) return;
        Player player = requirePlayer(sender);
        if (player == null) return;

        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb create <nick>");
            return;
        }
        String name = args[1];
        if (!InputValidator.isValidBotId(name)) {
            plugin.getMessageService().send(sender, "invalid-name", "&cNieprawidłowa nazwa bota.");
            return;
        }
        if (plugin.getBotManager().getBot(name) != null) {
            plugin.getMessageService().send(sender, "bot-already-exists", "&cBot o nazwie &f{bot} &cjuż istnieje.", Map.of("bot", name));
            return;
        }
        if (plugin.getBotManager().getBotCount() >= plugin.getConfigManager().getMaxBots()) {
            plugin.getMessageService().send(sender, "bot-limit-reached", "&cOsiągnięto limit botów (&f{limit}&c).",
                    Map.of("limit", String.valueOf(plugin.getConfigManager().getMaxBots())));
            return;
        }
        if (plugin.getConfigManager().isWorldDisabled(player.getWorld().getName())) {
            plugin.getMessageService().send(sender, "world-disabled", "&cBoty są wyłączone w tym świecie.");
            return;
        }

        BotData bot = plugin.getBotManager().createBot(name, player.getLocation());
        plugin.getMessageService().send(sender, "bot-created", "&bBot &f{bot} &bzostał utworzony.", Map.of("bot", bot.getId()));
    }

    private void handleRemove(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermRemove())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb remove <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        plugin.getBotManager().removeBot(bot.getId());
        plugin.getMessageService().send(sender, "bot-removed", "&7Bot &f{bot} &7został usunięty.", Map.of("bot", bot.getId()));
    }

    private void handleList(CommandSender sender) {
        var bots = plugin.getBotManager().getAllBots();
        plugin.getMessageService().sendDirect(sender, "&bLista botów DarkMoonBot &8(&f" + bots.size() + "&8):");
        if (bots.isEmpty()) {
            plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Brak utworzonych botów.");
            return;
        }
        for (BotData bot : bots) {
            boolean spawned = plugin.getBotManager().isSpawned(bot);
            String state = !bot.isEnabled() ? "&cWyłączony" : (spawned ? "&aAktywny" : "&eOczekujący");
            plugin.getMessageService().sendRaw(sender, String.format(
                    "&8  ▸ &b%s &8| %s &8| &d%s &8| &7%s (%.1f, %.1f, %.1f)",
                    bot.getId(), state, bot.getBehavior().name(),
                    bot.getLocation().getWorldName(),
                    bot.getLocation().getX(), bot.getLocation().getY(), bot.getLocation().getZ()
            ));
        }
    }

    private void handleTeleport(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb tp <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        Location loc = bot.getLocation().toBukkit();
        if (loc == null) {
            plugin.getMessageService().sendDirect(sender, "&cŚwiat bota nie jest aktualnie załadowany.");
            return;
        }
        player.teleportAsync(loc);
        plugin.getMessageService().send(sender, "bot-teleported", "&bPrzeteleportowano do bota &f{bot}&b.", Map.of("bot", bot.getId()));
    }

    private void handleTeleportHere(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb tphere <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        plugin.getBotManager().updateBotLocation(bot, player.getLocation());
        plugin.getMessageService().sendDirect(sender, "&bPrzeniesiono bota &f" + bot.getId() + " &bdo Twojej pozycji.");
    }

    private void handleSkin(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 3) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb skin <nick> <skin>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        String skinName = args[2];
        if (!InputValidator.isValidSkinName(skinName)) {
            plugin.getMessageService().send(sender, "bot-skin-failed", "&cNie udało się pobrać skina &f{skin}&c.", Map.of("skin", skinName));
            return;
        }

        bot.setSkin(skinName);
        bot.setSkinTextureValue(null);
        bot.setSkinTextureSignature(null);
        plugin.getMessageService().send(sender, "bot-skin-updating", "&7Pobieranie skina &b{skin} &7dla bota &f{bot}&7...",
                Map.of("bot", bot.getId(), "skin", skinName));

        Mannequin entity = plugin.getBotManager().getEntity(bot);
        if (entity != null && entity.isValid()) {
            plugin.getSkinService().applySkinAsync(bot, entity).thenAccept(ok ->
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (ok) {
                            plugin.getBotManager().saveBots();
                            plugin.getMessageService().send(sender, "bot-skin-updated", "&bZmieniono skin bota &f{bot} &bna &f{skin}&b.",
                                    Map.of("bot", bot.getId(), "skin", skinName));
                        } else {
                            plugin.getMessageService().send(sender, "bot-skin-failed", "&cNie udało się pobrać skina &f{skin}&c.",
                                    Map.of("skin", skinName));
                        }
                    }));
        } else {
            plugin.getBotManager().saveBots();
            plugin.getMessageService().send(sender, "bot-skin-updated", "&bZmieniono skin bota &f{bot} &bna &f{skin}&b.",
                    Map.of("bot", bot.getId(), "skin", skinName));
        }
    }

    private void handleBehavior(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 3) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb behavior <nick> <STATIC|LOOK_AT_PLAYERS|WALK|PATROL|FOLLOW|RANDOM>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        BehaviorType parsed = BehaviorType.fromString(args[2], null);
        if (parsed == null) {
            plugin.getMessageService().send(sender, "invalid-behavior", "&cNieprawidłowy tryb zachowania.");
            return;
        }
        bot.setBehavior(parsed);
        if (parsed == BehaviorType.FOLLOW && bot.getFollowTargetName() == null && sender instanceof Player p) {
            bot.setFollowTargetName(p.getName());
        }
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-behavior-updated", "&bZmieniono tryb bota &f{bot} &bna &f{behavior}&b.",
                Map.of("bot", bot.getId(), "behavior", parsed.name()));
    }

    private void handleLook(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 3) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb look <nick> <true/false>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        String raw = args[2].toLowerCase(Locale.ROOT);
        if (!raw.equals("true") && !raw.equals("false")) {
            plugin.getMessageService().send(sender, "invalid-boolean", "&cPodaj wartość &ftrue &club &ffalse&c.");
            return;
        }
        boolean val = Boolean.parseBoolean(raw);
        bot.setLookAtPlayers(val);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-look-updated", "&bObserwacja graczy dla bota &f{bot}&b: &f{state}&b.",
                Map.of("bot", bot.getId(), "state", val ? "WŁĄCZONA" : "WYŁĄCZONA"));
    }

    private void handlePatrol(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb patrol <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        if (bot.getWaypoints().isEmpty()) {
            plugin.getMessageService().sendDirect(sender, "&cBot &f" + bot.getId() + " &cnie ma jeszcze punktów trasy. Użyj &b/dmb waypoint " + bot.getId() + " add&c.");
            return;
        }
        bot.setBehavior(BehaviorType.PATROL);
        bot.setCurrentWaypointIndex(0);
        bot.setPauseTicksRemaining(0);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-patrol-started", "&bBot &f{bot} &brozpoczął patrol trasy.", Map.of("bot", bot.getId()));
    }

    private void handleStop(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb stop <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        bot.setBehavior(BehaviorType.STATIC);
        bot.setRandomTarget(null);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-stopped", "&7Bot &f{bot} &7został zatrzymany w trybie STATIC.", Map.of("bot", bot.getId()));
    }

    private void handleFollow(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 3) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb follow <nick> <gracz|off>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        if (args[2].equalsIgnoreCase("off")) {
            bot.setFollowTargetName(null);
            bot.setBehavior(BehaviorType.STATIC);
            plugin.getBotManager().saveBots();
            plugin.getMessageService().send(sender, "bot-stopped", "&7Wyłączono podążanie dla bota &f{bot}&7.", Map.of("bot", bot.getId()));
            return;
        }
        bot.setFollowTargetName(args[2]);
        bot.setBehavior(BehaviorType.FOLLOW);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().sendDirect(sender, "&bBot &f" + bot.getId() + " &bpodąża teraz za graczem &f" + args[2] + "&b.");
    }

    private void handleReload(CommandSender sender) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermReload())) return;
        plugin.reloadPlugin();
        plugin.getMessageService().send(sender, "reloaded", "&bKonfiguracja została przeładowana.");
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb edit <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        plugin.getGuiManager().openBotEditMenu(player, bot);
    }

    private void handleSpawn(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb spawn <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        bot.setEnabled(true);
        bot.setVisible(true);
        plugin.getBotManager().spawnBot(bot);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-spawned", "&bBot &f{bot} &bzostał zespawnowany.", Map.of("bot", bot.getId()));
    }

    private void handleDespawn(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb despawn <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        plugin.getBotManager().despawnBot(bot);
        bot.setEnabled(false);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-despawned", "&7Bot &f{bot} &7został odspawnowany.", Map.of("bot", bot.getId()));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb info <nick>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        boolean spawned = plugin.getBotManager().isSpawned(bot);
        plugin.getMessageService().sendDirect(sender, "&bInformacje o bocie &f" + bot.getId() + "&b:");
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Wyświetlana nazwa: &f" + bot.getFullFormattedName());
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Status: " + (bot.isEnabled() ? (spawned ? "&aZespawnowany" : "&eOczekujący") : "&cWyłączony"));
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Skin: &f" + bot.getSkin());
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Tryb: &d" + bot.getBehavior().name() + " &8(" + bot.getBehavior().getPolishName() + ")");
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Obserwacja graczy: " + (bot.isLookAtPlayers() ? "&aTAK" : "&cNIE") + " &8(" + bot.getLookRange() + " kratek)");
        plugin.getMessageService().sendRaw(sender, String.format("&8  ▸ &7Lokalizacja: &f%s (%.2f, %.2f, %.2f)",
                bot.getLocation().getWorldName(), bot.getLocation().getX(), bot.getLocation().getY(), bot.getLocation().getZ()));
        plugin.getMessageService().sendRaw(sender, "&8  ▸ &7Hologram: &f" + bot.getHologramLines().size() + " linii &8| &7Waypointy: &f" + bot.getWaypoints().size() + " &8| &7Akcje: &f" + bot.getActions().size());
    }

    private void handleSetName(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 3) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb setname <nick> <nowa nazwa>");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        String newName = InputValidator.sanitizeDisplayText(joinArgs(args, 2), 48);
        bot.setDisplayName(newName);
        plugin.getBotManager().refreshBot(bot);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-name-updated", "&bZmieniono wyświetlaną nazwę bota &f{bot} &bna &f{name}&b.",
                Map.of("bot", bot.getId(), "name", newName));
    }

    private void handleSetHologram(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb sethologram <nick> [add|set|clear|toggle] [tekst]");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        if (args.length == 2) {
            if (sender instanceof Player player) {
                plugin.getGuiManager().openHologramMenu(player, bot);
            } else {
                plugin.getMessageService().sendDirect(sender, "&7Użycie z konsoli: &b/dmb sethologram <nick> <add|set|clear|toggle> [tekst]");
            }
            return;
        }

        String op = args[2].toLowerCase(Locale.ROOT);
        switch (op) {
            case "clear" -> {
                bot.getHologramLines().clear();
                bot.markDirty();
            }
            case "toggle" -> bot.setHologramEnabled(!bot.isHologramEnabled());
            case "add" -> {
                if (args.length < 4) {
                    plugin.getMessageService().sendDirect(sender, "&cPodaj treść linii hologramu.");
                    return;
                }
                bot.getHologramLines().add(InputValidator.sanitizeDisplayText(joinArgs(args, 3), 96));
                bot.markDirty();
            }
            case "set" -> {
                if (args.length < 4) {
                    plugin.getMessageService().sendDirect(sender, "&cPodaj treść hologramu (linie oddziel znakiem |).");
                    return;
                }
                bot.getHologramLines().clear();
                for (String line : joinArgs(args, 3).split("\\|")) {
                    bot.getHologramLines().add(InputValidator.sanitizeDisplayText(line, 96));
                }
                bot.markDirty();
            }
            default -> {
                bot.getHologramLines().clear();
                for (String line : joinArgs(args, 2).split("\\|")) {
                    bot.getHologramLines().add(InputValidator.sanitizeDisplayText(line, 96));
                }
                bot.markDirty();
            }
        }
        plugin.getBotManager().refreshBot(bot);
        plugin.getBotManager().saveBots();
        plugin.getMessageService().send(sender, "bot-hologram-updated", "&bZaktualizowano hologram bota &f{bot}&b.", Map.of("bot", bot.getId()));
    }

    private void handleWaypoint(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb waypoint <nick> [add|clear|list|remove <nr>]");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        if (args.length == 2) {
            if (sender instanceof Player player) {
                plugin.getGuiManager().openWaypointMenu(player, bot);
            } else {
                plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb waypoint <nick> <clear|list>");
            }
            return;
        }

        String op = args[2].toLowerCase(Locale.ROOT);
        switch (op) {
            case "add" -> {
                Player player = requirePlayer(sender);
                if (player == null) return;
                bot.getWaypoints().add(new Waypoint(BotLocation.fromBukkit(player.getLocation()), 20));
                bot.markDirty();
                plugin.getBotManager().saveBots();
                plugin.getMessageService().send(sender, "bot-waypoint-added", "&bDodano punkt trasy (&f#{index}&b) dla bota &f{bot}&b.",
                        Map.of("bot", bot.getId(), "index", String.valueOf(bot.getWaypoints().size())));
            }
            case "clear" -> {
                bot.getWaypoints().clear();
                bot.setCurrentWaypointIndex(0);
                bot.markDirty();
                plugin.getBotManager().saveBots();
                plugin.getMessageService().send(sender, "bot-waypoint-cleared", "&7Wyczyszczono punkty trasy bota &f{bot}&7.",
                        Map.of("bot", bot.getId()));
            }
            case "remove" -> {
                if (args.length < 4) {
                    plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb waypoint <nick> remove <numer>");
                    return;
                }
                try {
                    int idx = Integer.parseInt(args[3]) - 1;
                    if (idx < 0 || idx >= bot.getWaypoints().size()) {
                        plugin.getMessageService().sendDirect(sender, "&cNieprawidłowy numer punktu.");
                        return;
                    }
                    bot.getWaypoints().remove(idx);
                    bot.markDirty();
                    plugin.getBotManager().saveBots();
                    plugin.getMessageService().sendDirect(sender, "&7Usunięto punkt #" + (idx + 1) + " z trasy bota &f" + bot.getId() + "&7.");
                } catch (NumberFormatException ex) {
                    plugin.getMessageService().sendDirect(sender, "&cPodaj poprawny numer punktu.");
                }
            }
            case "list" -> {
                plugin.getMessageService().sendDirect(sender, "&bPunkty trasy bota &f" + bot.getId() + "&b:");
                List<Waypoint> wps = bot.getWaypoints();
                for (int i = 0; i < wps.size(); i++) {
                    BotLocation loc = wps.get(i).getLocation();
                    plugin.getMessageService().sendRaw(sender, String.format("&8  #%d &7%s (%.1f, %.1f, %.1f)",
                            i + 1, loc.getWorldName(), loc.getX(), loc.getY(), loc.getZ()));
                }
            }
            default -> plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb waypoint <nick> [add|clear|list|remove <nr>]");
        }
    }

    private void handleAction(CommandSender sender, String[] args) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        if (args.length < 2) {
            plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb action <nick> [add <typ> <wartość>|clear|list]");
            return;
        }
        BotData bot = requireBot(sender, args[1]);
        if (bot == null) return;

        if (args.length == 2) {
            if (sender instanceof Player player) {
                plugin.getGuiManager().openActionMenu(player, bot);
            } else {
                plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb action <nick> <add|clear|list>");
            }
            return;
        }

        String op = args[2].toLowerCase(Locale.ROOT);
        switch (op) {
            case "add" -> {
                if (args.length < 5) {
                    plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb action <nick> add <MESSAGE|PLAYER_COMMAND|CONSOLE_COMMAND|VELOCITY_SERVER|OPEN_GUI|TITLE|ACTIONBAR|TELEPORT> <wartość>");
                    return;
                }
                ActionType type = ActionType.fromString(args[3], null);
                if (type == null) {
                    plugin.getMessageService().sendDirect(sender, "&cNieprawidłowy typ akcji.");
                    return;
                }
                String value = joinArgs(args, 4);
                bot.getActions().add(new BotAction(ActionTrigger.RIGHT_CLICK, type, value));
                bot.markDirty();
                plugin.getBotManager().saveBots();
                plugin.getMessageService().send(sender, "bot-action-added", "&bDodano akcję dla bota &f{bot}&b.", Map.of("bot", bot.getId()));
            }
            case "clear" -> {
                bot.getActions().clear();
                bot.markDirty();
                plugin.getBotManager().saveBots();
                plugin.getMessageService().sendDirect(sender, "&7Wyczyszczono akcje bota &f" + bot.getId() + "&7.");
            }
            case "list" -> {
                plugin.getMessageService().sendDirect(sender, "&bAkcje bota &f" + bot.getId() + "&b:");
                for (int i = 0; i < bot.getActions().size(); i++) {
                    BotAction act = bot.getActions().get(i);
                    plugin.getMessageService().sendRaw(sender, "&8  #" + (i + 1) + " &d" + act.getTrigger().name()
                            + " &8-> &b" + act.getType().name() + "&8: &f" + act.getValue());
                }
            }
            default -> plugin.getMessageService().sendDirect(sender, "&7Użycie: &b/dmb action <nick> [add <typ> <wartość>|clear|list]");
        }
    }

    private void handleGui(CommandSender sender) {
        if (!checkPerm(sender, plugin.getConfigManager().getPermEdit())) return;
        Player player = requirePlayer(sender);
        if (player == null) return;
        plugin.getGuiManager().openBotListMenu(player, 0);
    }

    private void sendHelp(CommandSender sender, String label) {
        plugin.getMessageService().sendDirect(sender, "&b&lDarkMoonBot &8— &fLista komend:");
        List<String> lines = List.of(
                "&b/" + label + " gui &8- &7Otwiera panel administracyjny GUI",
                "&b/" + label + " create <nick> &8- &7Tworzy nowego bota w miejscu gracza",
                "&b/" + label + " remove <nick> &8- &7Usuwa bota",
                "&b/" + label + " list &8- &7Wyświetla listę botów",
                "&b/" + label + " edit <nick> &8- &7Otwiera menu edycji bota",
                "&b/" + label + " tp <nick> &8/ &btphere <nick> &8- &7Teleportacja do lub przeniesienie bota",
                "&b/" + label + " skin <nick> <skin> &8- &7Zmienia skin bota",
                "&b/" + label + " setname <nick> <nazwa> &8- &7Ustawia wyświetlaną nazwę",
                "&b/" + label + " behavior <nick> <tryb> &8- &7Ustawia tryb zachowania",
                "&b/" + label + " look <nick> <true/false> &8- &7Przełącza obserwację graczy",
                "&b/" + label + " patrol <nick> &8/ &bstop <nick> &8- &7Uruchamia lub zatrzymuje patrol",
                "&b/" + label + " spawn <nick> &8/ &bdespawn <nick> &8- &7Spawnuje lub ukrywa bota",
                "&b/" + label + " sethologram <nick> &8- &7Edytuje hologram bota",
                "&b/" + label + " waypoint <nick> &8- &7Zarządza trasą bota",
                "&b/" + label + " action <nick> &8- &7Zarządza akcjami kliknięcia",
                "&b/" + label + " info <nick> &8- &7Szczegóły bota",
                "&b/" + label + " reload &8- &7Przeładowuje config.yml oraz bots.yml"
        );
        for (String line : lines) {
            plugin.getMessageService().sendRaw(sender, "  " + line);
        }
    }

    private boolean checkPerm(CommandSender sender, String permission) {
        if (!plugin.getIntegrationManager().hasPermission(sender, permission)) {
            plugin.getMessageService().send(sender, "no-permission", "&cNie masz uprawnień do użycia tej funkcji.");
            return false;
        }
        return true;
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.getMessageService().send(sender, "only-players", "&cTa komenda może zostać użyta wyłącznie przez gracza.");
        return null;
    }

    private BotData requireBot(CommandSender sender, String id) {
        BotData bot = plugin.getBotManager().getBot(id);
        if (bot == null) {
            plugin.getMessageService().send(sender, "bot-not-found", "&cNie znaleziono bota o nazwie &f{bot}&c.", Map.of("bot", id));
            return null;
        }
        return bot;
    }

    private static String joinArgs(String[] args, int start) {
        return String.join(" ", Arrays.copyOfRange(args, start, args.length));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(prefix))
                    .collect(Collectors.toList());
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && !sub.equals("list") && !sub.equals("reload") && !sub.equals("gui") && !sub.equals("create") && !sub.equals("help")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return plugin.getBotManager().getAllBots().stream()
                    .map(BotData::getId)
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }

        if (args.length == 3) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            return switch (sub) {
                case "behavior" -> Arrays.stream(BehaviorType.values())
                        .map(Enum::name)
                        .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(prefix))
                        .collect(Collectors.toList());
                case "look" -> List.of("true", "false").stream()
                        .filter(s -> s.startsWith(prefix))
                        .collect(Collectors.toList());
                case "sethologram" -> List.of("add", "set", "clear", "toggle").stream()
                        .filter(s -> s.startsWith(prefix))
                        .collect(Collectors.toList());
                case "waypoint" -> List.of("add", "remove", "clear", "list").stream()
                        .filter(s -> s.startsWith(prefix))
                        .collect(Collectors.toList());
                case "action" -> List.of("add", "clear", "list").stream()
                        .filter(s -> s.startsWith(prefix))
                        .collect(Collectors.toList());
                case "follow" -> {
                    List<String> names = new ArrayList<>();
                    names.add("off");
                    plugin.getServer().getOnlinePlayers().forEach(p -> names.add(p.getName()));
                    yield names.stream().filter(n -> n.toLowerCase(Locale.ROOT).startsWith(prefix)).collect(Collectors.toList());
                }
                default -> List.of();
            };
        }

        if (args.length == 4 && sub.equals("action") && args[2].equalsIgnoreCase("add")) {
            String prefix = args[3].toLowerCase(Locale.ROOT);
            return Arrays.stream(ActionType.values())
                    .map(Enum::name)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }

        return List.of();
    }
}
