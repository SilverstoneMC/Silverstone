package net.silverstonemc.silverstoneglobal.discord;

import net.dv8tion.jda.api.utils.MarkdownUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.silverstonemc.silverstoneglobal.SilverstoneGlobal;
import net.silverstonemc.silverstoneglobal.utils.ChunkyUtil;
import net.silverstonemc.silverstoneglobal.utils.GetJasonUtil;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Plugin(name = "SilverstoneErrorLogger", category = "Core", elementType = "appender", printObject = true)
public class Errors extends AbstractAppender {
    private final List<String> errorQueue = new ArrayList<>();
    private final Deque<Long> messageTimestamps = new ArrayDeque<>();
    private boolean isErrorGroup;
    private boolean sendRateLimited = true;

    public Errors(JavaPlugin plugin) {
        super("SilverstoneErrorLogger", null, null, false, null);
        ((Logger) LogManager.getRootLogger()).addAppender(this);

        new BukkitRunnable() {
            @Override
            public void run() {
                dumpQueue();
            }
        }.runTaskTimerAsynchronously(plugin, 100, 100);
    }

    private static final Set<String> IGNORED_MESSAGES = Set.of(
        "Tried to load unrecognized recipe",
        "[com.fastasyncworldedit.core.queue.implementation.ParallelQueueExtent] Catching error");

    @Override
    public void append(LogEvent event) {
        String message = event.getMessage().getFormattedMessage();

        // Ignore certain messages
        for (String pattern : IGNORED_MESSAGES) if (message.contains(pattern)) return;

        if (event.getLevel() != Level.ERROR && event.getLevel() != Level.FATAL && event.getLevel() != Level.TRACE) {
            if (isErrorGroup) {
                dumpQueue();
                isErrorGroup = false;
            }
            return;
        }

        // Send message to Jason immediately on Minecraft
        Optional<Player> jason = GetJasonUtil.getPlayer();
        jason.ifPresent(player -> player.sendMessage(Component.text(
            "[Backend Error] " + message,
            NamedTextColor.RED)));

        String loggerName = event.getLoggerName().replaceAll(".*\\.", "");

        Instant instant = Instant.ofEpochMilli(event.getTimeMillis());
        ZonedDateTime zdt = instant.atZone(ZoneId.systemDefault());
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.US);
        String time = dtf.format(zdt);

        errorQueue.add("[" + time + " | " + event.getLevel() + "]: [" + loggerName + "] " + event.getMessage()
            .getFormattedMessage());
        isErrorGroup = true;
    }

    public void remove() {
        ((Logger) LogManager.getRootLogger()).removeAppender(this);
    }

    public void dumpQueue() {
        if (errorQueue.isEmpty()) return;

        StringBuilder builder = new StringBuilder();
        List<String> finalErrorQueue = new ArrayList<>(errorQueue);
        for (String error : finalErrorQueue) {
            if (builder.length() + error.length() >= 1997) {
                if (canSendMessage()) sendDiscordMessage(builder);
                builder = new StringBuilder();
            }

            builder.append(error).append("\n");
        }

        errorQueue.removeAll(finalErrorQueue);
        finalErrorQueue.clear();
        if (canSendMessage()) sendDiscordMessage(builder);
    }

    private boolean canSendMessage() {
        long now = System.currentTimeMillis();

        // Measured in milliseconds
        long timeWindow = 10000;
        // Remove timestamps outside the time window
        while (!messageTimestamps.isEmpty() && now - messageTimestamps.peekFirst() > timeWindow)
            messageTimestamps.pollFirst();

        // Max messages allowed per time window
        int rateLimit = 3;
        if (messageTimestamps.size() < rateLimit) {
            messageTimestamps.addLast(now);
            sendRateLimited = true;
            return true;
        } else {
            if (sendRateLimited) //noinspection DataFlowIssue
                SilverstoneGlobal.jda.getTextChannelById(1076713224612880404L).sendMessage(
                    "-# Limiting error output...").setSuppressedNotifications(true).queue();
            sendRateLimited = false;
            return false;
        }
    }

    private void sendDiscordMessage(StringBuilder builder) {
        // Make message silent if Jason is online or if Chunky is running
        //noinspection DataFlowIssue
        SilverstoneGlobal.jda.getTextChannelById(1076713224612880404L).sendMessage(MarkdownUtil.codeblock("accesslog",
            builder.toString())).setSuppressedNotifications(GetJasonUtil.getPlayer()
            .isPresent() || ChunkyUtil.isRunning()).queue();
    }
}
