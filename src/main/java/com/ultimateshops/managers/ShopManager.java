package com.ultimateshops.managers;

import com.ultimateshops.UltimateShops;
import com.ultimateshops.enums.ItemType;
import com.ultimateshops.models.Shop;
import com.ultimateshops.models.ShopInventory;
import com.ultimateshops.models.ShopItem;
import com.ultimateshops.utils.ColorUtil;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopManager {
    private final UltimateShops plugin;
    @Getter
    private final Map<String, Shop> shops = new HashMap<>();
    @Getter
    private final Map<String, ShopInventory> inventories = new HashMap<>();
    private final Map<String, String> commandMap = new HashMap<>();
    
    public ShopManager(UltimateShops plugin) {
        this.plugin = plugin;
    }
    
    public void loadShops() {
        shops.clear();
        commandMap.clear();
        
        ConfigurationSection shopsSection = plugin.getConfig().getConfigurationSection("shops");
        if (shopsSection == null) {
            plugin.getLogger().warning("No shops configured in config.yml!");
            return;
        }
        
        for (String shopId : shopsSection.getKeys(false)) {
            ConfigurationSection shopSection = shopsSection.getConfigurationSection(shopId);
            if (shopSection != null) {
                Shop shop = new Shop();
                shop.setId(shopId);
                shop.setDisplayName(ColorUtil.translate(shopSection.getString("display-name", shopId)));
                shop.setInventoryId(shopSection.getString("inventory", shopId));
                shop.setCommands(shopSection.getStringList("commands"));
                
                shops.put(shopId, shop);
                
                for (String cmd : shop.getCommands()) {
                    commandMap.put(cmd.toLowerCase(), shopId);
                }
            }
        }
        
        plugin.getLogger().info("Loaded " + shops.size() + " shops from config.yml");
    }
    
    public void loadInventories() {
        inventories.clear();
        
        File invDir = new File(plugin.getDataFolder(), "inventories");
        if (!invDir.exists()) {
            invDir.mkdirs();
            plugin.saveResource("inventories/ExampleShop.yml", false);
            plugin.saveResource("inventories/GemShop.yml", false);
            plugin.saveResource("inventories/BlockShop.yml", false);
            plugin.saveResource("inventories/ToolShop.yml", false);
        }
        
        File[] invFiles = invDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (invFiles == null) return;
        
        for (File file : invFiles) {
            loadInventory(file);
        }
        
        plugin.getLogger().info("Loaded " + inventories.size() + " inventories");
    }
    
    private void loadInventory(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        
        String id = file.getName().replace(".yml", "");
        ShopInventory inventory = new ShopInventory();
        inventory.setId(id);
        inventory.setTitle(ColorUtil.translate(config.getString("title", "Shop")));
        inventory.setSize(config.getInt("size", 54));
        
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection != null) {
                    ShopItem item = loadShopItem(itemSection);
                    if (item != null) {
                        if (itemSection.contains("slot")) {
                            String slotStr = itemSection.getString("slot");
                            if (slotStr.contains(",")) {
                                for (String slot : slotStr.split(",")) {
                                    ShopItem clonedItem = cloneItem(item);
                                    clonedItem.setSlot(Integer.parseInt(slot.trim()));
                                    inventory.getItems().put(clonedItem.getSlot(), clonedItem);
                                }
                            } else {
                                item.setSlot(Integer.parseInt(slotStr));
                                inventory.getItems().put(item.getSlot(), item);
                            }
                        }
                    }
                }
            }
        }
        
        inventories.put(id, inventory);
    }
    
    private ShopItem loadShopItem(ConfigurationSection section) {
        ShopItem item = new ShopItem();
        
        String typeStr = section.getString("type", "ITEM");
        try {
            item.setType(ItemType.valueOf(typeStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            item.setType(ItemType.ITEM);
        }
        
        item.setMaterial(section.getString("material", "STONE"));
        item.setAmount(section.getInt("amount", 1));
        item.setSectionId(section.getString("section", ""));
        item.setCommands(section.getStringList("commands"));
        
        if (section.contains("prices")) {
            ConfigurationSection prices = section.getConfigurationSection("prices");
            if (prices != null) {
                item.setBuyPrice(prices.getDouble("buy", -1));
                item.setSellPrice(prices.getDouble("sell", -1));
            }
        }
        
        return item;
    }
    
    private ShopItem cloneItem(ShopItem item) {
        ShopItem cloned = new ShopItem();
        cloned.setType(item.getType());
        cloned.setMaterial(item.getMaterial());
        cloned.setAmount(item.getAmount());
        cloned.setSectionId(item.getSectionId());
        cloned.setCommands(new ArrayList<>(item.getCommands()));
        cloned.setBuyPrice(item.getBuyPrice());
        cloned.setSellPrice(item.getSellPrice());
        return cloned;
    }
    
    public Shop getShop(String id) {
        return shops.get(id);
    }
    
    public Shop getShopByCommand(String command) {
        String shopId = commandMap.get(command.toLowerCase());
        return shopId != null ? shops.get(shopId) : null;
    }
    
    public ShopInventory getInventory(String id) {
        return inventories.get(id);
    }
    
    public List<Shop> getAllShops() {
        return new ArrayList<>(shops.values());
    }
}