package me.david.listener;

import me.david.EventCore;
import me.david.util.ConfigCache;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;

public class PlayerPickupItemListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerPickUpItem(EntityPickupItemEvent event) {
        if (ConfigCache.allowItemDropBeforeStart) return;

        final LivingEntity entity = event.getEntity();
        if (!(entity instanceof final Player player)) return;
        if (player.hasPermission("event.bypass")) {
            return;
        }

        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
        }
    }

}
