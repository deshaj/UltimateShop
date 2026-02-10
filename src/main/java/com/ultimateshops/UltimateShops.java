package com.ultimateshops;

import com.ultimateshops.commands.ShopCommand;
import com.ultimateshops.commands.ShopTabCompleter;
import com.ultimateshops.inventory.gui.GUIListener;
import com.ultimateshops.inventory.gui.GUIManager;
import com.ultimateshops.managers.ConfigManager;
import com.ultimateshops.managers.SectionManager;
import com.ultimateshops.managers.ShopManager;
import com.ultimateshops.managers.TransactionLogger;
import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

@Getter
public class UltimateShops extends JavaPlugin {
    private ConfigManager configManager;
    private ShopManager shopManager;
    private SectionManager sectionManager;
    private TransactionLogger transactionLogger;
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
        this.guiManager = new GUIManager();
        
        loadAll();
        
        getCommand("shop").setExecutor(new ShopCommand(this));
        getCommand("shop").setTabCompleter(new ShopTabCompleter(this));
        
        Bukkit.getPluginManager().registerEvents(new GUIListener(guiManager), this);
        
        getLogger().info("UltimateShops enabled successfully!");
    }
    
    @Override
    public void onDisable() {
        if (guiManager != null) {
            guiManager.closeAllInventories();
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
    
    public void reload() {
        guiManager.closeAllInventories();
        configManager.loadConfigs();
        loadAll();
    }
}