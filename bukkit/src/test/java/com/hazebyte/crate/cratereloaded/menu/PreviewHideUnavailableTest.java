package com.hazebyte.crate.cratereloaded.menu;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import java.util.Arrays;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #613: {@code preview.hide-unavailable} leaves rewards the viewer can't win out of the preview. */
class PreviewHideUnavailableTest extends BukkitTest {

    private CrateImpl crate;
    private RewardImpl vipReward;

    @BeforeEach
    void addVipReward() {
        crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");
        vipReward = new RewardImpl("item:(DRAGON_EGG 1 name:&dVip_Egg), display:(DRAGON_EGG 1 name:&dVip_Egg),"
                + " require-permission:(vip.egg), chance:(1)");
        crate.addReward(vipReward);
    }

    @AfterEach
    void removeVipReward() {
        crate.removeReward(vipReward);
        crate.setPreviewHideUnavailable(false);
    }

    private boolean previewShowsTheEgg(PlayerMock player) {
        plugin.getCrateRegistrar().preview(crate, player);
        Inventory top = player.getOpenInventory().getTopInventory();
        boolean found = Arrays.stream(top.getContents())
                .anyMatch(item -> item != null && item.getType() == org.bukkit.Material.DRAGON_EGG);
        player.closeInventory();
        return found;
    }

    @Test
    void off_everyRewardIsShown() {
        Assertions.assertTrue(previewShowsTheEgg(server.addPlayer()));
    }

    @Test
    void on_onlyWinnableRewardsAreShown() {
        crate.setPreviewHideUnavailable(true);
        PlayerMock player = server.addPlayer();
        Assertions.assertFalse(previewShowsTheEgg(player));

        player.addAttachment(plugin, "vip.egg", true);
        Assertions.assertTrue(previewShowsTheEgg(player));
    }
}
