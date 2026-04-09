package me.david.listener;

import me.david.util.ConfigCache;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

public class PlayerTeleportListener implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (!ConfigCache.borderDisableEnderPearls) return;
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;

        final Location to = event.getTo();
        if (to == null) return;
        if (!to.getWorld().getWorldBorder().isInside(to)) {
            event.setCancelled(true);
        }
    }

}
