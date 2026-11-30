package com.hazebyte.crate.cratereloaded.crate.npc.citizens;

import com.hazebyte.crate.cratereloaded.crate.npc.NpcCrateInteraction;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcHook;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCLeftClickEvent;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Connects NPC crates to Citizens. This is the only class that uses Citizens; it is created only when Citizens is
 * enabled, so servers without Citizens never load it.
 */
public class CitizensNpcHook implements NpcHook, Listener {

    private final NpcCrateInteraction interaction;

    public CitizensNpcHook(NpcCrateInteraction interaction) {
        this.interaction = interaction;
    }

    @Override
    public String getName() {
        return "Citizens";
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onRightClick(NPCRightClickEvent event) {
        NPC npc = event.getNPC();
        if (interaction.onRightClick(event.getClicker(), npc.getUniqueId(), locationOf(npc))) {
            event.setCancelled(true); // the NPC is a crate: don't also run its own click actions
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLeftClick(NPCLeftClickEvent event) {
        NPC npc = event.getNPC();
        if (interaction.onLeftClick(event.getClicker(), npc.getUniqueId(), locationOf(npc))) {
            event.setCancelled(true);
        }
    }

    @Override
    public Optional<NpcRef> byId(int id) {
        return Optional.ofNullable(registry().getById(id)).map(CitizensNpcHook::toRef);
    }

    @Override
    public Optional<NpcRef> selected(CommandSender sender) {
        return Optional.ofNullable(CitizensAPI.getDefaultNPCSelector().getSelected(sender))
                .map(CitizensNpcHook::toRef);
    }

    @Override
    public Optional<NpcRef> byUniqueId(UUID uniqueId) {
        return Optional.ofNullable(registry().getByUniqueId(uniqueId)).map(CitizensNpcHook::toRef);
    }

    @Override
    public List<NpcRef> all() {
        List<NpcRef> all = new ArrayList<>();
        for (NPC npc : registry()) {
            all.add(toRef(npc));
        }
        return all;
    }

    private static NPCRegistry registry() {
        return CitizensAPI.getNPCRegistry();
    }

    static NpcRef toRef(NPC npc) {
        return new NpcRef(npc.getUniqueId(), npc.getId(), npc.getName());
    }

    static Location locationOf(NPC npc) {
        Entity entity = npc.getEntity();
        return entity != null ? entity.getLocation() : npc.getStoredLocation();
    }
}
