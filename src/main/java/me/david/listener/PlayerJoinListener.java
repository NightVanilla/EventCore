package me.david.listener;

import me.david.EventCore;
import me.david.util.ConfigCache;
import me.david.util.HostUtil;
import me.david.util.MessageUtil;
import me.david.util.PlayerUtil;
import me.david.util.Scheduler;
import me.david.util.UpdateChecker;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

public class PlayerJoinListener implements Listener {

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();

        HostUtil.giveHost(player);

        if (ConfigCache.playerJoinMessageEnabled) {
            Component message = MessageUtil.getPrefix().append(MessageUtil.format("Messages.PlayerJoin.Message",
                    Map.of("%player%", Component.text(player.getName()))));
            event.joinMessage(message);
        } else {
            event.joinMessage(Component.empty());
        }

        final Location spawn = EventCore.getInstance().getMapManager().getSpawnLocation();
        if (spawn != null) {
            player.teleportAsync(spawn);
        }
        PlayerUtil.cleanPlayer(player);

        final boolean gameRunning = EventCore.getInstance().getGameManager().isRunning();
        if (gameRunning) {
            player.getInventory().setArmorContents(null);
            player.getInventory().clear();
            player.setGameMode(GameMode.SPECTATOR);
        }

        Scheduler.wait(() -> {
            final Location current = EventCore.getInstance().getMapManager().getSpawnLocation();
            if (current != null) {
                player.teleportAsync(current);
            }
            if (EventCore.getInstance().getGameManager().isRunning()) {
                player.setGameMode(GameMode.SPECTATOR);
            }
        }, 2);

        if (ConfigCache.updatesNotifyOnJoin && player.hasPermission("event.notify")) {
            final UpdateChecker updateChecker = EventCore.getInstance().getUpdateChecker();
            if (updateChecker != null && updateChecker.isHasUpdate()) {
                player.sendMessage(Component.empty());
                player.sendMessage(MessageUtil.getPrefix().append(
                        MessageUtil.translateColorCodes("You're running an outdated version of EventCore. Please update to the latest version:")));
                player.sendMessage(updateChecker.getUpdateComponent());
                player.sendMessage(Component.empty());
            }
        }
    }

}
