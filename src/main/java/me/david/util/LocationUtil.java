package me.david.util;

import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@UtilityClass
public class LocationUtil {

    public @Nullable Location fromString(@Nullable String in) {
        if (in == null) return null;
        final String[] parts = in.split("/");
        if (parts.length < 4) return null;
        final World world = Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        try {
            final double x = Double.parseDouble(parts[1]);
            final double y = Double.parseDouble(parts[2]);
            final double z = Double.parseDouble(parts[3]);
            final float yaw = parts.length > 4 ? Float.parseFloat(parts[4]) : 0f;
            return new Location(world, x, y, z, yaw, 0f);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public @NotNull String toString(@NotNull Location location) {
        final World world = location.getWorld();
        final String worldName = world != null ? world.getName() : "world";
        final double centerX = location.getBlockX() + 0.5;
        final double centerZ = location.getBlockZ() + 0.5;
        final int snappedYaw = Math.round(location.getYaw() / 45f) * 45;
        return worldName + "/" + centerX + "/" + location.getBlockY() + "/" + centerZ + "/" + snappedYaw;
    }

}
