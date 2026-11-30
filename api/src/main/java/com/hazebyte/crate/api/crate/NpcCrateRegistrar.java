package com.hazebyte.crate.api.crate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Contains methods used to retrieve and change NPC crates: crates bound to an NPC, opened by right-clicking the NPC
 * with the crate's key and previewed by left-clicking it.
 *
 * <p>NPCs are identified by their unique id (for Citizens, {@code NPC#getUniqueId()}), which stays the same when the
 * NPC is renamed, moved or respawned. Bindings are kept even while the NPC plugin is missing, so they come back when it
 * is installed again.</p>
 *
 * @since 2.4.0
 */
public interface NpcCrateRegistrar {

    /**
     * Whether an NPC plugin that CrateReloaded supports (currently Citizens) is enabled, so NPC crates can be clicked.
     *
     * @return true if NPC clicks are handled, otherwise false
     */
    boolean isAvailable();

    /**
     * {@code save} defaults to {@code true}.
     *
     * @see NpcCrateRegistrar#setCrate(UUID, Crate, boolean)
     */
    boolean setCrate(UUID npc, Crate crate);

    /**
     * Binds a crate to an NPC. Only key crates can be bound.
     *
     * @param npc the NPC's unique id
     * @param crate the crate to bind
     * @param save true to save to file storage, otherwise false
     * @return true if the crate was bound, false if it was already bound, is not a key crate or the bind was cancelled
     */
    boolean setCrate(UUID npc, Crate crate, boolean save);

    /**
     * {@code save} defaults to {@code true}.
     *
     * @see NpcCrateRegistrar#removeCrate(UUID, Crate, boolean)
     */
    boolean removeCrate(UUID npc, Crate crate);

    /**
     * Unbinds a crate from an NPC.
     *
     * @param npc the NPC's unique id
     * @param crate the crate to unbind
     * @param save true to save to file storage, otherwise false
     * @return true if the crate was unbound, otherwise false
     */
    boolean removeCrate(UUID npc, Crate crate, boolean save);

    /**
     * Unbinds every crate from an NPC and saves.
     *
     * @param npc the NPC's unique id
     * @return the number of crates that were unbound
     */
    int removeAll(UUID npc);

    /**
     * Saves the NPC bindings to file storage.
     *
     * @return true if written, otherwise false
     */
    boolean save();

    /**
     * Returns the crates bound to an NPC. Crates that no longer exist in the configuration are left out.
     *
     * @param npc the NPC's unique id
     * @return the bound crates, never null
     */
    List<Crate> getCrates(UUID npc);

    /**
     * @param npc the NPC's unique id
     * @param crate the crate to look for
     * @return true if the crate is bound to the NPC, otherwise false
     */
    boolean hasCrate(UUID npc, Crate crate);

    /**
     * @param npc the NPC's unique id
     * @return true if at least one existing crate is bound to the NPC, otherwise false
     */
    boolean hasCrates(UUID npc);

    /**
     * @return the unique ids of every NPC with at least one binding
     */
    Set<UUID> getNpcs();
}
