package com.hazebyte.crate.cratereloaded.menu;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.menu.buttons.OpenCrateButton;
import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Yes button in the confirmation menu. */
class OpenCrateButtonTest extends BukkitTest {

    private Crate crate;
    private PlayerMock player;
    private OpenCrateButton yes;

    @BeforeEach
    void setUpButton() {
        crate = plugin.getCrateRegistrar().getCrate("FoodKey");
        player = server.addPlayer();
        yes = new OpenCrateButton(crate.getAcceptButton());
        yes.setAttributes(crate, player.getLocation());
    }

    private void keyOutOfHand() {
        ItemStack key = crate.getItem().clone();
        key.setAmount(2);
        player.getInventory().setHeldItemSlot(0);
        player.getInventory().setItem(0, null);
        player.getInventory().setItem(5, key);
    }

    private int keys() {
        int count = 0;
        for (ItemStack content : player.getInventory().getContents()) {
            if (content != null && crate.is(content)) {
                count += content.getAmount();
            }
        }
        return count;
    }

    private boolean toldNoKey() {
        boolean found = false;
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            found |= message.contains("core.invalid_crate");
        }
        return found;
    }

    // Clicking the crate block in creative finds a key anywhere in the inventory, so the menu opens; Yes has to find
    // it the same way or it says there is no key.
    @Test
    void creative_keyInTheInventory_opensAndTakesOneKey() {
        player.setGameMode(GameMode.CREATIVE);
        keyOutOfHand();

        yes.onItemClick(new ItemClickEvent(player));

        Assertions.assertFalse(toldNoKey());
        Assertions.assertEquals(1, keys());
    }

    @Test
    void survival_keyNotInHand_isRefused() {
        player.setGameMode(GameMode.SURVIVAL);
        keyOutOfHand();

        yes.onItemClick(new ItemClickEvent(player));

        Assertions.assertTrue(toldNoKey());
        Assertions.assertEquals(2, keys());
    }

    @Test
    void survival_keyInHand_opensAndTakesOneKey() {
        player.setGameMode(GameMode.SURVIVAL);
        ItemStack key = crate.getItem().clone();
        key.setAmount(2);
        player.getInventory().setItemInMainHand(key);

        yes.onItemClick(new ItemClickEvent(player));

        Assertions.assertFalse(toldNoKey());
        Assertions.assertEquals(1, keys());
    }
}
