package net.silverstonemc.silverstoneproxy.events;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;

public class PluginMessages {
    public PluginMessages(SilverstoneProxy instance) {
        i = instance;
    }

    private final SilverstoneProxy i;

    @Subscribe
    public void onMessageReceive(PluginMessageEvent event) {
        if (event.getIdentifier() != SilverstoneProxy.IDENTIFIER) return;
        if (!(event.getSource() instanceof ServerConnection connection)) return;
        Player sender = connection.getPlayer();

        ByteArrayDataInput in = ByteStreams.newDataInput(event.getData());
        String subchannel = in.readUTF();

        switch (subchannel) {
            case "afk-off" -> {
                sender.sendMessage(Component.text(
                    "* You are no longer AFK",
                    NamedTextColor.GRAY,
                    TextDecoration.ITALIC));

                for (Player player : i.server.getAllPlayers()) {
                    if (player == sender) continue;

                    player.sendMessage(Component.text(
                        "* " + sender.getUsername() + " is no longer AFK",
                        NamedTextColor.GRAY,
                        TextDecoration.ITALIC));
                }
            }

            case "afk-on" -> {
                String message = in.readUTF();

                sender.sendMessage(Component.text(
                    "\n* You are now AFK " + message + "\n",
                    NamedTextColor.GRAY,
                    TextDecoration.ITALIC));

                for (Player player : i.server.getAllPlayers()) {
                    if (player == sender) continue;

                    player.sendMessage(Component.text(
                        "* " + sender.getUsername() + " is now AFK " + message,
                        NamedTextColor.GRAY,
                        TextDecoration.ITALIC));
                }
            }

            case "kick" -> sender.disconnect(GsonComponentSerializer.gson().deserialize(in.readUTF())
                .colorIfAbsent(NamedTextColor.GRAY));
        }
    }
}
