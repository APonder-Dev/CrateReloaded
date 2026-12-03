package com.hazebyte.crate.cratereloaded.crate.npc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.api.event.CrateNpcInteractEvent;
import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

/** Clicking an NPC with crates behaves like clicking a key crate block. */
class NpcCrateInteractionTest extends BukkitTest {

    @TempDir
    File dataFolder;

    private CrateRegistrar crates;
    private UUID npc;
    private NpcCrateInteraction interaction;

    @BeforeEach
    void setUpNpc() {
        CrateRegistrar real = plugin.getCrateRegistrar();
        // Records opens and previews; everything else comes from the real crates.
        // Default methods (getCrate(item, preferred)) run for real on top of the stubs.
        crates = Mockito.mock(CrateRegistrar.class, Mockito.withSettings().defaultAnswer(Mockito.CALLS_REAL_METHODS));
        Mockito.when(crates.getCrate(any(ItemStack.class)))
                .thenAnswer(call -> real.getCrate((ItemStack) call.getArgument(0)));
        Mockito.when(crates.getCrate(any(String.class)))
                .thenAnswer(call -> real.getCrate((String) call.getArgument(0)));

        NpcCrateHandler npcs = new NpcCrateHandler(() -> real, dataFolder, Logger.getLogger("test"), false);
        npc = UUID.randomUUID();
        npcs.setCrate(npc, real.getCrate("FoodKey"));
        interaction = new NpcCrateInteraction(() -> crates, npcs, plugin.getSettings());
    }

    private static ItemStack keyOf(String crate) {
        return plugin.getCrateRegistrar().getCrate(crate).getItem().clone();
    }

    private static String messages(PlayerMock player) {
        StringBuilder all = new StringBuilder();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            all.append(message).append(" | ");
        }
        return all.toString();
    }

    private static Crate named(String name) {
        return argThat(crate -> crate != null && crate.getCrateName().equals(name));
    }

    private void verifyOpened(PlayerMock player, Location location) {
        if (plugin.getCrateRegistrar().getCrate("FoodKey").hasConfirmationToggle()) {
            Mockito.verify(crates).openConfirmationPage(named("FoodKey"), eq(player), eq(location));
        } else {
            Mockito.verify(crates).open(named("FoodKey"), eq(player), eq(location), anyMap());
        }
    }

    private void verifyNothingOpened() {
        Mockito.verify(crates, Mockito.never()).open(any(), any(), any(), anyMap());
        Mockito.verify(crates, Mockito.never()).open(any(), any(), any());
        Mockito.verify(crates, Mockito.never()).openConfirmationPage(any(), any(), any());
    }

    @Test
    void rightClickWithTheKey_opens() {
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().setItemInMainHand(keyOf("FoodKey"));
        Location location = player.getLocation().clone().add(1, 0, 0);

        Assertions.assertTrue(interaction.onRightClick(player, npc, location));

        verifyOpened(player, location);
    }

    @Test
    void rightClickWithoutAKey_explainsAndDoesNotOpen() {
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);

        Assertions.assertTrue(interaction.onRightClick(player, npc, player.getLocation()));

        verifyNothingOpened();
        Assertions.assertTrue(messages(player).contains("core.invalid_crate"));
    }

    @Test
    void rightClickWithAnotherKey_saysItCannotBeUsedHere() {
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().setItemInMainHand(keyOf("FoodKeyT2"));

        Assertions.assertTrue(interaction.onRightClick(player, npc, player.getLocation()));

        verifyNothingOpened();
        Assertions.assertTrue(messages(player).contains("core.invalid_crate_use"));
    }

    @Test
    void creativeControl_findsTheKeyInTheInventory() {
        Assertions.assertTrue(plugin.getSettings().isCreativeControlEnabled(), "test assumes the default config");
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.CREATIVE);
        player.getInventory().setItem(5, keyOf("FoodKey"));
        Location location = player.getLocation();

        Assertions.assertTrue(interaction.onRightClick(player, npc, location));

        verifyOpened(player, location);
    }

    @Test
    void npcWithoutCrates_isLeftAlone() {
        PlayerMock player = server.addPlayer();
        player.getInventory().setItemInMainHand(keyOf("FoodKey"));

        Assertions.assertFalse(interaction.onRightClick(player, UUID.randomUUID(), player.getLocation()));
        Assertions.assertFalse(interaction.onLeftClick(player, UUID.randomUUID(), player.getLocation()));

        verifyNothingOpened();
        Assertions.assertEquals("", messages(player));
    }

    @Test
    void leftClick_previewsTheCrates() {
        PlayerMock player = server.addPlayer();

        Assertions.assertTrue(interaction.onLeftClick(player, npc, player.getLocation()));

        Mockito.verify(crates)
                .previewAll(
                        argThat((List<Crate> list) ->
                                list.size() == 1 && list.get(0).getCrateName().equals("FoodKey")),
                        eq(player));
    }

    @Test
    void cancelledClick_doesNothing() {
        Listener canceller = new Listener() {
            @EventHandler
            public void cancel(CrateNpcInteractEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(canceller, plugin);
        try {
            PlayerMock player = server.addPlayer();
            player.setGameMode(GameMode.SURVIVAL);
            player.getInventory().setItemInMainHand(keyOf("FoodKey"));

            Assertions.assertTrue(interaction.onRightClick(player, npc, player.getLocation()));
            Assertions.assertTrue(interaction.onLeftClick(player, npc, player.getLocation()));

            verifyNothingOpened();
            Mockito.verify(crates, Mockito.never()).previewAll(anyList(), any());
        } finally {
            HandlerList.unregisterAll(canceller);
        }
    }
}
