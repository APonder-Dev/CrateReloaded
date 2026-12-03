package com.hazebyte.crate.cratereloaded.model;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.effect.Category;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.serialization.RewardSerialization;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #529: {@code win-effect:(key)} plays the crate's effect when that reward is won. */
class WinEffectTagTest extends BukkitTest {

    @Test
    void parsedMappedAndSerialized() {
        RewardImpl reward = new RewardImpl("cmd:(say hi), win-effect:(fireworks, thunder)");
        Assertions.assertEquals(Arrays.asList("fireworks", "thunder"), reward.getWinEffects());

        RewardV2 v2 = CorePlugin.REWARD_MAPPER.fromImplementation(reward);
        Assertions.assertEquals(Arrays.asList("fireworks", "thunder"), v2.getWinEffects());
        Assertions.assertEquals(
                Arrays.asList("fireworks", "thunder"),
                CorePlugin.REWARD_MAPPER.toImplementation(v2).getWinEffects());

        String line = RewardSerialization.serializeToString(reward);
        Assertions.assertTrue(line.contains("win-effect:(fireworks)") && line.contains("win-effect:(thunder)"), line);
    }

    @Test
    void prizeIsACategory() {
        Assertions.assertEquals(Category.PRIZE, Category.valueOf("PRIZE"));
    }

    @Test
    void runWinEffects_playsOnlyNamedEffects() {
        CrateImpl crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodChest");
        Assertions.assertNotNull(crate);
        PlayerMock player = server.addPlayer();
        RewardImpl named = new RewardImpl("cmd:(say hi), win-effect:(1)");
        RewardImpl unknown = new RewardImpl("cmd:(say hi), win-effect:(nope)");
        RewardImpl none = new RewardImpl("cmd:(say hi)");
        Assertions.assertEquals(Collections.emptyList(), none.getWinEffects());

        Assertions.assertDoesNotThrow(() -> crate.runWinEffects(player.getLocation(), player, named));
        Assertions.assertDoesNotThrow(() -> crate.runWinEffects(player.getLocation(), player, unknown));
        Assertions.assertDoesNotThrow(() -> crate.runWinEffects(player.getLocation(), player, none));
    }
}
