package com.ultimateshops.managers;

import com.ultimateshops.UltimateShops;
import org.bukkit.entity.Player;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

public class TransactionLogger {
    private final UltimateShops plugin;
    private final File logFile;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    
    public TransactionLogger(UltimateShops plugin) {
        this.plugin = plugin;
        File logsDir = new File(plugin.getDataFolder(), "logs");
        if (!logsDir.exists()) {
            logsDir.mkdirs();
        }
        this.logFile = new File(logsDir, "transactions.log");
    }
    
    public void log(String type, Player player, String shop, String section, String item, int amount, double price) {
        String timestamp = dateFormat.format(new Date());
        String logEntry = String.format("[%s] %s | %s | %s | %s | %s | %dx | $%.2f",
            timestamp, type, player.getName(), shop, section, item, amount, price);
        
        try (FileWriter fw = new FileWriter(logFile, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.println(logEntry);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to write transaction log: " + e.getMessage());
        }
    }
}