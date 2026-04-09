package me.david.manager;

import lombok.Getter;
import me.david.EventCore;
import me.david.api.events.map.MapDropEvent;
import me.david.api.events.map.MapResetEvent;
import me.david.api.events.map.SpawnLocationChangeEvent;
import me.david.util.ConfigCache;
import me.david.util.LocationUtil;
import me.david.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Logger;

@Getter
public class MapManager {

    private static final Logger LOGGER = Logger.getLogger("MapManager");

    private volatile @Nullable Location spawnLocation;

    public MapManager() {
        // Attempt an immediate load – on a normal plugin enable the world is already
        // loaded, so the eager attempt avoids the 2-tick window where callers would
        // otherwise see a null spawn location. Fall back to a scheduled retry if the
        // world is not yet available (e.g. delayed world loads from other plugins).
        if (!loadSpawnLocation()) {
            Scheduler.wait(() -> loadSpawnLocation(), 2);
        }
    }

    private boolean loadSpawnLocation() {
        final Location location = LocationUtil.fromString(ConfigCache.spawnLocationRaw);
        if (location == null) {
            return false;
        }
        spawnLocation = location;
        return true;
    }

    public void saveSpawnLocation(@NotNull final Player player) {
        final Location oldLocation = spawnLocation;
        final Location newLocation = player.getLocation();

        final SpawnLocationChangeEvent spawnLocationChangeEvent =
                new SpawnLocationChangeEvent(player, newLocation, oldLocation);
        Bukkit.getPluginManager().callEvent(spawnLocationChangeEvent);
        if (spawnLocationChangeEvent.isCancelled()) {
            return;
        }

        final Location resolved = spawnLocationChangeEvent.getNewLocation();
        final String serialized = LocationUtil.toString(resolved);
        spawnLocation = resolved;

        EventCore.getInstance().getConfig().set("Settings.SpawnLocation", serialized);
        ConfigCache.spawnLocationRaw = serialized;
        Scheduler.runAsync(() -> {
            try {
                EventCore.getInstance().saveConfig();
            } catch (Exception e) {
                LOGGER.warning("Failed to persist spawn location: " + e.getMessage());
            }
        });
    }

    public void drop() {
        final Location spawn = spawnLocation;
        if (spawn == null) return;

        final World world = spawn.getWorld();
        if (world == null) return;

        final WorldBorder border = world.getWorldBorder();
        final double borderSize = border.getSize();
        final long borderExtra = ConfigCache.dropBorderExtra;

        final MapDropEvent mapDropEvent = new MapDropEvent(spawn, borderSize);
        Bukkit.getPluginManager().callEvent(mapDropEvent);
        if (mapDropEvent.isCancelled()) {
            return;
        }

        final double halfExtent = borderSize / 2D + borderExtra;
        final Location edgeMin = spawn.clone().subtract(halfExtent, 0, halfExtent);
        final Location edgeMax = spawn.clone().add(halfExtent, 0, halfExtent);
        final String worldName = world.getName();

        Scheduler.dispatchCommand(() -> {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "/world " + worldName);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "/pos1 " + edgeMin.getBlockX() + ",-63," + edgeMin.getBlockZ());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "/pos2 " + edgeMax.getBlockX() + ",350," + edgeMax.getBlockZ());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "/set 0");
            for (String command : ConfigCache.dropCustomCommands) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.substring(1));
            }
        });
    }

    public void reset() {
        final MapResetEvent mapResetEvent = new MapResetEvent();
        Bukkit.getPluginManager().callEvent(mapResetEvent);
        if (mapResetEvent.isCancelled()) {
            return;
        }

        Scheduler.dispatchCommand(() -> {
            for (String command : ConfigCache.mapResetCommands) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.substring(1));
            }
        });
    }

}
