package com.hazebyte.crate.cratereloaded.cmd;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import java.io.File;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #587: {@code /crate open} for an offline player, and {@code /crate simulate}. */
class OpenAndSimulateCommandTest extends BukkitTest {

    @Test
    void open_offlinePlayer_getsTheRewardsAsAClaim() {
        PlayerMock player = addPlayerAndSettleClaims();
        int before = plugin.getClaimRegistrar().getClaims(player).join().size();
        player.disconnect();

        ConsoleCommandSenderMock console = (ConsoleCommandSenderMock) server.getConsoleSender();
        while (console.nextMessage() != null) {}
        server.dispatchCommand(console, "crate open " + player.getName() + " FoodKey");

        String message = console.nextMessage();
        Assertions.assertTrue(message != null && message.contains("core.open_offline"), message);
        Assertions.assertEquals(
                before + 1, plugin.getClaimRegistrar().getClaims(player).join().size(), "one claim with the rewards");
    }

    @Test
    void simulation_countsEveryReward() {
        Crate crate = plugin.getCrateRegistrar().getCrate("FoodKey");
        CrateSimulation simulation = CrateSimulation.run(plugin.getCrateRegistrar(), crate, null, 200);

        int sum = simulation.getCounts().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        Assertions.assertEquals(simulation.getRewardsTotal(), sum);
        Assertions.assertTrue(simulation.getRewardsTotal() >= 200, "at least one reward per opening");
        Assertions.assertFalse(simulation.summary().isEmpty());

        File csv = simulation.writeCsv(new File(plugin.getDataFolder(), "simulations"));
        Assertions.assertNotNull(csv);
        Assertions.assertTrue(csv.length() > 0);
        for (Map.Entry<String, Integer> entry : simulation.getCounts().entrySet()) {
            Assertions.assertTrue(entry.getValue() > 0, entry.getKey());
        }
    }

    @Test
    void simulateCommand_reportsToTheSender() {
        ConsoleCommandSenderMock console = (ConsoleCommandSenderMock) server.getConsoleSender();
        while (console.nextMessage() != null) {}
        server.dispatchCommand(console, "crate simulate FoodKey 50");
        String first = console.nextMessage();
        Assertions.assertTrue(first != null && first.contains("50 openings"), first);
    }
}
