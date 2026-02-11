package com.ultimateshops;

import com.ultimateshops.commands.ShopCommand;
import com.ultimateshops.commands.ShopTabCompleter;
import com.ultimateshops.inventory.gui.GUIListener;
import com.ultimateshops.inventory.gui.GUIManager;
import com.ultimateshops.managers.ConfigManager;
import com.ultimateshops.managers.PlayerDataManager;
import com.ultimateshops.managers.SectionManager;
import com.ultimateshops.managers.ShopManager;
import com.ultimateshops.managers.TransactionLogger;
import com.ultimateshops.models.Shop;
import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

@Getter
public class UltimateShops extends JavaPlugin {
    private ConfigManager configManager;
    private ShopManager shopManager;
    private SectionManager sectionManager;
    private TransactionLogger transactionLogger;
    private PlayerDataManager playerDataManager;
    private GUIManager guiManager;
    private Economy economy;
    
    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("Vault not found! Disabling plugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        this.configManager = new ConfigManager(this);
        this.shopManager = new ShopManager(this);
        this.sectionManager = new SectionManager(this);
        this.transactionLogger = new TransactionLogger(this);
        this.playerDataManager = new PlayerDataManager(this);
        this.guiManager = new GUIManager();
        
        loadAll();
        
        getCommand("shop").setExecutor(new ShopCommand(this));
        getCommand("shop").setTabCompleter(new ShopTabCompleter(this));
        
        registerShopCommands();
        
        Bukkit.getPluginManager().registerEvents(new GUIListener(guiManager), this);
        
        getLogger().info("UltimateShops enabled successfully!");
    }
    
    @Override
    public void onDisable() {
        if (guiManager != null) {
            guiManager.closeAllInventories();
        }
        if (playerDataManager != null) {
            playerDataManager.clearCache();
        }
        getLogger().info("UltimateShops disabled successfully!");
    }
    
    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }
    
    private void loadAll() {
        shopManager.loadShops();
        shopManager.loadInventories();
        sectionManager.loadSections();
    }
    
    private void registerShopCommands() {
        try {
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap) commandMapField.get(Bukkit.getServer());
            
            for (Shop shop : shopManager.getAllShops()) {
                for (String cmd : shop.getCommands()) {
                    PluginCommand command = createPluginCommand(cmd);
                    command.setExecutor(new ShopCommand(this));
                    command.setTabCompleter(new ShopTabCompleter(this));
                    commandMap.register(cmd, "ultimateshops", command);
                }
            }
            
            getLogger().info("Registered shop commands successfully!");
        } catch (Exception e) {
            getLogger().warning("Failed to register shop commands: " + e.getMessage());
        }
    }
    
    private PluginCommand createPluginCommand(String name) throws Exception {
        Constructor<PluginCommand> constructor = PluginCommand.class.getDeclaredConstructor(String.class, org.bukkit.plugin.Plugin.class);
        constructor.setAccessible(true);
        return constructor.newInstance(name, this);
    }
    
    public void reload() {
        guiManager.closeAllInventories();
        playerDataManager.clearCache();
        configManager.loadConfigs();
        loadAll();
        registerShopCommands();
    }
}