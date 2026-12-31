package net.silverstonemc.silverstoneglobal;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.OnlineStatus;
import net.ess3.api.IEssentials;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.silverstonemc.silverstoneglobal.commands.*;
import net.silverstonemc.silverstoneglobal.commands.guis.ChatColorGUI;
import net.silverstonemc.silverstoneglobal.commands.guis.Tips;
import net.silverstonemc.silverstoneglobal.discord.Errors;
import net.silverstonemc.silverstoneglobal.discord.TPS;
import net.silverstonemc.silverstoneglobal.events.*;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.popcraft.chunky.api.ChunkyAPI;

import java.util.concurrent.TimeUnit;

@SuppressWarnings("DataFlowIssue")
public class SilverstoneGlobal extends JavaPlugin implements Listener {
    public static JDA jda;

    private static SilverstoneGlobal instance;
    private Errors errors;
    private IEssentials essentials;
    private ChunkyAPI chunky;

    @Override
    public void onEnable() {
        instance = this;
        essentials = (IEssentials) getServer().getPluginManager().getPlugin("Essentials");
        if (getServer().getPluginManager().getPlugin("Chunky") != null)
            chunky = getServer().getServicesManager().load(ChunkyAPI.class);

        saveDefaultConfig();

        new BukkitRunnable() {
            @Override
            public void run() {
                if (getConfig().getString("discord-token").isBlank()) {
                    getLogger().warning("Token is empty! Skipping Discord bot...");
                    return;
                }

                getLogger().info("Starting Discord bot...");
                JDABuilder builder = JDABuilder.createLight(getConfig().getString("discord-token"));
                builder.setStatus(OnlineStatus.ONLINE);
                builder.setEnableShutdownHook(false);
                jda = builder.build();

                try {
                    jda.awaitReady();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }

                errors = new Errors(instance);
                errors.start();
            }
        }.runTaskAsynchronously(this);

        getCommand("bclag").setExecutor(new Broadcasts());
        getCommand("bcnolag").setExecutor(new Broadcasts());
        getCommand("bcrestart").setExecutor(new Broadcasts());
        getCommand("bcshutdown").setExecutor(new Broadcasts());
        getCommand("centeronblock").setExecutor(new CenterOnBlock());
        getCommand("chatcolor").setExecutor(new ChatColorGUI());
        getCommand("effects").setExecutor(new Effects());
        getCommand("forcerestart").setExecutor(new Restart(this));
        getCommand("ggamerule").setExecutor(new GlobalGameRule());
        getCommand("ggamerule").setTabCompleter(new TabComplete());
        getCommand("glist").setExecutor(new Glist());
        getCommand("help").setExecutor(new Help(this));
        getCommand("listops").setExecutor(new ListOPs(this));
        getCommand("localchat").setExecutor(new LocalChat());
        getCommand("monitortps").setExecutor(new TPSMonitor(this));
        getCommand("nv").setExecutor(new NightVision());
        getCommand("quickrestart").setExecutor(new Restart(this));
        getCommand("restart").setExecutor(new Restart(this));
        getCommand("restartwhenempty").setExecutor(new Restart(this));
        getCommand("schedulerestart").setExecutor(new Restart(this));
        getCommand("spectate").setExecutor(new Spectate(this));
        getCommand("tips").setExecutor(new Tips(this));
        getCommand("updatecommands").setExecutor(new UpdateCommands());
        getCommand("watch").setExecutor(new Spectate(this));

        PluginManager pluginManager = getServer().getPluginManager();
        if (essentials != null) pluginManager.registerEvents(new AFK(this), this);
        pluginManager.registerEvents(new CancelChat(), this);
        pluginManager.registerEvents(new Gamemode(), this);
        pluginManager.registerEvents(new JoinAndLeave(), this);
        pluginManager.registerEvents(new Kick(), this);
        pluginManager.registerEvents(new TabComplete(), this);

        getServer().getMessenger().registerIncomingPluginChannel(
            this,
            "silverstone:pluginmsg",
            new PluginMessages());
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
        getServer().getMessenger().registerOutgoingPluginChannel(this, "silverstone:pluginmsg");

        new BukkitRunnable() {
            @Override
            public void run() {
                Whitelist.whitelist();
            }
        }.runTaskTimer(this, 100, 18000);

        new BukkitRunnable() {
            final TPS tps = new TPS();

            @Override
            public void run() {
                tps.checkTPS();
            }
        }.runTaskTimerAsynchronously(this, 300, 60);

        new BukkitRunnable() {
            final Heartbeat heartbeat = new Heartbeat(instance);

            @Override
            public void run() {
                heartbeat.sendHeartbeat();
            }
        }.runTaskTimerAsynchronously(this, 200, 1200);
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);

        errors.dumpQueue();
        errors.remove();

        getLogger().info("Shutting down Discord bot...");
        try {
            if (jda == null) return; // The bot was never started

            // Initating the shutdown, this closes the gateway connection and subsequently closes the requester queue
            jda.shutdown();
            // Allow at most 10 seconds for remaining requests to finish
            if (!jda.awaitShutdown(
                10,
                TimeUnit.SECONDS)) { // returns true if shutdown is graceful, false if timeout exceeded
                jda.shutdownNow(); // Cancel all remaining requests, and stop thread-pools
                jda.awaitShutdown(); // Wait until shutdown is complete (indefinitely)
            }
        } catch (NoClassDefFoundError | InterruptedException ignored) {
        }
    }

    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String @NotNull [] args) {
        saveDefaultConfig();
        reloadConfig();
        sender.sendMessage(Component.text("SilverstoneGlobal reloaded!", NamedTextColor.GREEN));
        return true;
    }

    public static SilverstoneGlobal getInstance() {
        return instance;
    }

    public IEssentials getEssentials() {
        return essentials;
    }

    public @Nullable ChunkyAPI getChunky() {
        return chunky;
    }
}
