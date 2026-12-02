package com.hazebyte.crate.cratereloaded.provider.holographic.hd3;

import me.filoghost.holographicdisplays.api.hologram.Hologram;
import me.filoghost.holographicdisplays.api.hologram.HologramLines;
import me.filoghost.holographicdisplays.api.hologram.VisibilitySettings;
import me.filoghost.holographicdisplays.api.hologram.VisibilitySettings.Visibility;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** The HolographicDisplays 3 wrapper maps CrateReloaded's hologram calls onto the 3.x API. */
class HD3HologramTest {

    private Hologram hologram;
    private HologramLines lines;
    private VisibilitySettings visibility;
    private HD3Hologram wrapper;

    @BeforeEach
    void mocks() {
        hologram = Mockito.mock(Hologram.class);
        lines = Mockito.mock(HologramLines.class);
        visibility = Mockito.mock(VisibilitySettings.class);
        Mockito.when(hologram.getLines()).thenReturn(lines);
        Mockito.when(hologram.getVisibilitySettings()).thenReturn(visibility);
        wrapper = new HD3Hologram(hologram);
    }

    @Test
    void lines() {
        ItemStack item = Mockito.mock(ItemStack.class);
        wrapper.addTextLine("&eFood Key");
        wrapper.addItemLine(item);
        wrapper.insertTextLine(0, "top");
        wrapper.removeLine(1);
        wrapper.clearLines();
        Mockito.when(lines.size()).thenReturn(3);

        Mockito.verify(lines).appendText("&eFood Key");
        Mockito.verify(lines).appendItem(item);
        Mockito.verify(lines).insertText(0, "top");
        Mockito.verify(lines).remove(1);
        Mockito.verify(lines).clear();
        Assertions.assertEquals(3, wrapper.size());
    }

    @Test
    void visibility() {
        Player player = Mockito.mock(Player.class);
        wrapper.getVisibilityManager().hideTo(player);
        wrapper.getVisibilityManager().showTo(player);
        wrapper.getVisibilityManager().resetVisibility(player);
        wrapper.getVisibilityManager().setVisibleByDefault(false);
        wrapper.getVisibilityManager().resetVisibilityAll();
        Mockito.when(visibility.getGlobalVisibility()).thenReturn(Visibility.VISIBLE);

        Mockito.verify(visibility).setIndividualVisibility(player, Visibility.HIDDEN);
        Mockito.verify(visibility).setIndividualVisibility(player, Visibility.VISIBLE);
        Mockito.verify(visibility).removeIndividualVisibility(player);
        Mockito.verify(visibility).setGlobalVisibility(Visibility.HIDDEN);
        Mockito.verify(visibility).clearIndividualVisibilities();
        Assertions.assertTrue(wrapper.getVisibilityManager().isVisibleByDefault());
    }

    @Test
    void deleteAndCreationTime() {
        long before = System.currentTimeMillis();
        HD3Hologram fresh = new HD3Hologram(hologram);
        fresh.delete();
        Mockito.when(hologram.isDeleted()).thenReturn(true);

        Mockito.verify(hologram).delete();
        Assertions.assertTrue(fresh.isDeleted());
        Assertions.assertTrue(fresh.getCreationTimestamp() >= before);
    }
}
