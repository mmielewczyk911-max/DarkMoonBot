package pl.darkmoon.bot.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import pl.darkmoon.bot.DarkMoonBotPlugin;
import pl.darkmoon.bot.behavior.BehaviorType;
import pl.darkmoon.bot.model.BotAction;
import pl.darkmoon.bot.model.BotData;
import pl.darkmoon.bot.model.Waypoint;
import pl.darkmoon.bot.util.TextUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Buduje nowoczesne GUI administracyjne w estetyce DarkMoon (ciemny grafit, czerń, turkus, fiolet).
 */
public final class GuiManager {

    private static final int BOTS_PER_PAGE = 28;

    private final DarkMoonBotPlugin plugin;

    public GuiManager(DarkMoonBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void openBotListMenu(Player player, int page) {
        if (!plugin.getConfigManager().isGuiEnabled()) {
            plugin.getMessageService().send(player, "gui-disabled", "&cGUI administracyjne jest wyłączone w konfiguracji.");
            return;
        }
        List<BotData> allBots = new ArrayList<>(plugin.getBotManager().getAllBots());
        int totalPages = Math.max(1, (int) Math.ceil(allBots.size() / (double) BOTS_PER_PAGE));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));

        DarkMoonHolder holder = new DarkMoonHolder(MenuType.BOT_LIST, null, safePage);
        String title = plugin.getConfigManager().getGuiMainTitle() + " &8(" + (safePage + 1) + "/" + totalPages + ")";
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize(title));
        holder.setInventory(inv);

        applyDarkMoonFrame(inv);

        int[] innerSlots = getInnerGridSlots();
        int start = safePage * BOTS_PER_PAGE;
        for (int i = 0; i < innerSlots.length; i++) {
            int idx = start + i;
            if (idx >= allBots.size()) {
                break;
            }
            BotData bot = allBots.get(idx);
            boolean spawned = plugin.getBotManager().isSpawned(bot);

            ItemStack head = plugin.getSkinService().createBotHeadIcon(bot);
            ItemMeta meta = head.getItemMeta();
            if (meta != null) {
                meta.displayName(TextUtil.colorize("&b&l" + bot.getId() + " &8[" + (bot.isEnabled() ? "&aON" : "&cOFF") + "&8]"));
                List<String> lore = new ArrayList<>();
                lore.add("&8&m━━━━━━━━━━━━━━━━━━━━━━");
                lore.add("&7Nazwa: &f" + bot.getFullFormattedName());
                lore.add("&7Status: " + (spawned ? "&bZespawnowany" : "&7Odspawnowany"));
                lore.add("&7Tryb: &d" + bot.getBehavior().getPolishName());
                lore.add("&7Świat: &f" + bot.getLocation().getWorldName()
                        + String.format(" &8(%.1f, %.1f, %.1f)",
                        bot.getLocation().getX(), bot.getLocation().getY(), bot.getLocation().getZ()));
                lore.add("&7Skin: &f" + bot.getSkin());
                lore.add("&7Akcje: &f" + bot.getActions().size() + " &8| &7Waypointy: &f" + bot.getWaypoints().size());
                lore.add("&8&m━━━━━━━━━━━━━━━━━━━━━━");
                lore.add("&b▸ LPM: &fOtwórz edytor bota");
                lore.add("&d▸ PPM: &fTeleportuj do bota");
                lore.add("&7▸ Shift+PPM: &fWłącz / Wyłącz");
                meta.lore(TextUtil.colorizeList(lore));
                head.setItemMeta(meta);
            }
            inv.setItem(innerSlots[i], head);
        }

        // Dolny pasek narzędzi
        if (safePage > 0) {
            inv.setItem(45, createItem(Material.ARROW, "&b&l« Poprzednia strona", List.of("&7Kliknij, aby cofnąć")));
        }

        inv.setItem(48, createItem(Material.NETHER_STAR, "&b&l+ Dodaj nowego bota", List.of(
                "&7Utworzy bota w Twojej aktualnej lokalizacji.",
                "&8Wymaga uprawnienia: &fdmb.create"
        )));

        inv.setItem(49, createItem(Material.AMETHYST_SHARD, "&5&lStatystyki DarkMoonBot", List.of(
                "&7Wszystkich botów: &b" + plugin.getBotManager().getBotCount() + "&8/&f" + plugin.getConfigManager().getMaxBots(),
                "&7Aktywnych encji: &b" + plugin.getBotManager().getSpawnedCount(),
                "&7PlaceholderAPI: " + (plugin.getIntegrationManager().isPlaceholderApiEnabled() ? "&aAktywne" : "&7Brak")
        )));

        inv.setItem(50, createItem(Material.CLOCK, "&d&lPrzeładuj konfigurację", List.of(
                "&7Odświeża config.yml oraz bots.yml",
                "&8Wymaga uprawnienia: &fdmb.reload"
        )));

        if (safePage < totalPages - 1) {
            inv.setItem(53, createItem(Material.ARROW, "&b&lNastępna strona »", List.of("&7Kliknij, aby przejść dalej")));
        }

        player.openInventory(inv);
    }

    public void openBotEditMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.BOT_EDIT, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bEdycja&8] &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        boolean spawned = plugin.getBotManager().isSpawned(bot);

        // Podgląd profilu (slot 13)
        ItemStack profile = plugin.getSkinService().createBotHeadIcon(bot);
        ItemMeta meta = profile.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.colorize("&b&l" + bot.getId() + " &8— &fPodgląd"));
            meta.lore(TextUtil.colorizeList(List.of(
                    "&7Nazwa: &f" + bot.getFullFormattedName(),
                    "&7Prefix: &f" + (bot.getPrefix().isEmpty() ? "&8(brak)" : bot.getPrefix()),
                    "&7Opis: &f" + (bot.getDescription().isEmpty() ? "&8(ukryty)" : bot.getDescription()),
                    "&7Skin: &b" + bot.getSkin(),
                    "&7Tryb: &d" + bot.getBehavior().getPolishName(),
                    "&7Animacja: &f" + bot.getAnimation().getPolishName(),
                    "&7Świat: &f" + bot.getLocation().getWorldName()
            )));
            profile.setItemMeta(meta);
        }
        inv.setItem(13, profile);

        // Wiersz 3: Główne opcje wizualne i lokalizacji
        inv.setItem(19, createItem(
                bot.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                bot.isEnabled() ? "&a&lBot: WŁĄCZONY" : "&c&lBot: WYŁĄCZONY",
                List.of("&7Aktualnie: " + (spawned ? "&bZespawnowany" : "&7Odspawnowany"), "&b▸ Kliknij, aby przełączyć")
        ));

        inv.setItem(20, createItem(Material.PLAYER_HEAD, "&b&lZmień skin", List.of(
                "&7Aktualny skin: &f" + bot.getSkin(),
                "&b▸ Kliknij, aby podać nowy nick skina"
        )));

        inv.setItem(21, createItem(Material.NAME_TAG, "&b&lNazwa i Prefix", List.of(
                "&7Wyświetlana nazwa: &f" + bot.getDisplayName(),
                "&7Prefix: &f" + (bot.getPrefix().isEmpty() ? "&8brak" : bot.getPrefix()),
                "&b▸ LPM: &fZmień nazwę wyświetlaną",
                "&d▸ PPM: &fZmień prefix"
        )));

        inv.setItem(22, createItem(Material.COMPASS, "&d&lTryb zachowania", List.of(
                "&7Aktualny tryb: &d" + bot.getBehavior().getPolishName(),
                "&7Obserwacja graczy: " + (bot.isLookAtPlayers() ? "&aTAK" : "&cNIE"),
                "&7Animacja: &f" + bot.getAnimation().getPolishName(),
                "&b▸ Kliknij, aby skonfigurować"
        )));

        inv.setItem(23, createItem(Material.ENDER_PEARL, "&b&lPozycja i Teleportacja", List.of(
                String.format("&7Pozycja: &f%.1f, %.1f, %.1f", bot.getLocation().getX(), bot.getLocation().getY(), bot.getLocation().getZ()),
                "&b▸ LPM: &fTeleportuj mnie do bota",
                "&d▸ PPM: &fPrzenieś bota tutaj"
        )));

        inv.setItem(24, createItem(Material.OAK_SIGN, "&d&lEdytuj hologram", List.of(
                "&7Status: " + (bot.isHologramEnabled() ? "&aWłączony" : "&cWyłączony"),
                "&7Linii tekstu: &f" + bot.getHologramLines().size(),
                "&b▸ Kliknij, aby edytować"
        )));

        inv.setItem(25, createItem(Material.RAIL, "&b&lEdytuj trasę (Waypointy)", List.of(
                "&7Punktów na trasie: &f" + bot.getWaypoints().size(),
                "&7Tryb patrolu: &d" + bot.getPatrolMode().getPolishName(),
                "&b▸ Kliknij, aby zarządzać trasą"
        )));

        // Wiersz 4: Interakcje, widoczność nazwy, usuwanie
        inv.setItem(30, createItem(Material.AMETHYST_SHARD, "&5&lEdytuj interakcje", List.of(
                "&7Skonfigurowane akcje: &f" + bot.getActions().size(),
                "&b▸ Kliknij, aby dodać lub usunąć akcje"
        )));

        inv.setItem(31, createItem(
                bot.isNameVisible() ? Material.GLOWSTONE_DUST : Material.GUNPOWDER,
                "&b&lWidoczność nicku: " + (bot.isNameVisible() ? "&aTAK" : "&cNIE"),
                List.of("&7Przełącza widoczność nicku nad głową bota.")
        ));

        inv.setItem(32, createItem(Material.ARMOR_STAND, "&d&lRęka i Poza", List.of(
                "&7Główna ręka: &f" + bot.getMainHand().name(),
                "&7Poza: &f" + bot.getPose().name(),
                "&b▸ LPM: &fZmień rękę (L/P)",
                "&d▸ PPM: &fPrzełącz kucanie / stanie"
        )));

        inv.setItem(45, createItem(Material.ARROW, "&7« Powrót do listy botów", List.of("&7Wróć do głównego panelu")));
        inv.setItem(53, createItem(Material.BARRIER, "&c&lUsuń bota", List.of("&cTrwale usuwa bota z serwera.")));

        player.openInventory(inv);
    }

    public void openBehaviorMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.BEHAVIOR_SELECT, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 45, TextUtil.colorize("&8[&dTryb&8] &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        BehaviorType[] types = BehaviorType.values();
        int[] slots = {10, 11, 12, 14, 15, 16};
        Material[] icons = {
                Material.ANVIL,
                Material.ENDER_EYE,
                Material.LEATHER_BOOTS,
                Material.COMPASS,
                Material.LEAD,
                Material.ENDER_CHEST
        };

        for (int i = 0; i < types.length; i++) {
            BehaviorType type = types[i];
            boolean selected = bot.getBehavior() == type;
            inv.setItem(slots[i], createItem(
                    icons[i],
                    (selected ? "&b&l✓ " : "&f&l") + type.name() + " &8(" + type.getPolishName() + ")",
                    List.of(
                            "&7" + type.getDescription(),
                            selected ? "&aAktualnie aktywny" : "&b▸ Kliknij, aby ustawić"
                    )
            ));
        }

        inv.setItem(29, createItem(
                bot.isLookAtPlayers() ? Material.LIME_DYE : Material.GRAY_DYE,
                "&b&lObserwacja graczy: " + (bot.isLookAtPlayers() ? "&aWŁĄCZONA" : "&cWYŁĄCZONA"),
                List.of("&7Zasięg: &f" + bot.getLookRange() + " kratek", "&b▸ Kliknij, aby przełączyć")
        ));

        inv.setItem(31, createItem(Material.BLAZE_POWDER, "&d&lAnimacja: &f" + bot.getAnimation().getPolishName(), List.of(
                "&7Cykliczna animacja bota.",
                "&b▸ Kliknij, aby zmienić na następną"
        )));

        inv.setItem(33, createItem(Material.FEATHER, "&b&lPrędkość ruchu: &f" + String.format("%.2f", bot.getMoveSpeed()), List.of(
                "&b▸ LPM: &fZwiększ (+0.02)",
                "&d▸ PPM: &fZmniejsz (-0.02)"
        )));

        inv.setItem(36, createItem(Material.ARROW, "&7« Powrót do edycji bota", List.of()));
        player.openInventory(inv);
    }

    public void openHologramMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.HOLOGRAM_EDIT, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bHologram&8] &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        int[] inner = getInnerGridSlots();
        List<String> lines = bot.getHologramLines();
        for (int i = 0; i < Math.min(lines.size(), inner.length); i++) {
            inv.setItem(inner[i], createItem(Material.PAPER, "&bLinia #" + (i + 1), List.of(
                    "&f" + lines.get(i),
                    "&8&m----------------",
                    "&c▸ Kliknij, aby usunąć linię"
            )));
        }

        inv.setItem(45, createItem(Material.ARROW, "&7« Powrót", List.of()));
        inv.setItem(47, createItem(
                bot.isHologramEnabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                "&b&lHologram: " + (bot.isHologramEnabled() ? "&aWłączony" : "&cWyłączony"),
                List.of("&7Kliknij, aby przełączyć")
        ));
        inv.setItem(49, createItem(Material.EMERALD, "&b&l+ Dodaj linię tekstu", List.of("&7Otworzy wprowadzanie na czacie")));
        inv.setItem(51, createItem(Material.GHAST_TEAR, "&d&lWysokość Y: &f" + String.format("%.2f", bot.getHologramYOffset()), List.of(
                "&b▸ LPM: &fWyżej (+0.1)",
                "&d▸ PPM: &fNiżej (-0.1)"
        )));
        inv.setItem(53, createItem(Material.TNT, "&c&lWyczyść wszystkie linie", List.of("&cUsuwa cały tekst hologramu")));

        player.openInventory(inv);
    }

    public void openWaypointMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.WAYPOINT_EDIT, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&dTrasa&8] &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        int[] inner = getInnerGridSlots();
        List<Waypoint> wps = bot.getWaypoints();
        for (int i = 0; i < Math.min(wps.size(), inner.length); i++) {
            Waypoint wp = wps.get(i);
            inv.setItem(inner[i], createItem(Material.LIGHT_BLUE_DYE, "&bPunkt #" + (i + 1), List.of(
                    "&7Świat: &f" + wp.getLocation().getWorldName(),
                    String.format("&7XYZ: &f%.1f, %.1f, %.1f", wp.getLocation().getX(), wp.getLocation().getY(), wp.getLocation().getZ()),
                    "&7Pauza: &f" + wp.getPauseTicks() + " ticków",
                    "&b▸ LPM: &fTeleportuj do punktu",
                    "&c▸ PPM: &fUsuń punkt"
            )));
        }

        inv.setItem(45, createItem(Material.ARROW, "&7« Powrót", List.of()));
        inv.setItem(48, createItem(Material.EMERALD, "&b&l+ Dodaj moją pozycję", List.of("&7Dodaje aktualne współrzędne jako punkt trasy")));
        inv.setItem(50, createItem(Material.REPEATER, "&d&lTryb patrolu: &f" + bot.getPatrolMode().name(), List.of(
                "&7" + bot.getPatrolMode().getPolishName(),
                "&b▸ Kliknij, aby zmienić"
        )));
        inv.setItem(53, createItem(Material.TNT, "&c&lWyczyść trasę", List.of("&cUsuwa wszystkie punkty trasy")));

        player.openInventory(inv);
    }

    public void openActionMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.ACTION_EDIT, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&5Interakcje&8] &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        int[] inner = getInnerGridSlots();
        List<BotAction> actions = bot.getActions();
        for (int i = 0; i < Math.min(actions.size(), inner.length); i++) {
            BotAction action = actions.get(i);
            inv.setItem(inner[i], createItem(Material.AMETHYST_SHARD, "&dAkcja #" + (i + 1) + " &8[" + action.getType().name() + "]", List.of(
                    "&7Wyzwalacz: &b" + action.getTrigger().getPolishName(),
                    "&7Wartość: &f" + action.getValue(),
                    "&b▸ LPM: &fPrzetestuj akcję",
                    "&c▸ PPM: &fUsuń akcję"
            )));
        }

        inv.setItem(45, createItem(Material.ARROW, "&7« Powrót", List.of()));
        inv.setItem(47, createItem(Material.PAPER, "&b&l+ Wiadomość", List.of("&7Dodaje akcję MESSAGE")));
        inv.setItem(48, createItem(Material.COMMAND_BLOCK, "&d&l+ Komenda gracza", List.of("&7Dodaje akcję PLAYER_COMMAND")));
        inv.setItem(49, createItem(Material.REPEATING_COMMAND_BLOCK, "&5&l+ Komenda konsoli", List.of("&7Dodaje akcję CONSOLE_COMMAND")));
        inv.setItem(50, createItem(Material.ENDER_PEARL, "&b&l+ Serwer Velocity", List.of("&7Dodaje akcję VELOCITY_SERVER")));
        inv.setItem(51, createItem(Material.CHEST, "&d&l+ Menu DeluxeMenus", List.of("&7Dodaje akcję OPEN_GUI")));
        inv.setItem(53, createItem(Material.TNT, "&c&lWyczyść akcje", List.of("&cUsuwa wszystkie akcje bota")));

        player.openInventory(inv);
    }

    public void openDeleteConfirmMenu(Player player, BotData bot) {
        DarkMoonHolder holder = new DarkMoonHolder(MenuType.DELETE_CONFIRM, bot.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&c&lPotwierdź usunięcie: &f" + bot.getId()));
        holder.setInventory(inv);
        applyDarkMoonFrame(inv);

        inv.setItem(11, createItem(Material.RED_CONCRETE, "&c&lTAK, USUŃ BOTA", List.of("&7Bot &f" + bot.getId() + " &7zostanie trwale usunięty.")));
        inv.setItem(15, createItem(Material.GRAY_CONCRETE, "&7&lANULUJ", List.of("&7Wróć do edycji bota.")));

        player.openInventory(inv);
    }

    private void applyDarkMoonFrame(Inventory inv) {
        int size = inv.getSize();
        ItemStack blackGlass = createFiller(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack grayGlass = createFiller(Material.GRAY_STAINED_GLASS_PANE);
        ItemStack cyanGlass = createFiller(Material.CYAN_STAINED_GLASS_PANE);
        ItemStack purpleGlass = createFiller(Material.PURPLE_STAINED_GLASS_PANE);

        for (int slot = 0; slot < size; slot++) {
            int row = slot / 9;
            int col = slot % 9;
            boolean border = row == 0 || row == (size / 9) - 1 || col == 0 || col == 8;
            if (!border) {
                continue;
            }
            if ((row == 0 || row == (size / 9) - 1) && (col == 0 || col == 8)) {
                inv.setItem(slot, cyanGlass);
            } else if ((row == 0 || row == (size / 9) - 1) && (col == 1 || col == 7)) {
                inv.setItem(slot, purpleGlass);
            } else if ((row + col) % 2 == 0) {
                inv.setItem(slot, blackGlass);
            } else {
                inv.setItem(slot, grayGlass);
            }
        }
    }

    public static int[] getInnerGridSlots() {
        return new int[]{
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };
    }

    private ItemStack createFiller(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(" "));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.colorize(name));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(TextUtil.colorizeList(lore));
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }
}
