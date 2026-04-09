package me.david.command.impl;

import me.david.EventCore;
import me.david.command.BukkitCommand;
import me.david.util.ConfigCache;
import me.david.util.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class AnnouncementCommand extends BukkitCommand {

    private final EventCore plugin;

    public AnnouncementCommand(EventCore plugin) {
        super("annoucement", "event.command.annoucement", "announce");
        this.plugin = plugin;
    }

    @Override
    public void onCommand(CommandSender sender, String label, String[] args) {
        if (!sender.hasPermission("event.command")) return;

        if (args.length == 0) {
            sender.sendMessage(MessageUtil.getPrefix().append(
                    MessageUtil.translateColorCodes("Usage: §c/annoucement <message>")));
            return;
        }

        final String message = String.join(" ", args);
        final Map<String, Component> replacements = Map.of(
                "%prefix%", MessageUtil.getPrefix(),
                "%message%", MessageUtil.translateColorCodes(message)
        );

        final Component formatted = MessageUtil.format("Messages.AnnoucementCommand.MessageFormat", replacements);
        final boolean titleEnabled = ConfigCache.announcementTitleEnabled;
        final Title title = titleEnabled
                ? Title.title(
                    MessageUtil.format("Messages.AnnoucementCommand.Title.Title", replacements),
                    MessageUtil.format("Messages.AnnoucementCommand.Title.SubTitle", replacements))
                : null;

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(formatted);
            if (title != null) {
                player.showTitle(title);
            }
        }
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, String[] args) throws IllegalArgumentException {
        return Collections.emptyList();
    }
}
