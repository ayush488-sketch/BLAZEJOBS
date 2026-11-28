package com.ayush.blazejobs;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class BlazeJobs extends JavaPlugin {

    private static Economy economy;
    private JobManager jobManager;
    private JobGUI jobGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Vault economy provider not found! Disabling BLAZEJOBS.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.jobManager = new JobManager(this);
        this.jobGUI = new JobGUI(this, jobManager);

        getServer().getPluginManager().registerEvents(new JobListener(this, jobManager), this);
        getServer().getPluginManager().registerEvents(jobGUI, this);

        getLogger().info("BLAZEJOBS enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (jobManager != null) {
            jobManager.clearAllBossBars();
        }
        getLogger().info("BLAZEJOBS disabled.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public static Economy getEconomy() {
        return economy;
    }

    public String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("jobs")) {
            return false;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(color("&6&l=== BLAZEJOBS HELP ==="));
            sender.sendMessage(color("&e/jobs &7- Open the 2D jobs menu"));
            sender.sendMessage(color("&e/jobs help &7- Show this help menu"));
            sender.sendMessage(color("&e/jobs reload &7- Reload config.yml"));
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("blazejobs.reload") && !sender.isOp()) {
                sender.sendMessage(color("&cYou do not have permission to use /jobs reload."));
                return true;
            }
            reloadConfig();
            jobManager.reloadConfigData();
            sender.sendMessage(color("&aBLAZEJOBS config.yml reloaded successfully!"));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cOnly players can open the /jobs GUI."));
            return true;
        }

        jobGUI.openJobsMenu(player);
        return true;
    }
    }
          
