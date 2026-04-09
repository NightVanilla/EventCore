package me.david.listener;

import me.david.EventCore;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExplodeEvent;

public class EntityExplodeListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.blockList()) {
            block.getDrops().clear();
        }
    }

}
