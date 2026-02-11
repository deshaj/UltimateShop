package com.ultimateshops.managers;

import com.ultimateshops.UltimateShops;
import com.ultimateshops.enums.ItemType;
import com.ultimateshops.models.Section;
import com.ultimateshops.models.ShopItem;
import com.ultimateshops.utils.ColorUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SectionManager {
    private final UltimateShops plugin;
    private final Map<String, Section> sections = new HashMap<>();
    
    public SectionManager(UltimateShops plugin) {
        this.plugin = plugin;
    }
    
    public void loadSections() {
        sections.clear();
        
        File sectionsDir = new File(plugin.getDataFolder(), "sections");
        if (!sectionsDir.exists()) {
            sectionsDir.mkdirs();
            new File(sectionsDir, "ExampleShop").mkdirs();
            new File(sectionsDir, "GemShop").mkdirs();
            new File(sectionsDir, "BlockShop").mkdirs();
            new File(sectionsDir, "ToolShop").mkdirs();
            
            plugin.saveResource("sections/ExampleShop/Food.yml", false);
            plugin.saveResource("sections/ExampleShop/Blocks.yml", false);
            plugin.saveResource("sections/GemShop/Treasures.yml", false);
            plugin.saveResource("sections/BlockShop/Building.yml", false);
            plugin.saveResource("sections/BlockShop/Decorative.yml", false);
            plugin.saveResource("sections/ToolShop/Tools.yml", false);
        }
        
        loadSectionsFromDirectory(sectionsDir);
        
        plugin.getLogger().info("Loaded " + sections.size() + " sections");
    }
    
    private void loadSectionsFromDirectory(File dir) {
        File[] subdirs = dir.listFiles(File::isDirectory);
        if (subdirs != null) {
            for (File subdir : subdirs) {
                String shopId = subdir.getName();
                File[] sectionFiles = subdir.listFiles((d, name) -> name.endsWith(".yml"));
                if (sectionFiles != null) {
                    for (File file : sectionFiles) {
                        loadSection(shopId, file);
                    }
                }
            }
        }
    }
    
    private void loadSection(String shopId, File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        
        String sectionId = file.getName().replace(".yml", "");
        Section section = new Section();
        section.setId(sectionId);
        section.setShopId(shopId);
        section.setTitle(ColorUtil.translate(config.getString("title", "Section")));
        section.setSize(config.getInt("size", 27));
        section.setOneTime(config.getBoolean("one-time", false));
        
        ConfigurationSection backSection = config.getConfigurationSection("back-button");
        if (backSection != null) {
            section.setBackButtonEnabled(backSection.getBoolean("enabled", true));
            section.setBackButtonSlot(backSection.getInt("slot", 22));
        }
        
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection != null) {
                    ShopItem item = loadShopItem(itemSection);
                    if (item != null) {
                        section.getItems().put(item.getSlot(), item);
                    }
                }
            }
        }
        
        sections.put(shopId + ":" + sectionId, section);
    }
    
    private ShopItem loadShopItem(ConfigurationSection section) {
        ShopItem item = new ShopItem();
        
        item.setSlot(section.getInt("slot", 0));
        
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
    
    public Section getSection(String shopId, String sectionId) {
        return sections.get(shopId + ":" + sectionId);
    }
    
    public List<Section> getAllSections(String shopId) {
        List<Section> result = new ArrayList<>();
        for (Map.Entry<String, Section> entry : sections.entrySet()) {
            if (entry.getValue().getShopId().equals(shopId)) {
                result.add(entry.getValue());
            }
        }
        return result;
    }
}