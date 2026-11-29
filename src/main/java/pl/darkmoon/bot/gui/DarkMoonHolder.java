package pl.darkmoon.bot.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Bezpieczny identyfikator ekwipunku GUI DarkMoonBot zapobiegający kolizjom z innymi pluginami.
 */
public final class DarkMoonHolder implements InventoryHolder {

    private final MenuType menuType;
    private final String botId;
    private final int page;
    private Inventory inventory;

    public DarkMoonHolder(MenuType menuType, String botId, int page) {
        this.menuType = menuType;
        this.botId = botId;
        this.page = page;
    }

    public MenuType getMenuType() {
        return menuType;
    }

    public String getBotId() {
        return botId;
    }

    public int getPage() {
        return page;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
