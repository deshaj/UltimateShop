package com.ultimateshops.managers;

import com.ultimateshops.UltimateShops;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {
    private final UltimateShops plugin;
    private final File dataFolder;
    private final Map<UUID, Set<String>> purchaseCache = new HashMap<>();
    
    public PlayerDataManager(UltimateShops plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }
    
    public boolean hasPurchased(UUID playerId, String shopId, String sectionId, int slot) {
        Set<String> purchases = purchaseCache.computeIfAbsent(playerId, k -> loadPurchases(playerId));
        String key = shopId + ":" + sectionId + ":" + slot;
        return purchases.contains(key);
    }
    
    public void recordPurchase(UUID playerId, String shopId, String sectionId, int slot) {
        Set<String> purchases = purchaseCache.computeIfAbsent(playerId, k -> loadPurchases(playerId));
        String key = shopId + ":" + sectionId + ":" + slot;
        purchases.add(key);
        savePurchases(playerId, purchases);
    }
    
    private Set<String> loadPurchases(UUID playerId) {
        File file = new File(dataFolder, playerId.toString() + ".yml");
        if (!file.exists()) {
            return new HashSet<>();
        }
        
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        return new HashSet<>(config.getStringList("purchases"));
    }
    
    private void savePurchases(UUID playerId, Set<String> purchases) {
        File file = new File(dataFolder, playerId.toString() + ".yml");
        YamlConfiguration config = new YamlConfiguration();
        config.set("purchases", new ArrayList<>(purchases));
        
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save purchase data for " + playerId + ": " + e.getMessage());
        }
    }
    
    public void clearCache() {
        purchaseCache.clear();
    }
}