package me.david.util;

import me.david.EventCore;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

/**
 * Thin convenience layer around {@link BukkitScheduler}. The plugin targets
 * Paper exclusively, so there is no Folia fallback – callers can interact
 * directly with {@link BukkitTask}.
 */
public final class Scheduler {

    private Scheduler() {
    }

    private static BukkitScheduler scheduler() {
        return Bukkit.getScheduler();
    }

    private static EventCore plugin() {
        return EventCore.getInstance();
    }

    public static void runSync(@NotNull Runnable runnable) {
        scheduler().runTask(plugin(), runnable);
    }

    public static void runAsync(@NotNull Runnable runnable) {
        scheduler().runTaskAsynchronously(plugin(), runnable);
    }

    public static @NotNull BukkitTask wait(@NotNull Runnable runnable, long delay) {
        return scheduler().runTaskLater(plugin(), runnable, Math.max(delay, 1));
    }

    public static @NotNull BukkitTask timer(@NotNull Runnable runnable, long delay, long period) {
        return scheduler().runTaskTimer(plugin(), runnable, Math.max(delay, 1), Math.max(period, 1));
    }

    public static @NotNull BukkitTask timerAsync(@NotNull Runnable runnable, long delay, long period) {
        return scheduler().runTaskTimerAsynchronously(plugin(), runnable, Math.max(delay, 1), Math.max(period, 1));
    }
}
