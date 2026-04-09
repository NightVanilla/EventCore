package me.david.listener;

import me.david.EventCore;
import me.david.util.ConfigCache;
import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;

public class EntityDamageListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        final EntityDamageEvent.DamageCause cause = event.getCause();

        if (ConfigCache.disableFallDamage && cause == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
            return;
        }

        if (!EventCore.getInstance().getGameManager().isRunning()) {
            event.setCancelled(true);
            return;
        }

        if (!ConfigCache.borderBoostEnabled || cause != EntityDamageEvent.DamageCause.SUFFOCATION) return;
        if (!(event.getEntity() instanceof Player player)) return;

        final WorldBorder worldBorder = player.getWorld().getWorldBorder();
        final Location location = player.getLocation();
        if (worldBorder.isInside(location)) return;

        final double boostXZ = ConfigCache.borderBoostStrengthXZ;
        final double boostY = ConfigCache.borderBoostStrengthY;
        final double halfSize = worldBorder.getSize() / 2.0;
        final double centerX = worldBorder.getCenter().getX();
        final double centerZ = worldBorder.getCenter().getZ();
        final double maxX = centerX + halfSize;
        final double minX = centerX - halfSize;
        final double maxZ = centerZ + halfSize;
        final double minZ = centerZ - halfSize;

        final Vector velocity = player.getVelocity();
        if (location.getX() > maxX) {
            velocity.add(new Vector(-boostXZ, boostY, 0));
        } else if (location.getX() < minX) {
            velocity.add(new Vector(boostXZ, boostY, 0));
        }
        if (location.getZ() > maxZ) {
            velocity.add(new Vector(0, boostY, -boostXZ));
        } else if (location.getZ() < minZ) {
            velocity.add(new Vector(0, boostY, boostXZ));
        }
        player.setVelocity(velocity);
    }

}
