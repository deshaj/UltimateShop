package com.ultimateshops.inventory.impl;

import com.cryptomorin.xseries.XMaterial;
import com.ultimateshops.UltimateShops;
import com.ultimateshops.enums.ItemType;
import com.ultimateshops.inventory.InventoryButton;
import com.ultimateshops.inventory.InventoryGUI;
import com.ultimateshops.inventory.ShopHolder;
import com.ultimateshops.models.Section;
import com.ultimateshops.models.Shop;
import com.ultimateshops.models.ShopItem;
import com.ultimateshops.utils.ColorUtil;
import com.ultimateshops.utils.ItemBuilder;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class SectionGUI extends InventoryGUI {
    private final UltimateShops plugin;
    private final Shop shop;
    private final Section section;
    private final ShopHolder holder;
    
    public SectionGUI(UltimateShops plugin, Shop shop, Section section) {
        this.plugin = plugin;
        this.shop = shop;
        this.section = section;
        this.holder = new ShopHolder(shop.getId(), section.getId());
    }
    
    @Override
    protected Inventory createInventory() {
        Inventory inv = Bukkit.createInventory(holder, section.getSize(), section.getTitle());
        holder.setInventory(inv);
        return inv;
    }
    
    @Override
    public void onOpen(InventoryOpenEvent event) {
        plugin.getConfigManager().playSound((Player) event.getPlayer(), "gui-open");
        super.onOpen(event);
    }
    
    @Override
    public void decorate(Player player) {
        for (Map.Entry<Integer, ShopItem> entry : section.getItems().entrySet()) {
            int slot = entry.getKey();
            ShopItem shopItem = entry.getValue();
            
            this.addButton(slot, new InventoryButton()
                .creator(p -> createItemStack(shopItem, p, slot))
                .consumer(event -> handleClick(event, shopItem, player, slot))
            );
        }
        
        if (section.isBackButtonEnabled()) {
            this.addButton(section.getBackButtonSlot(), new InventoryButton()
                .creator(p -> createBackButton())
                .consumer(event -> {
                    plugin.getConfigManager().playSound(player, "click");
                    ShopGUI shopGUI = new ShopGUI(plugin, shop);
                    plugin.getGuiManager().openGUI(shopGUI, player);
                })
            );
        }
        
        super.decorate(player);
    }
    
    private ItemStack createItemStack(ShopItem shopItem, Player player, int slot) {
        ItemStack item = XMaterial.matchXMaterial(shopItem.getMaterial())
            .map(XMaterial::parseItem)
            .orElse(XMaterial.STONE.parseItem());
            
        if (item == null) {
            item = new ItemStack(Material.STONE);
        }
        
        item.setAmount(shopItem.getAmount());
        
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String itemName = item.getType().toString().replace("_", " ").toLowerCase();
            itemName = itemName.substring(0, 1).toUpperCase() + itemName.substring(1);
            meta.setDisplayName(ColorUtil.translate("&#FFD700" + itemName));
            
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getConfigManager().getMessage("lore-separator"));
            
            boolean hasPurchased = section.isOneTime() && 
                plugin.getPlayerDataManager().hasPurchased(player.getUniqueId(), shop.getId(), section.getId(), slot);
            
            if (hasPurchased) {
                lore.add(plugin.getConfigManager().getMessage("lore-already-bought"));
            } else {
                if (shopItem.getBuyPrice() > 0) {
                    lore.add(plugin.getConfigManager().getMessage("lore-buy",
                        "{amount}", String.valueOf(shopItem.getAmount()),
                        "{price}", String.format("%.2f", shopItem.getBuyPrice())));
                    lore.add(plugin.getConfigManager().getMessage("lore-buy-stack",
                        "{price}", String.format("%.2f", shopItem.getBuyPrice() * 64)));
                } else {
                    lore.add(plugin.getConfigManager().getMessage("lore-buy-disabled"));
                }
                
                if (shopItem.getSellPrice() > 0) {
                    lore.add(plugin.getConfigManager().getMessage("lore-sell",
                        "{amount}", String.valueOf(shopItem.getAmount()),
                        "{price}", String.format("%.2f", shopItem.getSellPrice())));
                    lore.add(plugin.getConfigManager().getMessage("lore-sell-stack",
                        "{price}", String.format("%.2f", shopItem.getSellPrice() * 64)));
                } else {
                    lore.add(plugin.getConfigManager().getMessage("lore-sell-disabled"));
                }
            }
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createBackButton() {
        return new ItemBuilder("ARROW")
            .name("&cBack")
            .lore(Arrays.asList("&7Return to shop menu"))
            .build();
    }
    
    private void handleClick(org.bukkit.event.inventory.InventoryClickEvent event, ShopItem shopItem, Player player, int slot) {
        if (shopItem.getType() == ItemType.ITEM) {
            handleItemTransaction(event, shopItem, player, slot);
        } else if (shopItem.getType() == ItemType.COMMAND) {
            plugin.getConfigManager().playSound(player, "click");
            for (String command : shopItem.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), 
                    command.replace("{player}", player.getName()));
            }
            player.closeInventory();
        }
    }
    
    private void handleItemTransaction(org.bukkit.event.inventory.InventoryClickEvent event, ShopItem shopItem, Player player, int slot) {
        Economy economy = plugin.getEconomy();
        if (economy == null) return;
        
        if (section.isOneTime() && plugin.getPlayerDataManager().hasPurchased(player.getUniqueId(), shop.getId(), section.getId(), slot)) {
            plugin.getConfigManager().playSound(player, "error");
            player.sendMessage(plugin.getConfigManager().getMessage("already-purchased"));
            return;
        }
        
        boolean isShiftClick = event.isShiftClick();
        int multiplier = isShiftClick ? 64 : 1;
        
        if (event.isLeftClick()) {
            if (shopItem.getBuyPrice() <= 0) {
                plugin.getConfigManager().playSound(player, "error");
                player.sendMessage(plugin.getConfigManager().getMessage("buy-disabled"));
                return;
            }
            
            double totalPrice = shopItem.getBuyPrice() * multiplier;
            
            if (economy.getBalance(player) < totalPrice) {
                plugin.getConfigManager().playSound(player, "error");
                player.sendMessage(plugin.getConfigManager().getMessage("insufficient-funds",
                    "{amount}", String.format("%.2f", totalPrice)));
                return;
            }
            
            if (!hasInventorySpace(player)) {
                plugin.getConfigManager().playSound(player, "error");
                player.sendMessage(plugin.getConfigManager().getMessage("inventory-full"));
                return;
            }
            
            economy.withdrawPlayer(player, totalPrice);
            
            ItemStack itemToGive = createRawItem(shopItem);
            itemToGive.setAmount(shopItem.getAmount() * multiplier);
            player.getInventory().addItem(itemToGive);
            
            if (section.isOneTime()) {
                plugin.getPlayerDataManager().recordPurchase(player.getUniqueId(), shop.getId(), section.getId(), slot);
                this.decorate(player);
            }
            
            plugin.getConfigManager().playSound(player, "buy-success");
            
            String itemName = XMaterial.matchXMaterial(shopItem.getMaterial())
                .map(xm -> xm.toString().replace("_", " ").toLowerCase())
                .orElse("item");
            itemName = itemName.substring(0, 1).toUpperCase() + itemName.substring(1);
            
            player.sendMessage(plugin.getConfigManager().getMessage("purchase-success",
                "{amount}", String.valueOf(shopItem.getAmount() * multiplier),
                "{item}", itemName,
                "{price}", String.format("%.2f", totalPrice)));
            
            plugin.getTransactionLogger().log("BUY", player, shop.getId(), section.getId(), 
                itemName, shopItem.getAmount() * multiplier, totalPrice);
            
        } else if (event.isRightClick()) {
            if (shopItem.getSellPrice() <= 0) {
                plugin.getConfigManager().playSound(player, "error");
                player.sendMessage(plugin.getConfigManager().getMessage("sell-disabled"));
                return;
            }
            
            ItemStack compareItem = XMaterial.matchXMaterial(shopItem.getMaterial())
                .map(XMaterial::parseMaterial)
                .map(ItemStack::new)
                .orElse(new ItemStack(Material.STONE));
            
            int itemsToSell = countItems(player, compareItem.getType(), multiplier);
            if (itemsToSell == 0) {
                plugin.getConfigManager().playSound(player, "error");
                player.sendMessage(plugin.getConfigManager().getMessage("no-items-to-sell"));
                return;
            }
            
            double totalPrice = shopItem.getSellPrice() * (itemsToSell / shopItem.getAmount());
            
            removeItems(player, compareItem.getType(), itemsToSell);
            economy.depositPlayer(player, totalPrice);
            
            plugin.getConfigManager().playSound(player, "sell-success");
            
            String itemName = XMaterial.matchXMaterial(shopItem.getMaterial())
                .map(xm -> xm.toString().replace("_", " ").toLowerCase())
                .orElse("item");
            itemName = itemName.substring(0, 1).toUpperCase() + itemName.substring(1);
            
            player.sendMessage(plugin.getConfigManager().getMessage("sell-success",
                "{amount}", String.valueOf(itemsToSell),
                "{item}", itemName,
                "{price}", String.format("%.2f", totalPrice)));
            
            plugin.getTransactionLogger().log("SELL", player, shop.getId(), section.getId(), 
                itemName, itemsToSell, totalPrice);
        }
    }
    
    private ItemStack createRawItem(ShopItem shopItem) {
        ItemStack item = XMaterial.matchXMaterial(shopItem.getMaterial())
            .map(XMaterial::parseItem)
            .orElse(XMaterial.STONE.parseItem());
            
        if (item == null) {
            item = new ItemStack(Material.STONE);
        }
        
        return item;
    }
    
    private boolean hasInventorySpace(Player player) {
        return player.getInventory().firstEmpty() != -1;
    }
    
    private int countItems(Player player, Material material, int maxAmount) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
                if (count >= maxAmount) {
                    return maxAmount;
                }
            }
        }
        return count;
    }
    
    private void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                int itemAmount = item.getAmount();
                if (itemAmount <= remaining) {
                    remaining -= itemAmount;
                    item.setAmount(0);
                } else {
                    item.setAmount(itemAmount - remaining);
                    remaining = 0;
                }
                if (remaining == 0) break;
            }
        }
    }
}