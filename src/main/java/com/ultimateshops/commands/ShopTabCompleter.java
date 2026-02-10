package com.ultimateshops.commands;

import com.ultimateshops.UltimateShops;
import com.ultimateshops.models.Shop;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ShopTabCompleter implements TabCompleter {
    private final UltimateShops plugin;
    
    public ShopTabCompleter(UltimateShops plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            completions.addAll(Arrays.asList("open", "list", "reload"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("open")) {
            for (Shop shop : plugin.getShopManager().getAllShops()) {
                completions.add(shop.getId());
            }
        }
        
        return completions;
    }
}