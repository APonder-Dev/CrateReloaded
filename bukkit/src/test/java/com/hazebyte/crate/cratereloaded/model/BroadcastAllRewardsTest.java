package com.hazebyte.crate.cratereloaded.model;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.reward.Reward;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #485: {@code {item}} in a crate's {@code message.broadcast} names every reward of the opening. */
class BroadcastAllRewardsTest extends BukkitTest {

    private final CrateImpl crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");
    private final List<String> broadcast = crate.getBroadcastMessage();

    @AfterEach
    void restore() {
        crate.setBroadcastMessage(broadcast);
    }

    @Test
    void itemListsEveryReward() {
        crate.setBroadcastMessage(Collections.singletonList("{player} won {item}"));
        List<Reward> rewards = Arrays.asList(
                new RewardImpl("item:(DIAMOND 1 name:&bGem), chance:(1)"),
                new RewardImpl("item:(GOLD_INGOT 1 name:&6Gold), chance:(1)"),
                new RewardImpl("item:(EMERALD 1 name:&aEmerald), chance:(1)"));
        PlayerMock winner = server.addPlayer();
        PlayerMock other = server.addPlayer();

        crate.runMessage(winner, rewards);

        String seen = ChatColor.stripColor(other.nextMessage());
        Assertions.assertEquals(winner.getName() + " won Gem, Gold, Emerald", seen);
    }
}
