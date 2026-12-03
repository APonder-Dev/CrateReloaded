package com.hazebyte.crate.cratereloaded.util.format;

import com.google.common.base.Strings;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlayerFormat extends Format {

    public PlayerFormat(@NotNull String message) {
        super(message);
    }

    @Override
    public String format(Object object) {
        if (object instanceof Player) {
            message = format((Player) object);
        }
        if (object instanceof OfflinePlayer) {
            message = format((OfflinePlayer) object);
        }
        return message;
    }

    public String format(@NotNull Player player) {
        String name = !Strings.isNullOrEmpty(player.getName())
                ? player.getName()
                : player.getUniqueId().toString();
        message = message.replace("{player}", name)
                .replace("{player-name}", player.getDisplayName())
                .replace("{player-uuid}", player.getUniqueId().toString());
        if (message.contains("{money}")) { // asks the economy plugin, so only when used
            double balance = CorePlugin.getPlugin()
                    .getEconomyProvider()
                    .getBalance(player)
                    .balance();
            message = message.replace("{money}", Double.toString(balance));
        }
        message = placeholderApi(player, message);
        return message;
    }

    public String format(@NotNull OfflinePlayer offlinePlayer) {
        message = message.replace("{player}", offlinePlayer.getName());
        message = placeholderApi(offlinePlayer, message);
        return message;
    }

    /**
     * PlaceholderAPI placeholders ({@code %vault_eco_balance%}) in any crate text filled in for a player: reward
     * commands, items and messages, preview items and buttons (#500).
     */
    static String placeholderApi(OfflinePlayer player, String text) {
        if (text == null || text.indexOf('%') < 0 || !Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return text;
        }
        try {
            return PlaceholderAPI.setPlaceholders(player, text);
        } catch (RuntimeException | LinkageError e) {
            return text; // an expansion failing must not break the crate
        }
    }
}
