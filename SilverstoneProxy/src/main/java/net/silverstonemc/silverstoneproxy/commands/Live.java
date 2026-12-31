package net.silverstonemc.silverstoneproxy.commands;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.InheritanceNode;
import net.silverstonemc.silverstoneproxy.SilverstoneProxy;

import java.util.concurrent.TimeUnit;

public class Live implements SimpleCommand {
    public Live(SilverstoneProxy instance) {
        i = instance;
        luckPerms = instance.getLuckPerms();
    }

    private final LuckPerms luckPerms;
    private final SilverstoneProxy i;

    @Override
    public boolean hasPermission(final Invocation invocation) {
        return invocation.source().hasPermission("silverstone.owner");
    }

    @Override
    public void execute(final Invocation invocation) {
        CommandSource sender = invocation.source();

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Sorry, but only players can do that.", NamedTextColor.RED));
            return;
        }

        Group liveGroup = luckPerms.getGroupManager().getGroup("live");
        if (liveGroup == null) {
            player.sendMessage(Component.text("The live group doesn't exist!", NamedTextColor.RED));
            return;
        }

        User user = luckPerms.getPlayerAdapter(Player.class).getUser(player);

        if (player.hasPermission("silverstone.live")) {
            i.server.getCommandManager().executeAsync(player, "socialspy true");

            luckPerms.getUserManager().modifyUser(
                user.getUniqueId(), u -> {
                    Node node = InheritanceNode.builder(liveGroup).value(true).build();
                    u.data().remove(node);
                });

            player.sendMessage(Component.text("You are no longer live.", NamedTextColor.GRAY));

        } else {
            i.server.getCommandManager().executeAsync(player, "socialspy false");

            luckPerms.getUserManager().modifyUser(
                user.getUniqueId(), u -> {
                    Node node = InheritanceNode.builder(liveGroup).value(true).build();
                    u.data().add(node);
                });

            i.server.getScheduler().buildTask(
                i, () -> {
                    for (int x = 0; x < 50; x++) player.sendMessage(Component.empty());
                    player.sendMessage(Component.text("You are now live!", NamedTextColor.LIGHT_PURPLE));
                }).delay(100, TimeUnit.MILLISECONDS).schedule();
        }

        luckPerms.getUserManager().saveUser(user);
    }
}
