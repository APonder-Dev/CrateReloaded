package com.hazebyte.crate.cratereloaded.menu;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.PreviewButton;
import com.hazebyte.crate.cratereloaded.util.CrateMessages;
import java.util.Arrays;
import java.util.Collections;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #528: {@code preview.buttons} in the preview's bottom row run their commands when clicked. */
class PreviewButtonsTest extends BukkitTest {

    private final CrateImpl crate = (CrateImpl) plugin.getCrateRegistrar().getCrate("FoodKey");

    @AfterEach
    void reset() {
        crate.setPreviewButtons(null);
        CrateMessages.reload();
    }

    @Test
    void buttonIsShownAndRunsItsCommands() {
        crate.setPreviewButtons(Collections.singletonList(PreviewButton.builder()
                .slot(0)
                .item(new ItemStack(Material.BOOK))
                .commands(Arrays.asList("message: &eVote for keys!", "player: crate toggle off"))
                .close(true)
                .build()));
        PlayerMock player = server.addPlayer();

        plugin.getCrateRegistrar().preview(crate, player);
        InventoryView view = player.getOpenInventory();
        Inventory top = view.getTopInventory();
        int slot = top.getSize() - 9;
        Assertions.assertEquals(Material.BOOK, top.getItem(slot).getType(), "first slot of the bottom row");

        player.simulateInventoryClick(view, ClickType.LEFT, slot);
        server.getScheduler().performTicks(2);

        String first = player.nextMessage();
        Assertions.assertTrue(first != null && first.contains("Vote for keys!"), first);
        Assertions.assertTrue(CrateMessages.isHidden(player.getUniqueId()), "player: command ran");
        Assertions.assertNotEquals(top, player.getOpenInventory().getTopInventory(), "close: true");
    }
}
