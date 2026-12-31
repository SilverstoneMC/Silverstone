package net.silverstonemc.silverstoneproxy.utils;

import static net.silverstonemc.silverstoneproxy.ConfigurationManager.FileType.WHITELIST;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.silverstonemc.silverstoneproxy.BasicPlayer;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;
import net.silverstonemc.silverstoneproxy.UserManager;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.ArrayList;
import java.util.List;

public class WhitelistUtils {
    public WhitelistUtils(SilverstoneProxy instance) {
        i = instance;
    }

    private final SilverstoneProxy i;

    public void addPlayer(String player, CommandSource sender) {
        i.server.getScheduler().buildTask(
            i, () -> {
                BasicPlayer playerInfo = new UserManager(i).fetchPlayerInfo(player, sender);

                if (playerInfo == null) {
                    sender.sendMessage(Component.text(
                        "Player " + player + " not found.",
                        NamedTextColor.RED));
                    return;
                }

                String uuid = playerInfo.uuid().toString();
                try {
                    ConfigurationNode whitelistNode = i.fileManager.files.get(WHITELIST).node(
                        "whitelist",
                        uuid);

                    if (whitelistNode.virtual()) {
                        whitelistNode.set(playerInfo.name());
                        i.fileManager.save(WHITELIST);

                        sender.sendMessage(Component.text("Added ", NamedTextColor.GREEN)
                            .append(Component.text(playerInfo.name()), Component.text(" to the whitelist.")));

                    } else sender.sendMessage(Component.text(
                        playerInfo.name() + " is already whitelisted.",
                        NamedTextColor.RED));

                } catch (SerializationException e) {
                    throw new RuntimeException(e);
                }
            }).schedule();
    }

    public void removePlayer(String player, CommandSource sender) {
        //noinspection DataFlowIssue
        String uuid = i.fileManager.files.get(WHITELIST).node("whitelist").childrenMap().entrySet().stream()
            .filter(entry -> entry.getValue().getString().equalsIgnoreCase(player)).map(entry -> entry
                .getKey().toString()).findFirst().orElse(null);

        if (uuid == null) {
            sender.sendMessage(Component.text(player + " is already not whitelisted!", NamedTextColor.RED));
            return;
        }

        try {
            ConfigurationNode whitelistNode = i.fileManager.files.get(WHITELIST).node("whitelist", uuid);

            String username = whitelistNode.getString();
            whitelistNode.set(null);
            i.fileManager.save(WHITELIST);

            sender.sendMessage(Component.text(
                "Removed " + username + " from the whitelist.",
                NamedTextColor.GREEN));

        } catch (SerializationException e) {
            throw new RuntimeException(e);
        }
    }

    public List<String> getPlayerList() {
        ConfigurationNode whitelistNode = i.fileManager.files.get(WHITELIST).node("whitelist");

        if (whitelistNode.virtual()) return new ArrayList<>();

        List<String> playerList = new ArrayList<>();
        for (ConfigurationNode users : whitelistNode.childrenMap().values()) {
            //noinspection DataFlowIssue
            String username = whitelistNode.node(users.key()).getString();
            playerList.add(username);
        }

        return playerList;
    }

    public boolean isWhitelisted(Player player) {
        ConfigurationNode whitelistNode = i.fileManager.files.get(WHITELIST).node(
            "whitelist",
            player.getUniqueId().toString());

        return !whitelistNode.virtual();
    }
}
