package me.david.util;

import lombok.experimental.UtilityClass;
import me.david.EventCore;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot of frequently-read config values.
 * <p>
 * Event handlers fire thousands of times per second on a busy server.
 * Reading from {@link FileConfiguration} involves map lookups and string
 * splitting on every call, which is wasted work when the value rarely
 * changes. This cache is populated on plugin enable and refreshed whenever
 * {@code /event reload} is executed.
 */
@UtilityClass
public class ConfigCache {

    // Settings.*
    public boolean disableFallDamage;
    public boolean disableItemExplosions;
    public long maxBuildHeight;
    public boolean allowItemDropBeforeStart;
    public String spawnLocationRaw;

    // Settings.WorldBorder.*
    public boolean borderBoostEnabled;
    public double borderBoostStrengthXZ;
    public double borderBoostStrengthY;
    public boolean borderDisableEnderPearls;

    // Settings.AutoStop / DropOnPlayerCount / IngameTimer
    public boolean autoStop1Player;
    public boolean dropOnPlayerCountEnabled;
    public long dropOnPlayerCount;
    public boolean ingameTimerEnabled;
    public String ingameTimerFormat;

    // Messages.*
    public boolean actionBarEnabled;
    public String actionBarMessage;
    public boolean playerJoinMessageEnabled;
    public boolean playerQuitMessageEnabled;
    public boolean playerDeathMessageEnabled;
    public int startTimerSeconds;
    public boolean announcementTitleEnabled;
    /** Index = seconds remaining, value = color prefix string for that step (may be empty). */
    public List<String> startTimerColors = List.of();

    // PlaceholderAPI availability, re-checked on reload to track the plugin's state
    public boolean papiAvailable;

    // Settings.Updates.*
    public boolean updatesNotifyOnJoin;
    public boolean updatesLogInConsole;

    // Settings.HostRank.*
    public boolean hostRankEnabled;
    public String hostRankPermission;
    public String hostRankJoinCommand;
    public String hostRankQuitCommand;

    // AutoBroadcast.*
    public boolean autoBroadcastEnabled;
    public long autoBroadcastInterval;
    public boolean autoBroadcastUseCommand;
    public String autoBroadcastCommand;
    public List<String> autoBroadcastMessages = List.of();

    // Settings.MapReset / Drop / Start / Stop command lists
    public boolean autoMapReset;
    public long dropBorderExtra;
    public List<String> dropCustomCommands = List.of();
    public List<String> mapResetCommands = List.of();
    public List<String> startCustomCommands = List.of();
    public List<String> stopCustomCommands = List.of();

    /**
     * Reloads every cached field from the backing {@link FileConfiguration}.
     * Safe to call from any thread – the read-only side of Bukkit's
     * memory-backed config is thread-safe once populated.
     */
    public void reload() {
        final FileConfiguration cfg = EventCore.getInstance().getConfig();

        disableFallDamage = cfg.getBoolean("Settings.DisableFallDamage", true);
        disableItemExplosions = cfg.getBoolean("Settings.DisableItemExplosions", true);
        maxBuildHeight = cfg.getLong("Settings.MaxBuildHeight", 0L);
        allowItemDropBeforeStart = cfg.getBoolean("Settings.AllowItemDropBeforeStart", true);
        spawnLocationRaw = cfg.getString("Settings.SpawnLocation", "world/0/200/0");

        borderBoostEnabled = cfg.getBoolean("Settings.WorldBorder.Boost.Enabled", true);
        borderBoostStrengthXZ = cfg.getDouble("Settings.WorldBorder.Boost.StrengthXZ", 1.3);
        borderBoostStrengthY = cfg.getDouble("Settings.WorldBorder.Boost.StrengthY", 0.1);
        borderDisableEnderPearls = cfg.getBoolean("Settings.WorldBorder.DisableEnderPeals", true);

        autoStop1Player = cfg.getBoolean("Settings.AutoStop1Player", true);
        dropOnPlayerCountEnabled = cfg.getBoolean("Settings.DropOnPlayerCount.Enabled", false);
        dropOnPlayerCount = cfg.getLong("Settings.DropOnPlayerCount.Count", 15);
        ingameTimerEnabled = cfg.getBoolean("Settings.IngameTimer.Enabled", true);
        ingameTimerFormat = cfg.getString("Settings.IngameTimer.Format", "hh:mm:ss");

        actionBarEnabled = cfg.getBoolean("Messages.Actionbar.Enabled", false);
        actionBarMessage = cfg.getString("Messages.Actionbar.Message", "&aYou are playing the best Event!");
        playerJoinMessageEnabled = cfg.getBoolean("Messages.PlayerJoin.Enabled", true);
        playerQuitMessageEnabled = cfg.getBoolean("Messages.PlayerQuit.Enabled", true);
        playerDeathMessageEnabled = cfg.getBoolean("Messages.PlayerDeath.Enabled", true);
        startTimerSeconds = cfg.getInt("Messages.StartTimer.Timer", 5);
        announcementTitleEnabled = cfg.getBoolean("Messages.AnnoucementCommand.Title.Enabled", true);

        // Preload every "<seconds>sec" color so the per-tick hot path stops touching
        // the config entirely. Slot 0 is unused (the zero-second tick skips into the
        // start-message branch), slots 1..startTimerSeconds hold the configured colors.
        final List<String> colors = new ArrayList<>(startTimerSeconds + 1);
        for (int i = 0; i <= startTimerSeconds; i++) {
            colors.add(cfg.getString("Messages.StartTimer.Colors." + i + "sec", ""));
        }
        startTimerColors = List.copyOf(colors);

        papiAvailable = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

        updatesNotifyOnJoin = cfg.getBoolean("Settings.Updates.NotifyOnJoin", true);
        updatesLogInConsole = cfg.getBoolean("Settings.Updates.LogInConsole", false);

        hostRankEnabled = cfg.getBoolean("Settings.HostRank.Enabled", false);
        hostRankPermission = cfg.getString("Settings.HostRank.Permission", "event.host");
        hostRankJoinCommand = cfg.getString("Settings.HostRank.JoinCommand", "");
        hostRankQuitCommand = cfg.getString("Settings.HostRank.QuitCommand", "");

        autoBroadcastEnabled = cfg.getBoolean("AutoBroadcast.Enabled", false);
        autoBroadcastInterval = cfg.getLong("AutoBroadcast.Interval", 60);
        autoBroadcastUseCommand = cfg.getBoolean("AutoBroadcast.UseBroadcastCommand", false);
        autoBroadcastCommand = cfg.getString("AutoBroadcast.BroadcastCommand", "");
        autoBroadcastMessages = List.copyOf(cfg.getStringList("AutoBroadcast.Messages"));

        autoMapReset = cfg.getBoolean("Settings.MapReset.AutoReset", true);
        dropBorderExtra = cfg.getLong("Settings.Drop.BorderExtra", 3);
        dropCustomCommands = List.copyOf(cfg.getStringList("Settings.Drop.CustomCommands"));
        mapResetCommands = List.copyOf(cfg.getStringList("Settings.MapReset.Commands"));
        startCustomCommands = List.copyOf(cfg.getStringList("Settings.Start.CustomCommands"));
        stopCustomCommands = List.copyOf(cfg.getStringList("Settings.Stop.CustomCommands"));

        // Drop memoized Components so callers re-read the new values on next access.
        MessageUtil.invalidatePrefix();
    }
}
