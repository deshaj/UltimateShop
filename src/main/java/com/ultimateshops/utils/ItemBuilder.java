package com.ultimateshops.utils;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.List;

public class ItemBuilder {
    private final ItemStack item;
    
    public ItemBuilder(String material) {
        this.item = XMaterial.matchXMaterial(material)
            .map(XMaterial::parseItem)
            .orElse(XMaterial.STONE.parseItem());
    }
    
    public ItemBuilder amount(int amount) {
        this.item.setAmount(amount);
        return this;
    }
    
    public ItemBuilder name(String name) {
        ItemMeta meta = this.item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.translate(name));
            this.item.setItemMeta(meta);
        }
        return this;
    }
    
    public ItemBuilder lore(List<String> lore) {
        ItemMeta meta = this.item.getItemMeta();
        if (meta != null) {
            meta.setLore(ColorUtil.translate(lore));
            this.item.setItemMeta(meta);
        }
        return this;
    }
    
    public ItemStack build() {
        return this.item;
    }
}