package net.silverstonemc.silverstoneproxy.commands;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;
import net.silverstonemc.silverstoneproxy.utils.WhitelistUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class Whitelist implements SimpleCommand {
    public Whitelist(SilverstoneProxy instance) {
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
        String[] args = invocation.arguments();
        TextComponent usage = Component.text(
            "Usage: /whitelist <<add | remove> <player> | list>",
            NamedTextColor.RED);

        if (args.length == 0) {
            sender.sendMessage(usage);
            return;
        }

        switch (args[0].toLowerCase()) {
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Please specify a player.", NamedTextColor.RED));
                    return;
                }
                new WhitelistUtils(i).addPlayer(args[1], sender);
            }

            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Please specify a player.", NamedTextColor.RED));
                    return;
                }
                new WhitelistUtils(i).removePlayer(args[1], sender);
            }

            case "list" -> {
                List<String> playerList = new WhitelistUtils(i).getPlayerList();

                if (playerList.isEmpty()) {
                    sender.sendMessage(Component.text("No players are whitelisted.", NamedTextColor.RED));
                    return;
                }

                sender.sendMessage(Component.text("Whitelisted players:", NamedTextColor.GREEN));
                for (String player : playerList)
                    sender.sendMessage(Component.text("- " + player, NamedTextColor.DARK_AQUA));
            }

            default -> sender.sendMessage(usage);
        }
    }

    final List<String> arguments = new ArrayList<>();

    @Override
    public CompletableFuture<List<String>> suggestAsync(final Invocation invocation) {
        String[] args = invocation.arguments();

        if (!arguments.contains("add")) arguments.add("add");
        if (!arguments.contains("remove")) arguments.add("remove");
        if (!arguments.contains("list")) arguments.add("list");

        if (args.length == 0) return CompletableFuture.completedFuture(arguments);

        List<String> arguments2 = new ArrayList<>(new WhitelistUtils(i).getPlayerList());

        List<String> result = new ArrayList<>();
        switch (args.length) {
            case 1 -> {
                for (String a : arguments)
                    if (a.toLowerCase().startsWith(args[0].toLowerCase())) result.add(a);
            }

            case 2 -> {
                for (String a : arguments2)
                    if (a.toLowerCase().startsWith(args[1].toLowerCase())) result.add(a);
            }
        }

        return CompletableFuture.completedFuture(result);
    }
}