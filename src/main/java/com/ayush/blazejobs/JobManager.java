package com.ayush.blazejobs;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class JobManager {

    private final BlazeJobs plugin;
    private final Map<String, JobConfigData> jobs = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Integer>> playerProgress = new HashMap<>();
    private final Map<UUID, BossBar> activeBossBars = new HashMap<>();
    private final Map<UUID, Integer> bossBarTasks = new HashMap<>();

    private String bossBarTitleTemplate;
    private BarColor defaultBarColor;
    private BarStyle defaultBarStyle;
    private int bossBarDurationSeconds;

    public JobManager(BlazeJobs plugin) {
        this.plugin = plugin;
        reloadConfigData();
    }

    public void reloadConfigData() {
        jobs.clear();

        this.bossBarTitleTemplate = plugin.getConfig().getString(
                "bossbar.title",
                "&e&l%job% &7| &f%current%/%target% &8(&a%remaining% more required&8) &7| &6Bonus: $%reward%"
        );

        try {
            this.defaultBarColor = BarColor.valueOf(
                    plugin.getConfig().getString("bossbar.color", "YELLOW").toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            this.defaultBarColor = BarColor.YELLOW;
        }

        try {
            this.defaultBarStyle = BarStyle.valueOf(
                    plugin.getConfig().getString("bossbar.style", "SEGMENTED_10").toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            this.defaultBarStyle = BarStyle.SEGMENTED_10;
        }

        this.bossBarDurationSeconds = Math.max(1, plugin.getConfig().getInt("bossbar.duration-seconds", 6));

        ConfigurationSection jobsSection = plugin.getConfig().getConfigurationSection("jobs");
        if (jobsSection != null) {
            for (String key : jobsSection.getKeys(false)) {
                ConfigurationSection sec = jobsSection.getConfigurationSection(key);
                if (sec == null) continue;

                String id = key.toLowerCase(Locale.ROOT);
                boolean enabled = sec.getBoolean("enabled", true);
                String displayName = sec.getString("name", "&f" + key);
                int target = Math.max(1, sec.getInt("target", 20));
                double bonusReward = sec.getDouble("bonus-reward", 500.0);
                double actionReward = sec.getDouble(
                        "per-block-reward",
                        sec.getDouble("per-enchant-reward",
                                sec.getDouble("chest-open-reward",
                                        sec.getDouble("catch-reward",
                                                sec.getDouble("kill-reward",
                                                        sec.getDouble("default-reward", 1.0)))))
                );

                Map<Material, Double> itemRewards = new HashMap<>();
                ConfigurationSection itemsSec = sec.getConfigurationSection("items");
                if (itemsSec != null) {
                    for (String matName : itemsSec.getKeys(false)) {
                        Material mat = Material.matchMaterial(matName.toUpperCase(Locale.ROOT));
                        if (mat != null) {
                            itemRewards.put(mat, itemsSec.getDouble(matName, actionReward));
                        }
                    }
                }

                jobs.put(id, new JobConfigData(id, enabled, displayName, target, bonusReward, actionReward, itemRewards));
            }
        }
    }

    public Map<String, JobConfigData> getJobs() {
        return jobs;
    }

    public JobConfigData getJob(String id) {
        return jobs.get(id.toLowerCase(Locale.ROOT));
    }

    public int getProgress(Player player, String jobId) {
        return playerProgress
                .computeIfAbsent(player.getUniqueId(), k -> new HashMap<>())
                .getOrDefault(jobId.toLowerCase(Locale.ROOT), 0);
    }

    public void recordAction(Player player, String jobId, double actionReward) {
        JobConfigData job = getJob(jobId);
        if (job == null || !job.enabled()) {
            return;
        }

        if (actionReward > 0 && BlazeJobs.getEconomy() != null) {
            BlazeJobs.getEconomy().depositPlayer(player, actionReward);
        }

        UUID uuid = player.getUniqueId();
        Map<String, Integer> map = playerProgress.computeIfAbsent(uuid, k -> new HashMap<>());
        String key = job.id();
        int current = map.getOrDefault(key, 0) + 1;

        if (current >= job.target()) {
            map.put(key, 0);
            if (job.bonusReward() > 0 && BlazeJobs.getEconomy() != null) {
                BlazeJobs.getEconomy().depositPlayer(player, job.bonusReward());
            }
            player.sendMessage(plugin.color("&6&l[BLAZEJOBS] &aCompleted " + job.target() + "x " + job.displayName()
                    + "&a! Bonus reward: &6$" + formatNumber(job.bonusReward())));
            showBossBar(player, job, job.target(), 0);
        } else {
            map.put(key, current);
            int remaining = job.target() - current;
            showBossBar(player, job, current, remaining);
        }
    }

    private void showBossBar(Player player, JobConfigData job, int current, int remaining) {
        UUID uuid = player.getUniqueId();

        Integer oldTask = bossBarTasks.remove(uuid);
        if (oldTask != null) {
            Bukkit.getScheduler().cancelTask(oldTask);
        }

        BossBar bar = activeBossBars.get(uuid);
        if (bar == null) {
            bar = Bukkit.createBossBar("", defaultBarColor, defaultBarStyle);
            bar.addPlayer(player);
            activeBossBars.put(uuid, bar);
        } else if (!bar.getPlayers().contains(player)) {
            bar.addPlayer(player);
        }

        String formattedTitle = bossBarTitleTemplate
                .replace("%job%", job.displayName())
                .replace("%current%", String.valueOf(current))
                .replace("%target%", String.valueOf(job.target()))
                .replace("%remaining%", String.valueOf(remaining))
                .replace("%reward%", formatNumber(job.bonusReward()));

        bar.setTitle(plugin.color(formattedTitle));
        double progress = Math.max(0.0, Math.min(1.0, (double) current / (double) job.target()));
        bar.setProgress(progress);
        bar.setVisible(true);

        int taskId = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            BossBar currentBar = activeBossBars.remove(uuid);
            if (currentBar != null) {
                currentBar.removeAll();
                currentBar.setVisible(false);
            }
            bossBarTasks.remove(uuid);
        }, bossBarDurationSeconds * 20L).getTaskId();

        bossBarTasks.put(uuid, taskId);
    }

    public String formatNumber(double value) {
        if (value == (long) value) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    public void clearAllBossBars() {
        for (Integer taskId : bossBarTasks.values()) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
        bossBarTasks.clear();

        for (BossBar bar : activeBossBars.values()) {
            bar.removeAll();
            bar.setVisible(false);
        }
        activeBossBars.clear();
    }

    public record JobConfigData(
            String id,
            boolean enabled,
            String displayName,
            int target,
            double bonusReward,
            double defaultReward,
            Map<Material, Double> itemRewards
    ) {
        public double getRewardFor(Material material) {
            return itemRewards.getOrDefault(material, defaultReward);
        }

        public boolean matchesMaterial(Material material) {
            return itemRewards.containsKey(material);
        }
    }
    }
                  
