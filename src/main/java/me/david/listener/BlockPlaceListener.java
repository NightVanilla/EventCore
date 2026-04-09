package me.david.listener;

import me.david.EventCore;
import me.david.util.ConfigCache;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

public class BlockPlaceListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        final Player player = event.getPlayer();
        if (player.hasPermission("event.bypass")) return;

        if (event.getBlock().getY() > ConfigCache.maxBuildHeight) {
            event.setCancelled(true);
            return;
        }

        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
        }
    }

}
