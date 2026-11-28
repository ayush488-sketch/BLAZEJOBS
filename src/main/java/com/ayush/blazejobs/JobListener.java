package com.ayush.blazejobs;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class JobListener implements Listener {

    private final BlazeJobs plugin;
    private final JobManager jobManager;
    private final Set<String> openedNaturalChests = new HashSet<>();

    public JobListener(BlazeJobs plugin, JobManager jobManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        Block block = event.getBlock();
        Material type = block.getType();
        ItemStack tool = player.getInventory().getItemInMainHand();
        boolean holdingShovel = tool != null && tool.getType().name().endsWith("_SHOVEL");

        JobManager.JobConfigData digger = jobManager.getJob("digger");
        if (digger != null && digger.enabled() && holdingShovel && digger.matchesMaterial(type)) {
            jobManager.recordAction(player, "digger", digger.getRewardFor(type));
            return;
        }

        JobManager.JobConfigData woodcutter = jobManager.getJob("woodcutter");
        if (woodcutter != null && woodcutter.enabled() && woodcutter.matchesMaterial(type)) {
            jobManager.recordAction(player, "woodcutter", woodcutter.getRewardFor(type));
            return;
        }

        JobManager.JobConfigData miner = jobManager.getJob("miner");
        if (miner != null && miner.enabled() && miner.matchesMaterial(type)) {
            jobManager.recordAction(player, "miner", miner.getRewardFor(type));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        JobManager.JobConfigData builder = jobManager.getJob("builder");
        if (builder != null && builder.enabled()) {
            jobManager.recordAction(player, "builder", builder.defaultReward());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchantItem(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        JobManager.JobConfigData enchanter = jobManager.getJob("enchanter");
        if (enchanter != null && enchanter.enabled()) {
            jobManager.recordAction(player, "enchanter", enchanter.defaultReward());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        if (!(event.getCaught() instanceof org.bukkit.entity.Item)) return;

        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        JobManager.JobConfigData fisher = jobManager.getJob("fisher");
        if (fisher != null && fisher.enabled()) {
            jobManager.recordAction(player, "fisher", fisher.defaultReward());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (event.getEntityType() == EntityType.PLAYER) return;
        Player killer = event.getEntity().getKiller();
        if (killer == null || killer.getGameMode() == GameMode.CREATIVE) return;

        JobManager.JobConfigData hunter = jobManager.getJob("hunter");
        if (hunter != null && hunter.enabled()) {
            jobManager.recordAction(killer, "hunter", hunter.defaultReward());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChestOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (event.getInventory().getType() != InventoryType.CHEST) return;
        if (event.getInventory().getLocation() == null) return;

        var loc = event.getInventory().getLocation();
        String key = loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
        if (openedNaturalChests.contains(key)) return;

        openedNaturalChests.add(key);
        JobManager.JobConfigData explorer = jobManager.getJob("explorer");
        if (explorer != null && explorer.enabled()) {
            jobManager.recordAction(player, "explorer", explorer.defaultReward());
        }
    }
            }
                                    
