package net.silverstonemc.silverstoneglobal.events;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class JoinAndLeave implements Listener {
    public JoinAndLeave(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private final JavaPlugin plugin;

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.joinMessage(null);

        // #serverSpecific
        // Add survival gang role to new survival players
        //noinspection DataFlowIssue
        if (!event.getPlayer().hasPlayedBefore() && plugin.getConfig().getString("server").equalsIgnoreCase(
            "survival")) Bukkit.dispatchCommand(
            Bukkit.getConsoleSender(),
            "lp user " + event.getPlayer().getUniqueId() + " parent add survivalgang");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.quitMessage(null);
    }
}
