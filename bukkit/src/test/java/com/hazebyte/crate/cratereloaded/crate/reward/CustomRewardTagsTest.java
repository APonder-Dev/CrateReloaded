package com.hazebyte.crate.cratereloaded.crate.reward;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.reward.RewardTags;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import com.hazebyte.crate.cratereloaded.model.RewardV2;
import com.hazebyte.crate.cratereloaded.serialization.RewardSerialization;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #565: reward tags registered by other plugins through {@link RewardTags}. */
class CustomRewardTagsTest extends BukkitTest {

    @AfterEach
    void unregister() {
        RewardTags.unregisterAll(plugin);
    }

    @Test
    void unknownTagsAreKept_evenBeforeRegistration() {
        RewardImpl reward = new RewardImpl("cmd:(say hi), points:(25, bonus), chance:(5)");
        Assertions.assertEquals(
                Arrays.asList("25", "bonus"), reward.getCustomTags().get("points"));
        Assertions.assertEquals(5, reward.getChance(), 0.0001, "built-in tags still parse");
        Assertions.assertEquals(1, reward.getCommands().size());

        RewardV2 v2 = CorePlugin.REWARD_MAPPER.fromImplementation(reward);
        Assertions.assertEquals(reward.getCustomTags(), v2.getCustomTags());

        String line = RewardSerialization.serializeToString(reward);
        Assertions.assertEquals(
                reward.getCustomTags(), new RewardImpl(line).getCustomTags(), "kept in claims: " + line);
    }

    @Test
    void handlerRunsWhenTheRewardIsWon() {
        List<String> seen = new ArrayList<>();
        RewardTags.register(plugin, "Points", (player, reward, values) -> seen.add(player.getName() + values));
        PlayerMock player = server.addPlayer();

        RewardImpl reward = new RewardImpl("cmd:(say hi), points:(25)");
        CorePlugin.getJavaPluginComponent().getOpenCrateComponent().executeReward(player, reward);

        Assertions.assertEquals(Arrays.asList(player.getName() + "[25]"), seen);
    }

    @Test
    void builtInAndInvalidNames_areRefused() {
        Assertions.assertThrows(
                IllegalArgumentException.class, () -> RewardTags.register(plugin, "cmd", (p, r, v) -> {}));
        Assertions.assertThrows(
                IllegalArgumentException.class, () -> RewardTags.register(plugin, "two words", (p, r, v) -> {}));
    }

    @Test
    void aFailingHandler_doesNotBreakTheReward() {
        RewardTags.register(plugin, "boom", (player, reward, values) -> {
            throw new IllegalStateException("expected in this test");
        });
        PlayerMock player = server.addPlayer();
        Assertions.assertDoesNotThrow(() -> CorePlugin.getJavaPluginComponent()
                .getOpenCrateComponent()
                .executeReward(player, new RewardImpl("cmd:(say hi), boom:(1)")));
    }
}
