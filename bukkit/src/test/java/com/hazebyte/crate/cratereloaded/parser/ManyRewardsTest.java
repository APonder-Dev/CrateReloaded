package com.hazebyte.crate.cratereloaded.parser;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.model.Config;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.CrateV2;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** A crate with more rewards than one menu holds loads, and its preview pages them (GitHub #2). */
class ManyRewardsTest extends BukkitTest {

    private static final int REWARDS = 70;

    @TempDir
    File folder;

    private CrateV2 parse(int rows) throws Exception {
        StringBuilder yaml = new StringBuilder("Big:\n"
                + "  type: KEY\n"
                + "  item: 'TRIPWIRE_HOOK 1 name:&aBig_Key'\n"
                + "  preview:\n"
                + "    enabled: true\n"
                + "    rows: " + rows + "\n"
                + "  reward:\n"
                + "    rewards:\n");
        for (int i = 1; i <= REWARDS; i++) {
            yaml.append("      - 'chance:(1), cmd:(say hi), display:(PAPER 1 name:&fReward_")
                    .append(i)
                    .append(")'\n");
        }
        File file = new File(folder, "crate.yml");
        Files.write(file.toPath(), yaml.toString().getBytes(StandardCharsets.UTF_8));
        return CorePlugin.getJavaPluginComponent().getYamlCrateV2Parser().parseCrate("Big", new Config(plugin, file));
    }

    private static List<String> rewardNames(Inventory inventory) {
        List<String> names = new ArrayList<>();
        for (ItemStack item : inventory.getContents()) {
            if (item != null
                    && item.getType() == Material.PAPER
                    && item.getItemMeta().hasDisplayName()) {
                names.add(item.getItemMeta().getDisplayName().replaceAll("§.", ""));
            }
        }
        return names;
    }

    @Test
    void moreRewardsThanOneMenu_loadsAndPages() throws Exception {
        CrateV2 v2 = parse(1);
        Assertions.assertNotNull(v2, "a crate with " + REWARDS + " rewards loads");
        CrateImpl crate = CorePlugin.CRATE_MAPPER.toImplementation(v2);
        Assertions.assertEquals(REWARDS, crate.getRewards().size());

        PlayerMock player = server.addPlayer();
        plugin.getCrateRegistrar().preview(crate, player);
        InventoryView view = player.getOpenInventory();
        Inventory first = view.getTopInventory();
        Assertions.assertEquals(54, first.getSize());
        List<String> firstPage = rewardNames(first);
        Assertions.assertEquals(45, firstPage.size(), "five rows of rewards, the bottom row is buttons");
        Assertions.assertEquals("Reward 1", firstPage.get(0));

        int next = first.getSize() - 4;
        Assertions.assertNotNull(first.getItem(next), "next page button");
        player.simulateInventoryClick(view, ClickType.LEFT, next);
        server.getScheduler().performTicks(5); // PageButton opens the page 3 ticks later

        List<String> secondPage = rewardNames(player.getOpenInventory().getTopInventory());
        Assertions.assertEquals(REWARDS - 45, secondPage.size(), "the rest are on the second page");
        Assertions.assertEquals("Reward 46", secondPage.get(0));
        Assertions.assertEquals("Reward " + REWARDS, secondPage.get(secondPage.size() - 1));
    }

    @Test
    void tooManyPreviewRows_isStillRejected() throws Exception {
        Assertions.assertNull(parse(7), "an inventory has at most 6 rows");
    }
}
