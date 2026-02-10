package com.ultimateshops.commands;

import com.ultimateshops.UltimateShops;
import com.ultimateshops.inventory.impl.ShopGUI;
import com.ultimateshops.models.Shop;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShopCommand implements CommandExecutor {
    private final UltimateShops plugin;
    
    public ShopCommand(UltimateShops plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
                return true;
            }
            
            Player player = (Player) sender;
            Shop firstShop = plugin.getShopManager().getAllShops().stream().findFirst().orElse(null);
            if (firstShop != null) {
                ShopGUI shopGUI = new ShopGUI(plugin, firstShop);
                plugin.getGuiManager().openGUI(shopGUI, player);
            } else {
                player.sendMessage(plugin.getConfigManager().getMessage("shop-not-found"));
            }
            return true;
        }
        
        switch (args[0].toLowerCase()) {
            case "open":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("player-only"));
                    return true;
                }
                
                if (args.length < 2) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("prefix") + " &cUsage: /shop open <shop>");
                    return true;
                }
                
                Player player = (Player) sender;
                Shop shop = plugin.getShopManager().getShop(args[1]);
                if (shop == null) {
                    player.sendMessage(plugin.getConfigManager().getMessage("shop-not-found"));
                    return true;
                }
                
                ShopGUI shopGUI = new ShopGUI(plugin, shop);
                plugin.getGuiManager().openGUI(shopGUI, player);
                return true;
                
            case "list":
                sender.sendMessage(plugin.getConfigManager().getMessage("shop-list-header"));
                for (Shop s : plugin.getShopManager().getAllShops()) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("shop-list-entry",
                        "{shop}", s.getDisplayName(),
                        "{id}", s.getId()));
                }
                return true;
                
            case "reload":
                if (!sender.hasPermission("ultimateshops.admin")) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }
                
                plugin.reload();
                sender.sendMessage(plugin.getConfigManager().getMessage("reloaded"));
                return true;
                
            default:
                sender.sendMessage(plugin.getConfigManager().getMessage("prefix") + " &cUnknown subcommand!");
                return true;
        }
    }
}