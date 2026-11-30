package com.hazebyte.crate.cratereloaded.crate.npc.citizens;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcCrateInteraction;
import java.util.UUID;
import net.citizensnpcs.api.event.NPCLeftClickEvent;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Location;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

/** Citizens clicks reach the NPC crate logic, and clicks CrateReloaded handles don't also run the NPC's own actions. */
class CitizensNpcHookTest extends BukkitTest {

    private static NPC npc(UUID uniqueId, Location stored) {
        NPC npc = Mockito.mock(NPC.class);
        Mockito.when(npc.getUniqueId()).thenReturn(uniqueId);
        Mockito.when(npc.getId()).thenReturn(7);
        Mockito.when(npc.getName()).thenReturn("Keeper");
        Mockito.when(npc.getStoredLocation()).thenReturn(stored);
        return npc; // not spawned: getEntity() is null, so the stored location is used
    }

    @Test
    void rightClick_onACrateNpc_isHandledAndCancelled() {
        PlayerMock player = server.addPlayer();
        UUID id = UUID.randomUUID();
        Location stored = player.getLocation().clone().add(2, 0, 0);
        NpcCrateInteraction interaction = Mockito.mock(NpcCrateInteraction.class);
        Mockito.when(interaction.onRightClick(player, id, stored)).thenReturn(true);

        NPCRightClickEvent event = new NPCRightClickEvent(npc(id, stored), player);
        new CitizensNpcHook(interaction).onRightClick(event);

        Mockito.verify(interaction).onRightClick(player, id, stored);
        Assertions.assertTrue(event.isCancelled());
    }

    @Test
    void clicks_onOtherNpcs_areNotCancelled() {
        PlayerMock player = server.addPlayer();
        NPC npc = npc(UUID.randomUUID(), player.getLocation());
        CitizensNpcHook hook = new CitizensNpcHook(Mockito.mock(NpcCrateInteraction.class)); // returns false

        NPCRightClickEvent right = new NPCRightClickEvent(npc, player);
        NPCLeftClickEvent left = new NPCLeftClickEvent(npc, player);
        hook.onRightClick(right);
        hook.onLeftClick(left);

        Assertions.assertFalse(right.isCancelled());
        Assertions.assertFalse(left.isCancelled());
    }

    @Test
    void leftClick_onACrateNpc_isHandledAndCancelled() {
        PlayerMock player = server.addPlayer();
        UUID id = UUID.randomUUID();
        Location stored = player.getLocation();
        NpcCrateInteraction interaction = Mockito.mock(NpcCrateInteraction.class);
        Mockito.when(interaction.onLeftClick(player, id, stored)).thenReturn(true);

        NPCLeftClickEvent event = new NPCLeftClickEvent(npc(id, stored), player);
        new CitizensNpcHook(interaction).onLeftClick(event);

        Assertions.assertTrue(event.isCancelled());
    }

    @Test
    void npcRef_describesTheNpc() {
        UUID id = UUID.randomUUID();
        Assertions.assertEquals(
                "Keeper (#7)", CitizensNpcHook.toRef(npc(id, null)).describe());
        Assertions.assertEquals(id, CitizensNpcHook.toRef(npc(id, null)).getUniqueId());
    }
}
