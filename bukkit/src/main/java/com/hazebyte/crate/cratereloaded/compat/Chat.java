package com.hazebyte.crate.cratereloaded.compat;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Sends chat components on every version. {@code CommandSender#spigot()} only exists from 1.12, but players have had
 * {@code Player#spigot()} since 1.8; the console gets the plain text.
 */
public final class Chat {

    private Chat() {}

    public static void send(CommandSender sender, BaseComponent... message) {
        if (sender instanceof Player) {
            ((Player) sender).spigot().sendMessage(message);
        } else {
            sender.sendMessage(TextComponent.toLegacyText(message));
        }
    }
}
