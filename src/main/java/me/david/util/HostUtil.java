package me.david.util;

import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@UtilityClass
public class HostUtil {

    /** Identity by UUID rather than Player instance, since Player references can become stale. */
    private final Set<UUID> host = ConcurrentHashMap.newKeySet();

    public boolean isHost(final @NotNull Player player) {
        return host.contains(player.getUniqueId());
    }

    public void giveHost(final @NotNull Player player) {
        if (!ConfigCache.hostRankEnabled) return;
        if (!host.isEmpty()) return;
        if (!player.hasPermission(ConfigCache.hostRankPermission)) {
            // Still track so a later hostless player isn't promoted by accident
            host.add(player.getUniqueId());
            return;
        }

        final String rawCommand = ConfigCache.hostRankJoinCommand;
        if (rawCommand != null && !rawCommand.isEmpty()) {
            final String command = rawCommand.replace("%player%", player.getName());
            Scheduler.dispatchCommand(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
        }
        host.add(player.getUniqueId());
    }

    public void removeHost(final @NotNull Player player) {
        if (!ConfigCache.hostRankEnabled) return;
        if (!host.remove(player.getUniqueId())) return;
        if (!player.hasPermission(ConfigCache.hostRankPermission)) return;

        final String rawCommand = ConfigCache.hostRankQuitCommand;
        if (rawCommand != null && !rawCommand.isEmpty()) {
            final String command = rawCommand.replace("%player%", player.getName());
            Scheduler.dispatchCommand(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
        }
    }
}
