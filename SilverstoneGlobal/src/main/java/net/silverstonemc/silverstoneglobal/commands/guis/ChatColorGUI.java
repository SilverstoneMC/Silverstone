package net.silverstonemc.silverstoneglobal.commands.guis;

import static net.kyori.adventure.text.format.NamedTextColor.*;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemBuilder;
import xyz.xenondevs.invui.window.Window;

public class ChatColorGUI implements CommandExecutor {
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Sorry, but only players can do that.", RED));
            return true;
        }

        // Create the inventory and open it
        openInventory(player);
        return true;
    }

    @SuppressWarnings("QuestionableName")
    private void openInventory(Player player) {

        // Items

        Item four = Item.builder().setItemProvider(new ItemBuilder(ItemType.RED_CONCRETE).setName(getItemName("Dark Red",
            DARK_RED))).addClickHandler(_ -> setChatColor(player, '4', DARK_RED)).build();

        Item c = Item.builder().setItemProvider(new ItemBuilder(ItemType.RED_TERRACOTTA).setName(getItemName("Red",
            RED))).addClickHandler(_ -> setChatColor(player, 'c', RED)).build();

        Item six = Item.builder().setItemProvider(new ItemBuilder(ItemType.ORANGE_CONCRETE).setName(
            getItemName("Gold", GOLD))).addClickHandler(_ -> setChatColor(player, '6', GOLD)).build();

        Item e = Item.builder().setItemProvider(new ItemBuilder(ItemType.YELLOW_CONCRETE).setName(getItemName("Yellow",
            YELLOW))).addClickHandler(_ -> setChatColor(player, 'e', YELLOW)).build();

        Item a = Item.builder().setItemProvider(new ItemBuilder(ItemType.LIME_CONCRETE).setName(getItemName("Green",
            GREEN))).addClickHandler(_ -> setChatColor(player, 'a', GREEN)).build();

        Item two = Item.builder()
            .setItemProvider(new ItemBuilder(ItemType.GREEN_CONCRETE).setName(getItemName(
                "Dark Green",
                DARK_GREEN))).addClickHandler(_ -> setChatColor(player, '2', DARK_GREEN)).build();

        Item three = Item.builder().setItemProvider(new ItemBuilder(ItemType.LIGHT_BLUE_TERRACOTTA).setName(
                getItemName("Dark Aqua", DARK_AQUA))).addClickHandler(_ -> setChatColor(player, '3', DARK_AQUA))
            .build();

        Item nine = Item.builder()
            .setItemProvider(new ItemBuilder(ItemType.BLUE_CONCRETE).setName(getItemName("Blue", BLUE)))
            .addClickHandler(_ -> setChatColor(player, '9', BLUE)).build();

        Item one = Item.builder().setItemProvider(new ItemBuilder(ItemType.BLUE_TERRACOTTA).setName(
                getItemName("Dark Blue", DARK_BLUE))).addClickHandler(_ -> setChatColor(player, '1', DARK_BLUE))
            .build();

        Item five = Item.builder().setItemProvider(new ItemBuilder(ItemType.PURPLE_CONCRETE).setName(
            getItemName("Dark Purple", DARK_PURPLE))).addClickHandler(_ -> setChatColor(
            player,
            '5',
            DARK_PURPLE)).build();

        Item d = Item.builder()
            .setItemProvider(new ItemBuilder(ItemType.MAGENTA_CONCRETE).setName(getItemName(
                "Purple",
                LIGHT_PURPLE))).addClickHandler(_ -> setChatColor(player, 'd', LIGHT_PURPLE)).build();

        Item eight = Item.builder().setItemProvider(new ItemBuilder(ItemType.GRAY_TERRACOTTA).setName(
                getItemName("Dark Gray", DARK_GRAY))).addClickHandler(_ -> setChatColor(player, '8', DARK_GRAY))
            .build();

        Item seven = Item.builder().setItemProvider(new ItemBuilder(ItemType.LIGHT_GRAY_CONCRETE).setName(
            getItemName("Gray", GRAY))).addClickHandler(_ -> setChatColor(player, '7', GRAY)).build();

        Item f = Item.builder().setItemProvider(new ItemBuilder(ItemType.WHITE_CONCRETE).setName(getItemName("White",
            WHITE))).addClickHandler(_ -> setChatColor(player, 'f', WHITE)).build();

        Item r = Item.builder().setItemProvider(new ItemBuilder(ItemType.BARRIER).setName(getItemName("Reset to Default",
            WHITE))).addClickHandler(_ -> setChatColor(player, 'r', WHITE)).build();

        // Create the GUI

        Gui gui = Gui.builder().setStructure(
            "# # # # # # # # #",
            "# 4 c 6 e a 2 3 #",
            "# 9 1 5 d 8 7 f #",
            "# # # # r # # # #",
            "# # # # # # # # #").addIngredient(
            '#',
            Item.simple(new ItemBuilder(ItemType.BLACK_STAINED_GLASS_PANE).hideTooltip(true))).addIngredient('4',
            four).addIngredient('c', c).addIngredient('6', six).addIngredient('e', e).addIngredient(
            'a',
            a).addIngredient('2', two).addIngredient('3', three).addIngredient('9', nine).addIngredient(
            '1',
            one).addIngredient('5', five).addIngredient('d', d).addIngredient('8', eight).addIngredient(
            '7',
            seven).addIngredient('f', f).addIngredient('r', r).build();

        Window.builder().setTitle(Component.text(
            "Chat Colors",
            TextColor.fromHexString("#a62828"),
            TextDecoration.BOLD)).setUpperGui(gui).open(player);
    }

    private TextComponent getItemName(String name, NamedTextColor color) {
        Map<TextDecoration, TextDecoration.State> noItalic = Map.of(
            TextDecoration.ITALIC,
            TextDecoration.State.FALSE);

        return Component.text(name, color, TextDecoration.BOLD).decorations(noItalic);
    }

    private void setChatColor(Player player, char value, NamedTextColor color) {
        // Tried using the API but this just works much easier lol
        if (value == 'r') {
            Bukkit.dispatchCommand(
                Bukkit.getConsoleSender(),
                "lp user " + player.getName() + " meta removesuffix 500");

            player.sendMessage(Component.text("Chat color reset to default."));

        } else {
            Bukkit.dispatchCommand(
                Bukkit.getConsoleSender(),
                "lp user " + player.getName() + " meta setsuffix 500 &" + value);

            player.sendMessage(Component.text("Chat color changed.", color));
        }

        player.getOpenInventory().close();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.UI, 1, 1);
    }
}
