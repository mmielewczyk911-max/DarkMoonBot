package pl.darkmoon.bot.model;

import org.bukkit.Material;

/**
 * Pojedyncza akcja przypisana do bota i wykonywana w określonej kolejności.
 */
public final class BotAction {

    private ActionTrigger trigger;
    private ActionType type;
    private String value;
    private Material requiredItem;

    public BotAction(ActionTrigger trigger, ActionType type, String value, Material requiredItem) {
        this.trigger = trigger != null ? trigger : ActionTrigger.RIGHT_CLICK;
        this.type = type != null ? type : ActionType.MESSAGE;
        this.value = value != null ? value : "";
        this.requiredItem = requiredItem;
    }

    public BotAction(ActionTrigger trigger, ActionType type, String value) {
        this(trigger, type, value, null);
    }

    public ActionTrigger getTrigger() {
        return trigger;
    }

    public void setTrigger(ActionTrigger trigger) {
        this.trigger = trigger;
    }

    public ActionType getType() {
        return type;
    }

    public void setType(ActionType type) {
        this.type = type;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value != null ? value : "";
    }

    public Material getRequiredItem() {
        return requiredItem;
    }

    public void setRequiredItem(Material requiredItem) {
        this.requiredItem = requiredItem;
    }
}
