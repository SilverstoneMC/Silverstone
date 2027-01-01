package net.silverstonemc.silverstoneproxy.events;

import static net.silverstonemc.silverstoneproxy.ConfigurationManager.FileType.PREVIOUS;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;
import net.silverstonemc.silverstoneproxy.utils.NicknameUtils;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class Leave {
    public Leave(SilverstoneProxy instance) {
        i = instance;
    }

    public static final Map<String, UUID> recentlyQuit = new HashMap<>();

    private final SilverstoneProxy i;

    @Subscribe
    public void onQuit(DisconnectEvent event) {
        if (event.getLoginStatus() == DisconnectEvent.LoginStatus.CONFLICTING_LOGIN) return;
        if (event.getLoginStatus() == DisconnectEvent.LoginStatus.PRE_SERVER_JOIN) return;
        if (event.getLoginStatus() == DisconnectEvent.LoginStatus.CANCELLED_BY_PROXY) return;
        if (event.getLoginStatus() == DisconnectEvent.LoginStatus.CANCELLED_BY_USER_BEFORE_COMPLETE) return;

        Player player = event.getPlayer();

        // Save player's previous server, assuming it's not the default (survival)
        if (player.getCurrentServer().isPresent()) {
            String serverName = player.getCurrentServer().get().getServerInfo().getName();

            try {
                ConfigurationNode previousNode = i.fileManager.files.get(PREVIOUS).node(
                    "servers",
                    event.getPlayer().getUniqueId().toString());

                // Remove the previous server if it was survival - we like clean files :)
                if (serverName.equals("survival")) previousNode.set(null);
                else previousNode.set(serverName);

                i.fileManager.save(PREVIOUS);
            } catch (SerializationException e) {
                throw new RuntimeException(e);
            }
        }

        // Add user to cache for crash/timeout messages
        recentlyQuit.put(player.getUsername(), player.getUniqueId());
        // Then remove them from the cache after 3 seconds
        i.server.getScheduler().buildTask(i, () -> recentlyQuit.remove(player.getUsername())).delay(
            3,
            TimeUnit.SECONDS).schedule();

        TextComponent.Builder message = Component.text().append(
            Component.text("- ", NamedTextColor.RED, TextDecoration.BOLD),
            new NicknameUtils(i).getDisplayName(player.getUniqueId())).colorIfAbsent(NamedTextColor.AQUA);

        for (Player players : i.server.getAllPlayers()) players.sendMessage(message);

        i.server.getConsoleCommandSource().sendMessage(message);

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("leavesound");
        out.writeUTF(event.getPlayer().getUniqueId().toString());
        for (RegisteredServer servers : i.server.getAllServers())
            servers.sendPluginMessage(SilverstoneProxy.IDENTIFIER, out.toByteArray());

        Chat.lastMessages.remove(player.getUniqueId());
    }
}
