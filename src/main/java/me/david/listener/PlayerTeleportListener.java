package me.david.listener;

import me.david.util.ConfigCache;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

public class PlayerTeleportListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (!ConfigCache.borderDisableEnderPearls) return;
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;

        final Location to = event.getTo();
        if (to == null) return;
        final World world = to.getWorld();
        if (world == null) return;
        if (!world.getWorldBorder().isInside(to)) {
            event.setCancelled(true);
        }
    }

}
