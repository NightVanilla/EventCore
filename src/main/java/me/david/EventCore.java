package me.david;

import lombok.Getter;
import me.clip.placeholderapi.PlaceholderAPI;
import me.david.api.EventCoreAPI;
import me.david.command.impl.*;
import me.david.listener.*;
import me.david.manager.GameManager;
import me.david.manager.KitManager;
import me.david.manager.MapManager;
import me.david.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Getter
public class EventCore extends JavaPlugin {

    public static final Logger LOGGER = LoggerFactory.getLogger("EventCore");

    @Getter
    private static EventCore instance;

    private MapManager mapManager;
    private GameManager gameManager;
    private KitManager kitManager;
    private UpdateChecker updateChecker;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        ConfigCache.reload();
        BorderUtil.reload();

        updateChecker = new UpdateChecker(this, "DavidArchive", "EventCore");
        updateChecker.check();

        mapManager = new MapManager();
        gameManager = new GameManager();
        kitManager = new KitManager();
        EventCoreAPI.initialize(this);

        new AnnouncementCommand(this);
        new EventCommand(this);
        new KitCommand(this);
        new ReviveCommand();
        new SpawnCommand(this);

        final PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new BlockBreakListener(), this);
        pm.registerEvents(new BlockExplodeListener(), this);
        pm.registerEvents(new BlockPlaceListener(), this);
        pm.registerEvents(new CreatureSpawnListener(), this);
        pm.registerEvents(new EntityDamageByEntityListener(), this);
        pm.registerEvents(new EntityDamageListener(), this);
        pm.registerEvents(new EntityExplodeListener(), this);
        pm.registerEvents(new PlayerDeathListener(), this);
        pm.registerEvents(new PlayerDropItemListener(), this);
        pm.registerEvents(new PlayerInteractListener(), this);
        pm.registerEvents(new PlayerJoinListener(), this);
        pm.registerEvents(new PlayerPickupItemListener(), this);
        pm.registerEvents(new PlayerQuitListener(), this);
        pm.registerEvents(new PlayerRespawnListener(), this);
        pm.registerEvents(new PlayerTeleportListener(), this);

        if (pm.getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook().register();
        }

        // Border check runs async every 10 ticks (0.5s) – negligible cost, and the
        // actual world border mutation happens on the sync scheduler.
        Scheduler.timerAsync(new BorderUtil(), 20, 10);

        // AutoBroadcast period comes from the cached config value
        Scheduler.timerAsync(new AutoBroadcast(), 20, 20L * ConfigCache.autoBroadcastInterval);

        Scheduler.wait(this::applyWorldDefaults, 2);

        if (ConfigCache.actionBarEnabled) {
            Scheduler.timerAsync(this::tickActionBar, 0, 20);
        }

        new Metrics(this, 28277);
    }

    @Override
    public void onDisable() {
        if (gameManager != null && gameManager.isRunning()) {
            gameManager.stop(null);
        }
    }

    @SuppressWarnings("removal") // GameRule.ANNOUNCE_ADVANCEMENTS is still the only API to toggle this
    private void applyWorldDefaults() {
        final Location spawn = mapManager.getSpawnLocation();
        if (spawn == null) return;
        final World world = spawn.getWorld();
        if (world == null) return;

        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setDifficulty(Difficulty.PEACEFUL);
        world.getWorldBorder().setSize(BorderUtil.borderDefault);
        world.getWorldBorder().setDamageBuffer(BorderUtil.borderDamageBuffer);
        world.getWorldBorder().setDamageAmount(BorderUtil.borderDamageAmount);
    }

    private void tickActionBar() {
        final String raw = ConfigCache.actionBarMessage;
        final boolean papiAvailable = ConfigCache.papiAvailable;
        for (Player player : Bukkit.getOnlinePlayers()) {
            final String parsed = papiAvailable ? PlaceholderAPI.setPlaceholders(player, raw) : raw;
            player.sendActionBar(MessageUtil.translateColorCodes(parsed));
        }
    }

}
