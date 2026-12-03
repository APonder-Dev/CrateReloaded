package com.hazebyte.crate.cratereloaded.util;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.component.impl.FilePluginSettingComponentImpl;
import java.lang.reflect.Field;
import org.bukkit.configuration.file.FileConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * #572 {@code /crate toggle}, #518 {@code message-cooldown} and #464 {@code give-console-output}.
 */
class CrateMessagesTest extends BukkitTest {

    private static FileConfiguration config() throws Exception {
        FilePluginSettingComponentImpl settings = plugin.getSettings();
        Field field = FilePluginSettingComponentImpl.class.getDeclaredField("fileConfig");
        field.setAccessible(true);
        return (FileConfiguration) field.get(settings);
    }

    @AfterEach
    void resetSettings() throws Exception {
        config().set("message-cooldown", null);
        config().set("give-console-output", null);
        plugin.getSettings().clearCache();
        CrateMessages.reload();
    }

    private static int count(PlayerMock player) {
        int n = 0;
        while (player.nextMessage() != null) {
            n++;
        }
        return n;
    }

    @Test
    void toggle_hidesBroadcastsAndIsSaved() {
        PlayerMock player = server.addPlayer();
        PlayerMock other = server.addPlayer();

        player.performCommand("crate toggle");
        Assertions.assertTrue(player.nextMessage().contains("core.broadcasts_off"));

        CrateMessages.broadcast("won a prize");
        Assertions.assertEquals(0, count(player));
        Assertions.assertEquals(1, count(other));

        CrateMessages.reload(); // read back from broadcast-toggles.yml
        Assertions.assertTrue(CrateMessages.isHidden(player.getUniqueId()));

        player.performCommand("crate toggle on");
        Assertions.assertTrue(player.nextMessage().contains("core.broadcasts_on"));
        CrateMessages.broadcast("won a prize");
        Assertions.assertEquals(1, count(player));
    }

    @Test
    void messageCooldown_limitsRepeats() throws Exception {
        PlayerMock player = server.addPlayer();
        CrateMessages.tellLimited(player, "core.invalid_crate", "no key");
        CrateMessages.tellLimited(player, "core.invalid_crate", "no key");
        Assertions.assertEquals(2, count(player), "0 (default) sends every time");

        config().set("message-cooldown", 30);
        plugin.getSettings().clearCache();
        CrateMessages.tellLimited(player, "core.invalid_crate", "no key");
        CrateMessages.tellLimited(player, "core.invalid_crate", "no key");
        CrateMessages.tellLimited(player, "core.inventory_insufficient_space", "full");
        Assertions.assertEquals(2, count(player), "one per message key while the cooldown runs");
    }

    @Test
    void giveConsoleOutput_none_keepsTheConsoleQuiet() throws Exception {
        PlayerMock player = server.addPlayer();
        ConsoleCommandSenderMock console = (ConsoleCommandSenderMock) server.getConsoleSender();
        while (console.nextMessage() != null) {}

        server.dispatchCommand(console, "crate give to " + player.getName() + " FoodKey 1");
        Assertions.assertNotNull(console.nextMessage(), "all (default) reports the give");
        while (console.nextMessage() != null) {}

        config().set("give-console-output", "none");
        plugin.getSettings().clearCache();
        server.dispatchCommand(console, "crate give to " + player.getName() + " FoodKey 1");
        Assertions.assertNull(console.nextMessage());
    }
}
