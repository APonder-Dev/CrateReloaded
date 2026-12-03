package com.hazebyte.crate.cratereloaded.cmd;

import com.hazebyte.crate.BukkitTest;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** {@code /crate remove} without a crate name (#479) and the {@code /crate unset} alias (#501). */
class RemoveBlockCommandTest extends BukkitTest {

    private PlayerMock player;
    private Location block;
    private String target;

    @BeforeEach
    void setUpBlock() {
        player = server.addPlayer();
        player.setOp(true);
        block = player.getLocation().clone().add(3, 0, 0);
        block.getBlock().setType(Material.CHEST);
        target = String.format(
                "%s:%d,%d,%d", block.getWorld().getName(), block.getBlockX(), block.getBlockY(), block.getBlockZ());
        List<com.hazebyte.crate.api.crate.Crate> left =
                plugin.getBlockCrateRegistrar().getCrates(block);
        if (left != null) {
            new java.util.ArrayList<>(left)
                    .forEach(c -> plugin.getBlockCrateRegistrar().removeCrate(block, c));
        }
    }

    private String messages() {
        StringBuilder all = new StringBuilder();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            all.append(message).append(" | ");
        }
        return all.toString();
    }

    private List<?> cratesOnBlock() {
        List<?> crates = plugin.getBlockCrateRegistrar().getCrates(block);
        return crates == null ? java.util.Collections.emptyList() : crates;
    }

    @Test
    void remove_withoutName_removesTheOnlyCrate() {
        player.performCommand("crate set FoodKey " + target);
        messages();

        player.performCommand("crate remove " + target);

        Assertions.assertTrue(messages().contains("core.successful_block_remove"));
        Assertions.assertTrue(cratesOnBlock().isEmpty());
    }

    @Test
    void remove_withoutName_listsSeveralCratesAndRemovesNone() {
        player.performCommand("crate set FoodKey " + target);
        player.performCommand("crate set FoodKeyT2 " + target);
        messages();

        player.performCommand("crate remove " + target);
        String messages = messages();

        Assertions.assertTrue(messages.contains("core.block_choose_crate"), messages);
        Assertions.assertTrue(messages.contains("[FoodKey]") && messages.contains("[FoodKeyT2]"), messages);
        Assertions.assertEquals(2, cratesOnBlock().size());
    }

    @Test
    void remove_withoutName_onAnEmptyBlock_saysSo() {
        player.performCommand("crate remove " + target);
        Assertions.assertTrue(messages().contains("core.invalid_block_location"));
    }

    @Test
    void remove_unknownName_saysSo() {
        player.performCommand("crate remove NoSuchCrate " + target);
        Assertions.assertTrue(messages().contains("core.invalid_crate_name"));
    }

    @Test
    void unset_isRemove() {
        player.performCommand("crate set FoodKey " + target);
        messages();

        player.performCommand("crate unset FoodKey " + target);

        Assertions.assertTrue(messages().contains("core.successful_block_remove"));
        Assertions.assertTrue(cratesOnBlock().isEmpty());
    }
}
