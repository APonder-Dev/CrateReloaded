package com.hazebyte.crate.cratereloaded.menu.buttons;

import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.menu.Button;
import com.hazebyte.crate.cratereloaded.menu.ItemClickEvent;
import com.hazebyte.crate.cratereloaded.model.PreviewButton;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Runs a crate's {@code preview.buttons} entry when clicked (#528). */
public class PreviewCommandButton extends Button {

    private final PreviewButton button;

    public PreviewCommandButton(PreviewButton button) {
        super(button.getItem());
        this.button = button;
    }

    @Override
    public void onItemClick(ItemClickEvent event) {
        Player player = event.getPlayer();
        for (String line : button.getCommands()) {
            run(player, line);
        }
        if (button.isClose()) {
            event.setWillClose(true);
        }
    }

    static void run(Player player, String line) {
        if (line == null || line.trim().isEmpty()) {
            return;
        }
        String text = line.trim();
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("message:")) {
            Messenger.tell(player, CustomFormat.format(text.substring(8).trim(), player));
        } else if (lower.startsWith("console:")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command(text.substring(8), player));
        } else {
            String command = lower.startsWith("player:") ? text.substring(7) : text;
            player.performCommand(command(command, player));
        }
    }

    private static String command(String command, Player player) {
        String formatted = command.trim().replace("{player}", player.getName());
        return formatted.startsWith("/") ? formatted.substring(1) : formatted;
    }
}
