package pl.darkmoon.bot;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import pl.darkmoon.bot.behavior.BotController;
import pl.darkmoon.bot.command.DarkMoonCommand;
import pl.darkmoon.bot.config.BotStorage;
import pl.darkmoon.bot.config.ConfigManager;
import pl.darkmoon.bot.config.MessageService;
import pl.darkmoon.bot.gui.ChatInputManager;
import pl.darkmoon.bot.gui.GuiListener;
import pl.darkmoon.bot.gui.GuiManager;
import pl.darkmoon.bot.integration.IntegrationManager;
import pl.darkmoon.bot.listener.BotInteractionListener;
import pl.darkmoon.bot.listener.WorldLifecycleListener;
import pl.darkmoon.bot.service.ActionExecutor;
import pl.darkmoon.bot.service.BotManager;
import pl.darkmoon.bot.service.HologramService;
import pl.darkmoon.bot.service.SkinService;

/**
 * Główna klasa pluginu DarkMoonBot dla Paper 26.3.
 */
public final class DarkMoonBotPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private MessageService messageService;
    private BotStorage botStorage;
    private IntegrationManager integrationManager;
    private SkinService skinService;
    private HologramService hologramService;
    private BotManager botManager;
    private ActionExecutor actionExecutor;
    private BotController botController;
    private ChatInputManager chatInputManager;
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.messageService = new MessageService(this);
        this.botStorage = new BotStorage(this);
        this.integrationManager = new IntegrationManager(this);
        this.integrationManager.initialize();

        this.skinService = new SkinService(this);
        this.hologramService = new HologramService(this);
        this.botManager = new BotManager(this);
        this.actionExecutor = new ActionExecutor(this);
        this.botController = new BotController(this);
        this.chatInputManager = new ChatInputManager(this);
        this.guiManager = new GuiManager(this);

        registerCommands();
        registerListeners();

        this.botManager.loadBots();

        int spawnDelay = configManager.getStartupSpawnDelayTicks();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (isEnabled()) {
                this.botManager.spawnAllEligible();
                this.botController.start();
            }
        }, spawnDelay);

        getLogger().info("DarkMoonBot v" + getPluginMeta().getVersion() + " uruchomiony poprawnie na Paper 26.3.");
    }

    @Override
    public void onDisable() {
        if (botController != null) {
            botController.stop();
        }
        if (botManager != null) {
            botManager.saveBots();
            botManager.despawnAll();
            botManager.cleanupOrphansAcrossWorlds();
        }
        if (integrationManager != null) {
            integrationManager.shutdown();
        }
        if (skinService != null) {
            skinService.clearCache();
        }
        getLogger().info("DarkMoonBot został bezpiecznie wyłączony.");
    }

    public void reloadPlugin() {
        if (botController != null) {
            botController.stop();
        }
        configManager.load();
        botManager.loadBots();
        botManager.spawnAllEligible();
        botController.start();
    }

    private void registerCommands() {
        PluginCommand cmd = getCommand("darkmoonbot");
        if (cmd != null) {
            DarkMoonCommand executor = new DarkMoonCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }
    }

    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new BotInteractionListener(this), this);
        pm.registerEvents(new WorldLifecycleListener(this), this);
        pm.registerEvents(new GuiListener(this), this);
        pm.registerEvents(chatInputManager, this);
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public BotStorage getBotStorage() {
        return botStorage;
    }

    public IntegrationManager getIntegrationManager() {
        return integrationManager;
    }

    public SkinService getSkinService() {
        return skinService;
    }

    public HologramService getHologramService() {
        return hologramService;
    }

    public BotManager getBotManager() {
        return botManager;
    }

    public ActionExecutor getActionExecutor() {
        return actionExecutor;
    }

    public BotController getBotController() {
        return botController;
    }

    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }
}
