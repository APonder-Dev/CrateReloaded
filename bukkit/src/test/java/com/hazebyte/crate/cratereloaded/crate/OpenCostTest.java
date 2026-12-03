package com.hazebyte.crate.cratereloaded.crate;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.OpenCost;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #562: {@code open-cost} takes several keys, experience levels or money per opening. */
class OpenCostTest extends BukkitTest {

    private final CrateImpl crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");

    @AfterEach
    void reset() {
        crate.setOpenCost(null);
    }

    private PlayerMock playerWithKeys(int keys) {
        PlayerMock player = server.addPlayer();
        ItemStack key = crate.getItem().clone();
        key.setAmount(keys);
        player.getInventory().setItemInMainHand(key);
        return player;
    }

    private static int keys(PlayerMock player, CrateImpl crate) {
        int n = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && crate.is(item)) {
                n += item.getAmount();
            }
        }
        return n;
    }

    private static boolean told(PlayerMock player, String key) {
        boolean found = false;
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            found |= message.contains(key);
        }
        return found;
    }

    @Test
    void severalKeys() {
        crate.setOpenCost(OpenCost.builder().keys(3).build());

        PlayerMock poor = playerWithKeys(2);
        plugin.getCrateRegistrar().open(crate, poor, poor.getLocation());
        Assertions.assertTrue(told(poor, "core.open_cost_keys"));
        Assertions.assertEquals(2, keys(poor, crate), "nothing taken");

        PlayerMock rich = playerWithKeys(5);
        plugin.getCrateRegistrar().open(crate, rich, rich.getLocation());
        Assertions.assertEquals(2, keys(rich, crate), "three keys taken");
    }

    @Test
    void experienceLevels() {
        crate.setOpenCost(OpenCost.builder().keys(1).xpLevels(5).build());

        PlayerMock player = playerWithKeys(1);
        player.setLevel(4);
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertTrue(told(player, "core.open_cost_xp"));
        Assertions.assertEquals(4, player.getLevel());
        Assertions.assertEquals(1, keys(player, crate));

        player.setLevel(7);
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertEquals(2, player.getLevel());
        Assertions.assertEquals(0, keys(player, crate));
    }

    @Test
    void money_withoutAnEconomy_isRefused() {
        crate.setOpenCost(OpenCost.builder().keys(1).money(100).build());
        PlayerMock player = playerWithKeys(1);
        plugin.getCrateRegistrar().open(crate, player, player.getLocation());
        Assertions.assertTrue(told(player, "core.open_cost_money"));
        Assertions.assertEquals(1, keys(player, crate));
    }
}
