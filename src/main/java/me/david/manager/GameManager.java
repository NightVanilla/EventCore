package me.david.manager;

import lombok.Getter;
import me.david.EventCore;
import me.david.api.events.game.GameStartEvent;
import me.david.api.events.game.GameStopEvent;
import me.david.api.events.game.GameTimerTickEvent;
import me.david.api.events.game.InGameTimerTickEvent;
import me.david.util.BorderUtil;
import me.david.util.ConfigCache;
import me.david.util.MessageUtil;
import me.david.util.PlayerUtil;
import me.david.util.Scheduler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Map;

@Getter
public class GameManager {

    private volatile boolean running = false;
    private volatile boolean timerRunning = false;

    private Scheduler.TaskWrapper startTask;
    private Scheduler.TaskWrapper autoStopTask;
    private Scheduler.TaskWrapper autoDropTask;
    private Scheduler.TaskWrapper timerTask;

    private int timer;
    private long inGameTimer;
    private boolean autoDropped = false;

    public void start() {
        stopAllTimers();
        if (timerRunning) return;

        running = false;
        autoDropped = false;
        timerRunning = true;

        timer = ConfigCache.startTimerSeconds;

        final GameStartEvent gameStartEvent = new GameStartEvent(timer);
        Bukkit.getPluginManager().callEvent(gameStartEvent);
        if (gameStartEvent.isCancelled()) {
            timerRunning = false;
            return;
        }

        startTask = Scheduler.timer(this::tickStart, 0, 20);

        if (ConfigCache.autoStop1Player) {
            autoStopTask = Scheduler.timer(() -> {
                if (running && PlayerUtil.getAlive() == 1) {
                    running = false;
                    Scheduler.runSync(() -> stop(
                            Bukkit.getOnlinePlayers().stream()
                                    .filter(player -> player.getGameMode() == GameMode.SURVIVAL)
                                    .findFirst()
                                    .map(Player::getName)
                                    .orElse("Unknown")
                    ));
                }
            }, 0, 20);
        }

        if (ConfigCache.dropOnPlayerCountEnabled) {
            final long dropThreshold = ConfigCache.dropOnPlayerCount;
            autoDropTask = Scheduler.timer(() -> {
                if (running && !autoDropped && PlayerUtil.getAlive() <= dropThreshold) {
                    autoDropped = true;
                    EventCore.getInstance().getMapManager().drop();
                }
            }, 0, 20);
        }
    }

    private void tickStart() {
        if (!timerRunning || running) return;

        final int current = timer;
        Bukkit.getPluginManager().callEvent(new GameTimerTickEvent(current));

        final Component prefix = MessageUtil.getPrefix();
        if (current > 0) {
            final String color = EventCore.getInstance().getConfig()
                    .getString("Messages.StartTimer.Colors." + current + "sec", "");
            final Map<String, Component> replacements = Map.of(
                    "%timer%", MessageUtil.translateColorCodes(color + current + "§7"),
                    "%prefix%", prefix
            );
            final Component message = prefix.append(MessageUtil.format("Messages.StartTimer.Message", replacements));
            final Title title = Title.title(
                    MessageUtil.format("Messages.StartTimer.Title", replacements),
                    MessageUtil.format("Messages.StartTimer.SubTitle", replacements)
            );
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(message);
                player.showTitle(title);
                player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 5, 5);
            }
            timer = current - 1;
            return;
        }

        final Component message = prefix.append(MessageUtil.get("Messages.Start.Message"));
        final Title title = Title.title(
                MessageUtil.get("Messages.Start.Title"),
                MessageUtil.get("Messages.Start.SubTitle")
        );
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
            player.showTitle(title);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 5, 5);
        }

        for (World world : Bukkit.getWorlds()) {
            world.setDifficulty(Difficulty.HARD);
        }

        if (ConfigCache.ingameTimerEnabled && !ConfigCache.actionBarEnabled) {
            startInGameTimer();
        }

        for (String command : ConfigCache.startCustomCommands) {
            Scheduler.dispatchCommand(() ->
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.substring(1)));
        }

        running = true;
        timerRunning = false;

        if (startTask != null) {
            startTask.cancel();
            startTask = null;
        }
    }

    public void stop(final String winner) {
        final GameStopEvent gameStopEvent = new GameStopEvent(winner);
        Bukkit.getPluginManager().callEvent(gameStopEvent);
        if (gameStopEvent.isCancelled()) {
            return;
        }

        running = false;
        timerRunning = false;
        BorderUtil.lastOptimal = BorderUtil.borderDefault;

        stopInGameTimer();
        stopAllTimers();

        final Component prefix = MessageUtil.getPrefix();
        final Map<String, Component> replacements = Map.of(
                "%winner%", MessageUtil.translateColorCodes(winner),
                "%prefix%", prefix
        );
        final Component stopMessage = prefix.append(MessageUtil.format("Messages.Stop.Message", replacements));
        final Title stopTitle = Title.title(
                MessageUtil.format("Messages.Stop.Title", replacements),
                MessageUtil.format("Messages.Stop.SubTitle", replacements)
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(stopMessage);
            player.showTitle(stopTitle);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 5, 5);
            PlayerUtil.cleanPlayer(player);
        }

        for (World world : Bukkit.getWorlds()) {
            world.setDifficulty(Difficulty.PEACEFUL);
            world.getWorldBorder().setSize(BorderUtil.borderDefault);
        }

        for (String command : ConfigCache.stopCustomCommands) {
            Scheduler.dispatchCommand(() ->
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.substring(1)));
        }

        if (ConfigCache.autoMapReset) {
            EventCore.getInstance().getMapManager().reset();
        }
    }

    public void startInGameTimer() {
        inGameTimer = 0;

        if (timerTask != null) {
            timerTask.cancel();
            timerTask = null;
        }

        timerTask = Scheduler.timer(() -> {
            inGameTimer++;

            Bukkit.getPluginManager().callEvent(new InGameTimerTickEvent(inGameTimer));

            final long hours = inGameTimer / 3600;
            final long minutes = (inGameTimer % 3600) / 60;
            final long seconds = inGameTimer % 60;
            final String raw = ConfigCache.ingameTimerFormat
                    .replace("hh", String.format("%02d", hours))
                    .replace("mm", String.format("%02d", minutes))
                    .replace("ss", String.format("%02d", seconds));
            final Component actionBar = MessageUtil.translateColorCodes(raw);

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendActionBar(actionBar);
            }
        }, 0, 20);
    }

    public void stopInGameTimer() {
        inGameTimer = 0;
        if (timerTask != null) {
            timerTask.cancel();
            timerTask = null;
        }
    }

    private void stopAllTimers() {
        timerRunning = false;

        if (startTask != null) { startTask.cancel(); startTask = null; }
        if (autoStopTask != null) { autoStopTask.cancel(); autoStopTask = null; }
        if (autoDropTask != null) { autoDropTask.cancel(); autoDropTask = null; }
        if (timerTask != null) { timerTask.cancel(); timerTask = null; }
    }
}
