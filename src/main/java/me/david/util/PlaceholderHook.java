package me.david.util;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.david.EventCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.util.List;
import java.util.regex.Pattern;

public final class PlaceholderHook extends PlaceholderExpansion {

    private static final DecimalFormat KD_FORMAT = new DecimalFormat("#0.00");
    private static final long TPS_CACHE_TTL_MS = 1_000L;
    private static final Pattern COLOR_CODE = Pattern.compile("[§&][0-9a-fk-orA-FK-OR]");

    private volatile long tpsLastFetch = 0L;
    private volatile String tpsCachedValue = "";

    @Override
    public @NotNull String getIdentifier() {
        return "eventcore";
    }

    @Override
    public @NotNull String getAuthor() {
        return "VertrauterDavid & JavaMio";
    }

    @Override
    public @NotNull String getVersion() {
        return EventCore.getInstance().getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @NotNull List<String> getPlaceholders() {
        return List.of(
                "total",
                "alive",
                "kills",
                "deaths",
                "kd",
                "totems",
                "border",
                "ping",
                "tps"
        );
    }

    @Override
    public @NotNull String onPlaceholderRequest(final Player player, final @NotNull String params) {
        if (player == null) return "";

        return switch (params) {
            case "total" -> String.valueOf(PlayerUtil.getTotal());
            case "alive" -> String.valueOf(PlayerUtil.getAlive());
            case "kills" -> String.valueOf(player.getStatistic(Statistic.PLAYER_KILLS));
            case "deaths" -> String.valueOf(player.getStatistic(Statistic.DEATHS));
            case "kd" -> formatKD(player);
            case "totems" -> String.valueOf(countTotems(player));
            case "border" -> String.valueOf((int) (player.getWorld().getWorldBorder().getSize() / 2));
            case "ping" -> String.valueOf(player.isOnline() ? (int) (player.getPing() * 0.8) : 0);
            case "tps" -> formatTPS();
            default -> "";
        };
    }

    @Contract(pure = true)
    private static @NotNull String formatKD(final @NotNull Player player) {
        final double kills = player.getStatistic(Statistic.PLAYER_KILLS);
        final double deaths = player.getStatistic(Statistic.DEATHS);
        final double ratio = deaths == 0 ? kills : kills / deaths;
        return KD_FORMAT.format(Math.max(0, ratio));
    }

    private static int countTotems(final @NotNull Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.TOTEM_OF_UNDYING) {
                count += item.getAmount();
            }
        }
        return count;
    }

    private @NotNull String formatTPS() {
        final long now = System.currentTimeMillis();
        if (now - tpsLastFetch < TPS_CACHE_TTL_MS && !tpsCachedValue.isEmpty()) {
            return tpsCachedValue;
        }

        String value;
        if (Bukkit.getPluginManager().isPluginEnabled("spark")) {
            final String raw = PlaceholderAPI.setPlaceholders(null, "%spark_tps_5m%");
            final String stripped = COLOR_CODE.matcher(raw).replaceAll("").replace("*", "").trim();
            value = stripped.isEmpty() ? "?" : stripped.split("\\.")[0];
        } else {
            value = String.format("%.0f", Bukkit.getServer().getTPS()[0]);
        }

        tpsCachedValue = value;
        tpsLastFetch = now;
        return value;
    }
}
