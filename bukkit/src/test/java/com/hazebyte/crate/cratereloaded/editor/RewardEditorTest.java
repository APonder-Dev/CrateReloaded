package com.hazebyte.crate.cratereloaded.editor;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.model.Config;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #570: the in-game reward editor. */
class RewardEditorTest extends BukkitTest {

    private Crate crate;
    private Config config;
    private List<String> original;
    private PlayerMock player;

    @BeforeEach
    void openEditorSetup() {
        crate = plugin.getCrateRegistrar().getCrate("FoodKey");
        config = RewardEditor.findConfig(plugin, crate.getCrateName());
        Assertions.assertNotNull(config, "the crate's file is found");
        original = new ArrayList<>(config.getConfig().getStringList(crate.getCrateName() + RewardEditor.REWARDS_PATH));
        Assertions.assertFalse(original.isEmpty());
        player = server.addPlayer();
        player.setOp(true);
    }

    @AfterEach
    void restore() throws Exception {
        config.getConfig().set(crate.getCrateName() + RewardEditor.REWARDS_PATH, original);
        config.saveConfig();
    }

    private void click(int rawSlot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(), InventoryType.SlotType.CONTAINER, rawSlot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        Assertions.assertTrue(event.isCancelled(), "nothing moves in the editor");
    }

    @Test
    void withChance_replacesOrAdds() {
        Assertions.assertEquals("cmd:(say a), chance:(7)", RewardEditor.withChance("cmd:(say a), chance:(5)", 7));
        Assertions.assertEquals("chance:(2.5), cmd:(b)", RewardEditor.withChance("chance:( 1 ), cmd:(b)", 2.5));
        Assertions.assertEquals("cmd:(b), chance:(3)", RewardEditor.withChance("cmd:(b)", 3));
    }

    @Test
    void clicksChangeChances_removeAndAdd_thenSave() throws Exception {
        RewardEditor editor = RewardEditor.open(plugin, player, crate);
        Assertions.assertNotNull(editor);
        Assertions.assertSame(
                editor, player.getOpenInventory().getTopInventory().getHolder());
        Assertions.assertEquals(original, editor.getLines());

        double before = new RewardImpl(original.get(0)).getChance();
        click(0, ClickType.SHIFT_LEFT);
        click(0, ClickType.RIGHT);
        Assertions.assertEquals(before + 9, new RewardImpl(editor.getLines().get(0)).getChance(), 0.0001);

        click(1, ClickType.DROP);
        Assertions.assertEquals(original.size() - 1, editor.getLines().size());
        Assertions.assertEquals(original.get(2), editor.getLines().get(1), "the second reward is gone");

        int bottom = player.getOpenInventory().getTopInventory().getSize() + 27; // hotbar slot 0
        player.getOpenInventory().setItem(bottom, new ItemStack(Material.EMERALD, 3));
        Assertions.assertEquals(
                Material.EMERALD, player.getOpenInventory().getItem(bottom).getType());
        click(bottom, ClickType.LEFT);
        String added = editor.getLines().get(editor.getLines().size() - 1);
        RewardImpl reward = new RewardImpl(added);
        Assertions.assertEquals(Material.EMERALD, reward.getItems().get(0).getType(), added);
        Assertions.assertEquals(3, reward.getItems().get(0).getAmount());
        Assertions.assertEquals(1, reward.getChance(), 0.0001);
        Assertions.assertEquals(3, player.getOpenInventory().getItem(bottom).getAmount(), "the player keeps the item");

        Assertions.assertTrue(editor.save());
        YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(config.getFile());
        Assertions.assertEquals(
                editor.getLines(), onDisk.getStringList(crate.getCrateName() + RewardEditor.REWARDS_PATH));
    }

    @Test
    void itemLine_keepsNameAndLore() {
        ItemStack item = new ItemStack(Material.DIAMOND_SWORD, 1);
        com.hazebyte.crate.cratereloaded.util.item.ItemUtil.setName(item, "&bShiny, (rare) sword");
        String line = RewardEditor.itemLine(item);
        ItemStack back = new RewardImpl(line).getItems().get(0);
        Assertions.assertEquals(Material.DIAMOND_SWORD, back.getType(), line);
        Assertions.assertEquals(
                item.getItemMeta().getDisplayName(), back.getItemMeta().getDisplayName(), line);
    }

    @Test
    void closingWithoutSaving_tellsThePlayer() {
        RewardEditor.open(plugin, player, crate);
        click(0, ClickType.LEFT);
        player.closeInventory();
        boolean told = false;
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            told |= message.contains("core.editor_not_saved");
        }
        Assertions.assertTrue(told);
        Assertions.assertEquals(
                original,
                YamlConfiguration.loadConfiguration(config.getFile())
                        .getStringList(crate.getCrateName() + RewardEditor.REWARDS_PATH),
                "the file is unchanged");
    }
}
