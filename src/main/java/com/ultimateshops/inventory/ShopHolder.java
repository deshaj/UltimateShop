package com.ultimateshops.inventory;

import lombok.Getter;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

@Getter
public class ShopHolder implements InventoryHolder {
    private final String shopId;
    private final String sectionId;
    private Inventory inventory;
    
    public ShopHolder(String shopId, String sectionId) {
        this.shopId = shopId;
        this.sectionId = sectionId;
    }
    
    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
    
    public boolean isSection() {
        return sectionId != null;
    }
    
    @Override
    public Inventory getInventory() {
        return inventory;
    }
}