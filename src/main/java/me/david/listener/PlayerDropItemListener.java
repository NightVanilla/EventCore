package me.david.listener;

import me.david.EventCore;
import me.david.util.ConfigCache;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;

public class PlayerDropItemListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (ConfigCache.allowItemDropBeforeStart) return;

        final Player player = event.getPlayer();
        if (player.hasPermission("event.bypass")) return;

        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
        }
    }

}
