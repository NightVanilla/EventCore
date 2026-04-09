package me.david.listener;

import me.david.EventCore;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;

public class BlockExplodeListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.blockList()) {
            block.getDrops().clear();
        }
    }

}
