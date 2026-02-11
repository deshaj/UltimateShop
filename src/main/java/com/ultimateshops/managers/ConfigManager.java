package com.ultimateshops.managers;

import com.cryptomorin.xseries.XSound;
import com.ultimateshops.UltimateShops;
import com.ultimateshops.utils.ColorUtil;
import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

@Getter
public class ConfigManager {
    private final UltimateShops plugin;
    private FileConfiguration config;
    private FileConfiguration messages;
    private final Map<String, String> messageCache = new HashMap<>();
    
    public ConfigManager(UltimateShops plugin) {
        this.plugin = plugin;
        loadConfigs();
    }
    
    public void loadConfigs() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration(messagesFile);
        
        loadMessages();
    }
    
    private void loadMessages() {
        messageCache.clear();
        for (String key : messages.getKeys(false)) {
            String value = messages.getString(key);
            if (value != null) {
                messageCache.put(key, ColorUtil.translate(value));
            }
        }
    }
    
    public String getMessage(String key) {
        String message = messageCache.get(key);
        if (message == null) {
            return key;
        }
        return message.replace("{prefix}", getPrefix());
    }
    
    public String getMessage(String key, String... replacements) {
        String message = getMessage(key);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                message = message.replace(replacements[i], replacements[i + 1]);
            }
        }
        return message;
    }
    
    public String getPrefix() {
        return messageCache.getOrDefault("prefix", "&8[&6UltimateShops&8]&r ");
    }
    
    public boolean debug() {
        return config.getBoolean("debug", false);
    }
    
    public void playSound(Player player, String type) {
        XSound sound = null;
        
        switch (type.toLowerCase()) {
            case "gui-open":
                sound = XSound.BLOCK_CHEST_OPEN;
                break;
            case "buy-success":
                sound = XSound.ENTITY_EXPERIENCE_ORB_PICKUP;
                break;
            case "sell-success":
                sound = XSound.ENTITY_PLAYER_LEVELUP;
                break;
            case "error":
                sound = XSound.ENTITY_VILLAGER_NO;
                break;
            case "click":
                sound = XSound.UI_BUTTON_CLICK;
                break;
        }
        
        if (sound != null) {
            sound.play(player, 1.0f, 1.0f);
        }
    }
}