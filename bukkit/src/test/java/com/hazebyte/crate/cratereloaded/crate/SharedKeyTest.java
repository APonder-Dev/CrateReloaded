package com.hazebyte.crate.cratereloaded.crate;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #538: one key item shared by several crates opens the one set on the clicked block. */
class SharedKeyTest extends BukkitTest {

    private CrateImpl food;
    private CrateImpl tier2;
    private ItemStack tier2Item;

    @BeforeEach
    void shareTheKey() {
        food = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");
        tier2 = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKeyT2");
        tier2Item = tier2.getItem();
        tier2.setItem(food.getItem());
    }

    @AfterEach
    void restore() {
        tier2.setItem(tier2Item);
    }

    @Test
    void getCrate_prefersTheCrateThatFits() {
        ItemStack key = food.getItem();
        Crate any = plugin.getCrateRegistrar().getCrate(key);
        Crate other = any == food ? tier2 : food;

        Assertions.assertSame(other, plugin.getCrateRegistrar().getCrate(key, c -> c == other));
        Assertions.assertSame(any, plugin.getCrateRegistrar().getCrate(key, c -> false), "falls back");
        Assertions.assertNull(plugin.getCrateRegistrar().getCrate(new ItemStack(Material.DIRT), c -> true));
    }

    @Test
    void rightClickingEitherBlock_opensItsCrate() {
        PlayerMock player = server.addPlayer();
        Location block = player.getLocation().clone().add(4, 0, 0);
        block.getBlock().setType(Material.CHEST);
        ItemStack key = food.getItem();
        Crate any = plugin.getCrateRegistrar().getCrate(key);
        Crate other = any == food ? tier2 : food;
        plugin.getBlockCrateRegistrar().setCrate(block, other);
        try {
            Assertions.assertSame(
                    other,
                    plugin.getCrateRegistrar()
                            .getCrate(key, c -> plugin.getBlockCrateRegistrar().hasCrate(block, c)));
        } finally {
            plugin.getBlockCrateRegistrar().removeCrate(block, other);
        }
    }
}
