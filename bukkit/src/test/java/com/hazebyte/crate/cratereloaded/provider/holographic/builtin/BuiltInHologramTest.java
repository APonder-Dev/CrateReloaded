package com.hazebyte.crate.cratereloaded.provider.holographic.builtin;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.provider.HologramProviderSelector;
import com.hazebyte.crate.cratereloaded.provider.holographic.HologramProvider;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Built-in holograms: one unsaved text display per crate, spawned again when it goes missing. */
class BuiltInHologramTest extends BukkitTest {

    private World world;
    private BuiltInHologramProvider provider;

    @BeforeEach
    void setUpProvider() {
        world = server.addSimpleWorld("holograms");
        world.getChunkAt(0, 0).load();
        provider = new BuiltInHologramProvider(plugin);
    }

    @AfterEach
    void removeHolograms() {
        provider.removeAll();
    }

    private List<TextDisplay> displays() {
        return world.getEntitiesByClass(TextDisplay.class).stream()
                .filter(TextDisplay::isValid)
                .collect(Collectors.toList());
    }

    private BuiltInHologram create(String... lines) {
        BuiltInHologram hologram =
                provider.createHologram(new Location(world, 5.5, 70, 5.5)).orElseThrow(AssertionError::new);
        for (String line : lines) {
            hologram.addTextLine(line);
        }
        return hologram;
    }

    @Test
    void selector_offersBuiltIn_withoutAPlugin() throws Exception {
        Assertions.assertTrue(HologramProviderSelector.isBuiltInSupported());
        HologramProvider<?> chosen = new HologramProviderSelector(plugin).getProvider("builtin");
        Assertions.assertTrue(chosen instanceof BuiltInHologramProvider);
        Assertions.assertEquals("BuiltIn", chosen.getName());
    }

    @Test
    void oneUnsavedTextDisplay_showsEveryLine() {
        create("&6Food Crate", "&7Right click to open");

        List<TextDisplay> displays = displays();
        Assertions.assertEquals(1, displays.size());
        TextDisplay display = displays.get(0);
        Assertions.assertFalse(display.isPersistent(), "never saved with the world");
        Assertions.assertEquals(Display.Billboard.CENTER, display.getBillboard());
        Assertions.assertEquals("§6Food Crate\n§7Right click to open", display.getText());
    }

    @Test
    void entityStandsBelowTheLastLine() {
        BuiltInHologram hologram = create("one", "two");

        TextDisplay display = displays().get(0);
        Assertions.assertEquals(
                70 - 2 * BuiltInHologram.LINE_HEIGHT, display.getLocation().getY(), 1.0E-9);
        Assertions.assertEquals(5.5, display.getLocation().getX(), 1.0E-9);
        Assertions.assertEquals(70, hologram.getY(), 1.0E-9);
        Assertions.assertEquals(2 * BuiltInHologram.LINE_HEIGHT, hologram.getHeight(), 1.0E-9);
    }

    @Test
    void lineChanges_updateTheEntity() {
        BuiltInHologram hologram = create("a", "b");
        TextDisplay display = displays().get(0);

        // Same number of lines: the same entity gets the new text.
        hologram.setTextLine(1, "&cB");
        Assertions.assertEquals("a\n§cB", display.getText());
        Assertions.assertSame(display, displays().get(0));

        // More lines: the entity is replaced lower down (no teleport, which Folia refuses).
        hologram.insertTextLine(0, "top");
        hologram.addItemLine(new ItemStack(Material.DIAMOND_SWORD));
        Assertions.assertEquals(1, displays().size());
        TextDisplay moved = displays().get(0);
        Assertions.assertEquals("top\na\n§cB\ndiamond sword", moved.getText());
        Assertions.assertEquals(
                70 - 4 * BuiltInHologram.LINE_HEIGHT, moved.getLocation().getY(), 1.0E-9);

        hologram.removeLine(0);
        hologram.clearLines();
        Assertions.assertEquals(1, displays().size());
        Assertions.assertEquals("", displays().get(0).getText());
        Assertions.assertEquals(70, displays().get(0).getLocation().getY(), 1.0E-9);
    }

    @Test
    void missingEntity_isSpawnedAgain() {
        BuiltInHologram hologram = create("Crate");
        displays().get(0).remove();
        Assertions.assertTrue(hologram.needsSpawn());

        provider.respawnMissing();

        Assertions.assertEquals(1, displays().size());
        Assertions.assertEquals("Crate", displays().get(0).getText());
        Assertions.assertFalse(hologram.needsSpawn());
    }

    @Test
    void unloadedChunk_waitsUntilItLoads() {
        BuiltInHologram hologram =
                provider.createHologram(new Location(world, 1000.5, 70, 1000.5)).orElseThrow(AssertionError::new);
        hologram.addTextLine("Far away");
        Assertions.assertTrue(displays().isEmpty());

        world.getChunkAt(1000 >> 4, 1000 >> 4).load();
        provider.respawnMissing();

        Assertions.assertEquals(1, displays().size());
        Assertions.assertEquals("Far away", displays().get(0).getText());
    }

    @Test
    void delete_andRemoveAll_removeTheEntities() {
        BuiltInHologram first = create("first");
        create("second");
        Assertions.assertEquals(2, displays().size());

        first.delete();
        Assertions.assertTrue(first.isDeleted());
        Assertions.assertEquals(1, displays().size());

        provider.removeAll();
        Assertions.assertTrue(displays().isEmpty());
        Assertions.assertTrue(provider.getHolograms().get().isEmpty());
        provider.respawnMissing();
        Assertions.assertTrue(displays().isEmpty(), "deleted holograms are not spawned again");
    }

    @Test
    void removeAll_whileThePluginIsDisabled_stillRemovesTheEntities() {
        // Its own plugin: the other tests share CrateReloaded's.
        org.bukkit.plugin.java.JavaPlugin owner =
                org.mockbukkit.mockbukkit.MockBukkit.createMockPlugin("HologramOwner");
        BuiltInHologramProvider owned = new BuiltInHologramProvider(owner);
        owned.createHologram(new Location(world, 5.5, 70, 5.5));
        Assertions.assertEquals(1, displays().size());

        server.getPluginManager().disablePlugin(owner);
        Assertions.assertFalse(owner.isEnabled());
        owned.removeAll();

        Assertions.assertTrue(displays().isEmpty(), "outside Folia nothing may stay behind after a plugin disable");
    }

    @Test
    void hologramsNearALocation_areFound() {
        create("here");
        Assertions.assertEquals(
                1,
                provider.getHolograms(new Location(world, 5.5, 70.2, 5.5)).get().size());
        Assertions.assertEquals(
                0,
                provider.getHolograms(new Location(world, 9.5, 70, 5.5)).get().size());
    }

    @Test
    void animatedLines_changeColour() {
        String raw = "<rainbow>Showcase Crate</rainbow>";
        BuiltInHologram hologram = create(com.hazebyte.crate.cratereloaded.compat.MiniMessageText.apply(raw));
        TextDisplay display = displays().get(0);
        // Every tick is compared: a rainbow repeats every 10 steps and the step counter is shared with other tests, so
        // the last tick alone can show the starting colours again.
        java.util.Set<String> seen = new java.util.HashSet<>();

        com.hazebyte.crate.cratereloaded.provider.holographic.HologramColorAnimator.track(
                hologram, null, java.util.Collections.singletonList(raw));
        com.hazebyte.crate.cratereloaded.provider.holographic.HologramColorAnimator.start(plugin, 1);
        try {
            for (int i = 0; i < 5; i++) {
                server.getScheduler().performOneTick();
                seen.add(display.getText());
            }
        } finally {
            com.hazebyte.crate.cratereloaded.provider.holographic.HologramColorAnimator.stop();
        }
        Assertions.assertTrue(seen.size() > 1, "the colours never changed: " + seen);
    }

    @Test
    void readingHologramText_keepsTheLinesAsWritten() {
        com.hazebyte.crate.cratereloaded.model.CrateImpl crate = new com.hazebyte.crate.cratereloaded.model.CrateImpl(
                "Showcase", com.hazebyte.crate.api.crate.CrateType.KEY);
        crate.setHolographicText(
                new java.util.ArrayList<>(java.util.Arrays.asList("<rainbow>Showcase</rainbow>", "&aKey")));

        crate.getHolographicText();

        Assertions.assertEquals(
                java.util.Arrays.asList("<rainbow>Showcase</rainbow>", "&aKey"), crate.getRawHolographicText());
    }
}
