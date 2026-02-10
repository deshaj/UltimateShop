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
import com.ultimateshops.utils.ItemBuilder;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.Arrays;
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
                .creator(p -> createItemStack(shopItem))
                .consumer(event -> handleClick(event, shopItem, player))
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
    
    private ItemStack createItemStack(ShopItem shopItem) {
        return new ItemBuilder(shopItem.getMaterial())
            .amount(shopItem.getAmount())
            .name(shopItem.getName())
            .lore(shopItem.getLore())
            .build();
    }
    
    private ItemStack createBackButton() {
        return new ItemBuilder("ARROW")
            .name("&cBack")
            .lore(Arrays.asList("&7Return to shop menu"))
            .build();
    }
    
    private void handleClick(org.bukkit.event.inventory.InventoryClickEvent event, ShopItem shopItem, Player player) {
        if (shopItem.getType() == ItemType.ITEM) {
            handleItemTransaction(event, shopItem, player);
        } else if (shopItem.getType() == ItemType.COMMAND) {
            plugin.getConfigManager().playSound(player, "click");
            for (String command : shopItem.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), 
                    command.replace("{player}", player.getName()));
            }
            player.closeInventory();
        }
    }
    
    private void handleItemTransaction(org.bukkit.event.inventory.InventoryClickEvent event, ShopItem shopItem, Player player) {
        Economy economy = plugin.getEconomy();
        if (economy == null) return;
        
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
            
            ItemStack itemToGive = createItemStack(shopItem).clone();
            itemToGive.setAmount(shopItem.getAmount() * multiplier);
            player.getInventory().addItem(itemToGive);
            
            plugin.getConfigManager().playSound(player, "buy-success");
            player.sendMessage(plugin.getConfigManager().getMessage("purchase-success",
                "{amount}", String.valueOf(shopItem.getAmount() * multiplier),
                "{item}", shopItem.getName(),
                "{price}", String.format("%.2f", totalPrice)));
            
            plugin.getTransactionLogger().log("BUY", player, shop.getId(), section.getId(), 
                shopItem.getName(), shopItem.getAmount() * multiplier, totalPrice);
            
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
            player.sendMessage(plugin.getConfigManager().getMessage("sell-success",
                "{amount}", String.valueOf(itemsToSell),
                "{item}", shopItem.getName(),
                "{price}", String.format("%.2f", totalPrice)));
            
            plugin.getTransactionLogger().log("SELL", player, shop.getId(), section.getId(), 
                shopItem.getName(), itemsToSell, totalPrice);
        }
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