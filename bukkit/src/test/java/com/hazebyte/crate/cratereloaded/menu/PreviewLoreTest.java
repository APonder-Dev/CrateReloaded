package com.hazebyte.crate.cratereloaded.menu;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #571: {@code preview.lore} is added to every reward's lore in the preview, and only there. */
class PreviewLoreTest extends BukkitTest {

    private final CrateImpl crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");

    @AfterEach
    void reset() {
        crate.setPreviewLore(null);
    }

    private List<ItemStack> previewItems(PlayerMock player) {
        plugin.getCrateRegistrar().preview(crate, player);
        List<ItemStack> items = Arrays.stream(
                        player.getOpenInventory().getTopInventory().getContents())
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        player.closeInventory();
        return items;
    }

    private static boolean hasLine(ItemStack item, String line) {
        return item.hasItemMeta()
                && item.getItemMeta().hasLore()
                && item.getItemMeta().getLore().stream()
                        .map(ChatColor::stripColor)
                        .anyMatch(line::equals);
    }

    @Test
    void addedToEachRewardInThePreviewOnly() {
        crate.setPreviewLore(Collections.singletonList("&7Get keys by voting!"));
        PlayerMock player = server.addPlayer();

        long withLine = previewItems(player).stream()
                .filter(item -> hasLine(item, "Get keys by voting!"))
                .count();
        Assertions.assertEquals(
                crate.getRewards().size() + crate.getConstantRewards().size(), withLine);

        for (Reward reward : crate.getRewards()) {
            Assertions.assertFalse(hasLine(reward.getDisplayItem(), "Get keys by voting!"), "the reward is unchanged");
        }
    }
}
