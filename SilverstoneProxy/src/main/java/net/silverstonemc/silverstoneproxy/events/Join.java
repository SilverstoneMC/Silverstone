package net.silverstonemc.silverstoneproxy.events;

import static net.silverstonemc.silverstoneproxy.ConfigurationManager.FileType.CONFIG;
import static net.silverstonemc.silverstoneproxy.ConfigurationManager.FileType.PREVIOUS;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.util.ServerLink;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;
import net.silverstonemc.silverstoneproxy.UserManager;
import net.silverstonemc.silverstoneproxy.utils.NicknameUtils;
import net.silverstonemc.silverstoneproxy.utils.WhitelistUtils;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.awt.*;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class Join {
    public Join(SilverstoneProxy instance) {
        i = instance;
    }

    private final SilverstoneProxy i;

    @Subscribe
    public void setServer(PlayerChooseInitialServerEvent event) {
        if (event.getInitialServer().isEmpty()) return;

        // Get the server the player should be sent to, if any
        ConfigurationNode forcedServerNode = i.fileManager.files.get(PREVIOUS).node(
            "servers",
            event.getPlayer().getUniqueId().toString());
        if (forcedServerNode.virtual()) return;

        // If the forced server no longer exists, gracefully delete it
        Optional<RegisteredServer> forcedServer = i.server.getServer(forcedServerNode.getString());
        if (forcedServer.isEmpty()) {
            try {
                forcedServerNode.set(null);
                i.fileManager.save(PREVIOUS);
            } catch (SerializationException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        event.setInitialServer(forcedServer.get());
    }

    @Subscribe
    public void onServerConnect(ServerPreConnectEvent event) {
        if (!event.getResult().isAllowed()) return;
        if (event.getPreviousServer() != null) return;

        int version = event.getPlayer().getProtocolVersion().getProtocol();
        i.logger.info("{} is joining with protocol version {}", event.getPlayer().getUsername(), version);

        // Disallow non-whitelisted players
        if (!new WhitelistUtils(i).isWhitelisted(event.getPlayer())) {
            event.setResult(ServerPreConnectEvent.ServerResult.denied());

            event.getPlayer().disconnect(Component.text().append(
                Component.text("You are not whitelisted on this server!\n\n", NamedTextColor.RED),
                Component.text("Please join the Discord to request access: ", NamedTextColor.GRAY),
                Component.text("https://discord.gg/VVSUEPd", NamedTextColor.AQUA)).build());
            return;
        }

        // Disallow anything less than minimum version
        if (version < i.fileManager.files.get(CONFIG).node("minimum-protocol-version").getInt()) {
            event.setResult(ServerPreConnectEvent.ServerResult.denied());

            event.getPlayer().disconnect(Component.text().append(
                Component.text("Your client isn't compatible with the server!\n\n", NamedTextColor.RED),
                Component.text(
                    MessageFormat.format(
                        "Please update to at least Minecraft {0} to join.",
                        i.fileManager.files.get(CONFIG).node("minimum-version").getString()),
                    NamedTextColor.GRAY)).build());
        }
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        Player player = event.getPlayer();
        String username = player.getUsername();
        UUID uuid = player.getUniqueId();

        // Delay slightly to ensure the player has fully joined
        i.server.getScheduler().buildTask(
            i, () -> {
                if (event.getPreviousServer().isPresent()) {
                    Component displayName = new NicknameUtils(i).getDisplayName(uuid);
                    TextComponent message = Component.text().append(
                        displayName.colorIfAbsent(NamedTextColor.AQUA),
                        Component.text(" has switched to the ", NamedTextColor.GRAY),
                        Component.text(event.getServer().getServerInfo().getName(), NamedTextColor.AQUA),
                        Component.text(" server", NamedTextColor.GRAY)).build();

                    for (Player players : i.server.getAllPlayers())
                        players.sendMessage(message);

                    i.server.getConsoleCommandSource().sendMessage(message);

                    ByteArrayDataOutput out = ByteStreams.newDataOutput();
                    out.writeUTF("switchsound");
                    out.writeUTF(event.getPlayer().getUniqueId().toString());
                    for (RegisteredServer servers : i.server.getAllServers())
                        servers.sendPluginMessage(SilverstoneProxy.IDENTIFIER, out.toByteArray());

                    return;
                }

                // Send server links
                List<ServerLink> links = new ArrayList<>();
                links.add(ServerLink.serverLink(ServerLink.Type.ANNOUNCEMENTS, "https://discord.gg/VVSUEPd"));
                links.add(ServerLink.serverLink(ServerLink.Type.COMMUNITY, "https://discord.gg/VVSUEPd"));
                links.add(ServerLink.serverLink(ServerLink.Type.STATUS, "https://status.silverstonemc.net"));
                player.setServerLinks(links);

                // Non-same client/server version message
                if (event.getPlayer().getProtocolVersion().getProtocol() != i.fileManager.files.get(CONFIG)
                    .node("current-protocol-version").getInt()) i.server.getScheduler().buildTask(
                    i, () -> event.getPlayer().sendMessage(Component.text(
                        "The server is currently built using Minecraft " + i.fileManager.files.get(CONFIG)
                            .node("current-version")
                            .getString() + "; we recommend using that version for the best experience.",
                        NamedTextColor.RED))).delay(2, TimeUnit.SECONDS).schedule();

                // Add the user if they don't exist and send a notification
                boolean userExists = UserManager.playerMap.containsKey(uuid);
                if (!userExists) {
                    for (Player players : i.server.getAllPlayers())
                        players.sendMessage(Component.text("Welcome to Silverstone, ", NamedTextColor.GREEN)
                            .append(
                                Component.text(username, NamedTextColor.AQUA),
                                Component.text("!", NamedTextColor.GREEN)));

                    new Thread(
                        () -> {
                            TextChannel discord = SilverstoneProxy.jda.getTextChannelById(1075643222832984075L);

                            EmbedBuilder embed = new EmbedBuilder();
                            embed.setAuthor(
                                username + " is new",
                                null,
                                "https://mc-heads.net/avatar/" + uuid);
                            embed.setImage("https://mc-heads.net/body/" + uuid);
                            embed.setColor(new Color(36, 197, 19));

                            //noinspection DataFlowIssue
                            discord.sendMessageEmbeds(embed.build()).queue();
                        }, "New Player Discord").start();

                    new UserManager(i).addUser(uuid, username);
                }

                // Set nickname
                Component displayName = new NicknameUtils(i).getDisplayName(uuid);
                new NicknameUtils(i).changeDisplayName(player, displayName);

                // Join message
                TextComponent message = Component.text().append(
                    Component.text("+ ", NamedTextColor.DARK_GREEN, TextDecoration.BOLD),
                    displayName.colorIfAbsent(NamedTextColor.AQUA)).build();

                for (Player players : i.server.getAllPlayers())
                    players.sendMessage(message);

                i.server.getConsoleCommandSource().sendMessage(message);

                // Send join sound
                ByteArrayDataOutput out = ByteStreams.newDataOutput();
                out.writeUTF("joinsound");
                out.writeUTF(event.getPlayer().getUniqueId().toString());
                for (RegisteredServer servers : i.server.getAllServers())
                    servers.sendPluginMessage(SilverstoneProxy.IDENTIFIER, out.toByteArray());

                // Update the username if it has changed
                if (userExists && !UserManager.playerMap.get(uuid).equals(username)) {
                    String oldUsername = new UserManager(i).getUsername(uuid);

                    // Notify everyone online if not vanished
                    i.server.getScheduler().buildTask(
                        i, () -> {
                            for (Player players : i.server.getAllPlayers())
                                players.sendMessage(Component.text(username, NamedTextColor.AQUA).append(
                                    Component.text(" was previously known as ", NamedTextColor.GRAY),
                                    Component.text(oldUsername, NamedTextColor.AQUA)));
                        }).delay(1, TimeUnit.SECONDS).schedule();

                    // Notify the Discord
                    EmbedBuilder embed = new EmbedBuilder();
                    embed.setAuthor(
                        username + " was previously known as: " + oldUsername,
                        null,
                        "https://mc-heads.net/avatar/" + uuid);
                    embed.setColor(new Color(0x2b2d31));
                    //noinspection DataFlowIssue
                    SilverstoneProxy.jda.getTextChannelById(1075643222832984075L)
                        .sendMessageEmbeds(embed.build()).queue();

                    UserManager.playerMap.remove(uuid);
                    new UserManager(i).addUser(uuid, username);
                    new WhitelistUtils(i).addPlayer(username, i.server.getConsoleCommandSource());
                }
            }).delay(1, TimeUnit.MILLISECONDS).schedule();
    }
}
