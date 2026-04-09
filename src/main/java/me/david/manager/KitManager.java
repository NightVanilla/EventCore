package me.david.manager;

import lombok.Getter;
import me.david.EventCore;
import me.david.api.events.kit.KitDeleteEvent;
import me.david.api.events.kit.KitEnableEvent;
import me.david.api.events.kit.KitGiveEvent;
import me.david.api.events.kit.KitSaveEvent;
import me.david.util.MessageUtil;
import me.david.util.Scheduler;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@Getter
public class KitManager {

    private static final Logger LOGGER = Logger.getLogger("KitManager");

    /** Player inventory is 36 main slots + 4 armor + 1 offhand = 41 slots. */
    private static final int INVENTORY_SLOTS = 41;

    private volatile String enabledKit = "default";
    private final Map<String, Map<Integer, ItemStack>> kits = new ConcurrentHashMap<>();

    public KitManager() {
        loadAllKits();
    }

    public void give(@NotNull final Player player) {
        final Map<Integer, ItemStack> kitItems = kits.get(enabledKit);
        if (kitItems == null || kitItems.isEmpty()) return;

        final KitGiveEvent kitGiveEvent = new KitGiveEvent(player, enabledKit);
        Bukkit.getPluginManager().callEvent(kitGiveEvent);
        if (kitGiveEvent.isCancelled()) return;

        final PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(null);

        for (Map.Entry<Integer, ItemStack> entry : kitItems.entrySet()) {
            inventory.setItem(entry.getKey(), entry.getValue());
        }
    }

    public void loadAllKits() {
        kits.clear();
        final FileConfiguration config = EventCore.getInstance().getConfig();
        enabledKit = config.getString("Kits.EnabledKit", "default");

        final ConfigurationSection section = config.getConfigurationSection("Kits.Kits");
        if (section == null) return;

        for (String kitName : section.getKeys(false)) {
            final ConfigurationSection kitSection = section.getConfigurationSection(kitName);
            if (kitSection == null) continue;

            final Map<Integer, ItemStack> map = new HashMap<>();
            for (String key : kitSection.getKeys(false)) {
                try {
                    int slot = Integer.parseInt(key);
                    ItemStack item = kitSection.getItemStack(key);
                    if (item != null) map.put(slot, item.clone());
                } catch (NumberFormatException ignored) {
                    // non-numeric keys (e.g. "-" placeholder) are skipped
                }
            }
            kits.put(kitName, Map.copyOf(map));
        }
        LOGGER.info("Loaded " + kits.size() + " kits into memory.");
    }

    public void save(@NotNull final String kit, @NotNull final Player player) {
        final KitSaveEvent kitSaveEvent = new KitSaveEvent(kit, player);
        Bukkit.getPluginManager().callEvent(kitSaveEvent);
        if (kitSaveEvent.isCancelled()) return;

        try {
            final FileConfiguration config = EventCore.getInstance().getConfig();
            config.set("Kits.Kits." + kit, null);
            final ConfigurationSection kitSection = config.createSection("Kits.Kits." + kit);

            final Map<Integer, ItemStack> cacheMap = new HashMap<>();
            final PlayerInventory inventory = player.getInventory();
            for (int i = 0; i < INVENTORY_SLOTS; i++) {
                final ItemStack item = inventory.getItem(i);
                if (item != null && !item.getType().isAir()) {
                    kitSection.set(String.valueOf(i), item);
                    cacheMap.put(i, item.clone());
                }
            }

            kits.put(kit, Map.copyOf(cacheMap));
            saveConfigAsync();

            player.sendMessage(MessageUtil.getPrefix().append(Component.text("§aKit saved & cached!")));
        } catch (Exception e) {
            player.sendMessage(MessageUtil.getPrefix().append(Component.text("§cFailed to save kit!")));
            LOGGER.warning("[KitManager] Failed to save kit: " + kit + " :" + e.getMessage());
        }
    }

    public void enable(@NotNull final String kit) {
        if (!kits.containsKey(kit)) {
            LOGGER.warning("Tried to enable unknown kit: " + kit);
            return;
        }

        final String previousKit = enabledKit;
        final KitEnableEvent event = new KitEnableEvent(kit, previousKit);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        enabledKit = kit;
        EventCore.getInstance().getConfig().set("Kits.EnabledKit", kit);
        saveConfigAsync();

        Bukkit.getOnlinePlayers().forEach(this::give);
    }

    public void delete(@NotNull final String kit) {
        final KitDeleteEvent event = new KitDeleteEvent(kit);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        kits.remove(kit);
        EventCore.getInstance().getConfig().set("Kits.Kits." + kit, null);
        saveConfigAsync();
    }

    private void saveConfigAsync() {
        Scheduler.runAsync(() -> {
            try {
                EventCore.getInstance().saveConfig();
            } catch (Exception e) {
                LOGGER.warning("[KitManager] Failed to persist config: " + e.getMessage());
            }
        });
    }
}
