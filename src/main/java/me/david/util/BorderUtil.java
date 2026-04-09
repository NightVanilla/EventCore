package me.david.util;

import me.david.EventCore;
import me.david.manager.MapManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;

public class BorderUtil implements Runnable {

    public static volatile int borderDefault = 200;
    public static volatile double borderDamageBuffer = 0.0;
    public static volatile double borderDamageAmount = 0.2;
    public static volatile int lastOptimal = borderDefault;
    public static volatile boolean autoBorder = false;

    public BorderUtil() {
        reload();
    }

    /** Refreshes cached border values from the backing configuration. */
    public static void reload() {
        var cfg = EventCore.getInstance().getConfig();
        borderDefault = cfg.getInt("Settings.WorldBorder.DefaultSize", 200);
        borderDamageBuffer = cfg.getDouble("Settings.WorldBorder.Damage.Buffer", 0.0);
        borderDamageAmount = cfg.getDouble("Settings.WorldBorder.Damage.Amount", 0.2);
        autoBorder = cfg.getBoolean("Settings.WorldBorder.AutoBorder", false);
        lastOptimal = borderDefault;
    }

    public static void setAutoBorder(boolean value) {
        autoBorder = value;
        EventCore.getInstance().getConfig().set("Settings.WorldBorder.AutoBorder", value);
        Scheduler.runAsync(EventCore.getInstance()::saveConfig);
    }

    @Override
    public void run() {
        if (!autoBorder) return;
        if (!EventCore.getInstance().getGameManager().isRunning()) return;

        final MapManager mapManager = EventCore.getInstance().getMapManager();
        final Location spawn = mapManager.getSpawnLocation();
        if (spawn == null) return;
        final World world = spawn.getWorld();
        if (world == null) return;

        final WorldBorder border = world.getWorldBorder();
        final double current = border.getSize();
        final int optimal = getOptimalSize();
        if (lastOptimal > optimal) {
            lastOptimal = optimal;
            // changeSize lerps the border from the current value to the target over
            // the given number of seconds – this is the non-deprecated replacement
            // for the old {@code setSize(double, long)} overload.
            final long shrinkSeconds = (long) (current - optimal);
            Scheduler.runSync(() -> border.changeSize(optimal, shrinkSeconds));
        }
    }

    private int getOptimalSize() {
        final int alive = PlayerUtil.getAlive();
        final int optimal = (int) (((Math.pow(alive, 2)) / 60 + 4 + 0.6 * alive) * 2);
        return Math.min(borderDefault, optimal);
    }

}
