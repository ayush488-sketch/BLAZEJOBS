package com.ayush.blazejobs;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class JobGUI implements Listener {

    private static final String MENU_TITLE = "&8&lBLAZEJOBS &7- &6All Jobs";
    private final BlazeJobs plugin;
    private final JobManager jobManager;

    public JobGUI(BlazeJobs plugin, JobManager jobManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
    }

    public void openJobsMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, plugin.color(MENU_TITLE));

        ItemStack glass = createPane(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, glass);
        }

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 22};
        int index = 0;

        for (Map.Entry<String, JobManager.JobConfigData> entry : jobManager.getJobs().entrySet()) {
            if (index >= slots.length) break;
            JobManager.JobConfigData job = entry.getValue();
            int current = jobManager.getProgress(player, job.id());
            int remaining = Math.max(0, job.target() - current);

            inv.setItem(slots[index++], createJobItem(job, current, remaining));
        }

        player.openInventory(inv);
    }

    private ItemStack createJobItem(JobManager.JobConfigData job, int current, int remaining) {
        Material icon = switch (job.id()) {
            case "miner" -> Material.DIAMOND_PICKAXE;
            case "woodcutter" -> Material.OAK_LOG;
            case "digger" -> Material.DIAMOND_SHOVEL;
            case "enchanter" -> Material.ENCHANTING_TABLE;
            case "explorer" -> Material.COMPASS;
            case "fisher" -> Material.FISHING_ROD;
            case "hunter" -> Material.IRON_SWORD;
            case "builder" -> Material.BRICKS;
            default -> Material.BOOK;
        };

        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color(job.displayName()));
            List<String> lore = new ArrayList<>();
            lore.add(plugin.color("&7Status: " + (job.enabled() ? "&aActive (Auto)" : "&cDisabled")));
            lore.add(plugin.color("&7Progress: &f" + current + "&7/&f" + job.target() + " &8(" + remaining + " left)"));
            lore.add(plugin.color("&7Action Reward: &a$" + jobManager.formatNumber(job.defaultReward())));
            lore.add(plugin.color("&7Bonus Reward: &6$" + jobManager.formatNumber(job.bonusReward())));
            lore.add(plugin.color("&8Just do the job in-game!"));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createPane(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(plugin.color(MENU_TITLE))) {
            return;
        }
        event.setCancelled(true);
    }
          }
          
