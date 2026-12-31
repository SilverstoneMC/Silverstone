package net.silverstonemc.silverstoneproxy.commands;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;
import net.silverstonemc.silverstoneproxy.utils.NicknameUtils;

public class BaseCommand implements SimpleCommand {
    public BaseCommand(SilverstoneProxy instance) {
        i = instance;
    }

    @Override
    public boolean hasPermission(final Invocation invocation) {
        return invocation.source().hasPermission("silverstone.admin");
    }

    private final SilverstoneProxy i;

    @Override
    public void execute(final Invocation invocation) {
        CommandSource sender = invocation.source();

        // Reload files
        i.fileManager.loadFiles();

        // Update nicknames
        for (Player player : i.server.getAllPlayers())
            new NicknameUtils(i).changeDisplayName(
                player,
                new NicknameUtils(i).getDisplayName(player.getUniqueId()));

        sender.sendMessage(Component.text("SilverstoneProxy reloaded!", NamedTextColor.GREEN));
    }
}
