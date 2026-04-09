package me.david.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public class AutoBroadcast implements Runnable {

    private int index = 0;

    @Override
    public void run() {
        if (!ConfigCache.autoBroadcastEnabled) return;

        final List<String> messages = ConfigCache.autoBroadcastMessages;
        if (messages.isEmpty()) return;

        if (index >= messages.size()) {
            index = 0;
        }

        final String message = messages.get(index++);
        if (ConfigCache.autoBroadcastUseCommand) {
            final String command = ConfigCache.autoBroadcastCommand.replace("%message%", message);
            Scheduler.runSync(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            return;
        }

        final Component empty = Component.empty();
        final Component body = MessageUtil.translateColorCodes(message);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(empty);
            player.sendMessage(empty);
            player.sendMessage(body);
            player.sendMessage(empty);
            player.sendMessage(empty);
        }
    }

}
