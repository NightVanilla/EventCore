package me.david.util;

import lombok.experimental.UtilityClass;
import me.david.EventCore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;

@UtilityClass
public class HostUtil {

    public LinkedList<@NotNull Player> host = new LinkedList<>();

    public boolean isHost(final @NotNull Player player) {
        return host.contains(player);
    }

    public void giveHost(final @NotNull Player player) {
        if (EventCore.getInstance().getConfig().getBoolean("Settings.HostRank.Enabled") && host.isEmpty()) {
            String permission = EventCore.getInstance().getConfig().getString("Settings.HostRank.Permission", "event.host");
            if (player.hasPermission(permission)) {
                String rawCommand = EventCore.getInstance().getConfig().getString("Settings.HostRank.JoinCommand", "");
                String command = rawCommand.replaceAll("%player%", player.getName());
                Scheduler.dispatchCommand(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            }
            host.add(player);
        }
    }

    public void removeHost(final @NotNull Player player) {
        if (EventCore.getInstance().getConfig().getBoolean("Settings.HostRank.Enabled")) {
            String permission = EventCore.getInstance().getConfig().getString("Settings.HostRank.Permission", "event.host");
            if (player.hasPermission(permission) && isHost(player)) {
                String rawCommand = EventCore.getInstance().getConfig().getString("Settings.HostRank.QuitCommand", "");
                String command = rawCommand.replaceAll("%player%", player.getName());
                Scheduler.dispatchCommand(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            }
            host.remove(player);
        }
    }
}


