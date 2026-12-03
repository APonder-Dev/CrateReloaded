package com.hazebyte.crate.cratereloaded.model;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.serialization.RewardSerialization;
import java.util.Collections;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #378 / #613: {@code require-permission:(node)} rewards are only won by players with the permission. */
class RequirePermissionTagTest extends BukkitTest {

    @Test
    void onlyPlayersWithThePermissionMayWin() {
        RewardImpl reward = new RewardImpl("cmd:(say hi), require-permission:(vip.reward)");
        Assertions.assertEquals(Collections.singletonList("vip.reward"), reward.getRequiredPermissions());

        PlayerMock player = server.addPlayer();
        Assertions.assertTrue(reward.hasPermission(player), "excluded without the permission");
        player.addAttachment(plugin, "vip.reward", true);
        Assertions.assertFalse(reward.hasPermission(player), "allowed with it");
    }

    @Test
    void combinedWithPermission_bothApply() {
        RewardImpl reward =
                new RewardImpl("cmd:(say hi), require-permission:(vip.reward), permission:(vip.reward.claimed)");
        PlayerMock player = server.addPlayer();
        player.addAttachment(plugin, "vip.reward", true);
        Assertions.assertFalse(reward.hasPermission(player));
        player.addAttachment(plugin, "vip.reward.claimed", true);
        Assertions.assertTrue(reward.hasPermission(player), "permission: still excludes");
    }

    @Test
    void survivesMappingAndSerialization() {
        RewardImpl reward = new RewardImpl("cmd:(say hi), require-permission:(vip.reward)");

        RewardV2 v2 = CorePlugin.REWARD_MAPPER.fromImplementation(reward);
        Assertions.assertEquals(Collections.singletonList("vip.reward"), v2.getInclusivePermissions());
        Assertions.assertEquals(
                Collections.singletonList("vip.reward"),
                CorePlugin.REWARD_MAPPER.toImplementation(v2).getRequiredPermissions());

        String line = RewardSerialization.serializeToString(reward);
        Assertions.assertTrue(line.contains("require-permission:(vip.reward)"), line);
        Assertions.assertEquals(Collections.singletonList("vip.reward"), new RewardImpl(line).getRequiredPermissions());
    }
}
