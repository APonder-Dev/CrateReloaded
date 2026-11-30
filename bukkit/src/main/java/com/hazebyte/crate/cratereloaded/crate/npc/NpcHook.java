package com.hazebyte.crate.cratereloaded.crate.npc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.command.CommandSender;

/**
 * The NPC plugin CrateReloaded is connected to. Only the implementation (see the {@code citizens} package) touches the
 * NPC plugin's classes, so the rest of the plugin loads without it.
 */
public interface NpcHook {

    /** The NPC plugin's name, for messages and logs. */
    String getName();

    /** Finds an NPC by the numeric id the NPC plugin shows (for Citizens, {@code /npc list}). */
    Optional<NpcRef> byId(int id);

    /** The NPC the sender has selected in the NPC plugin (for Citizens, {@code /npc select}). */
    Optional<NpcRef> selected(CommandSender sender);

    /** Finds an NPC by its unique id. */
    Optional<NpcRef> byUniqueId(UUID uniqueId);

    /** Every NPC, for tab completion. */
    List<NpcRef> all();

    /** An NPC, described without the NPC plugin's own types. */
    final class NpcRef {
        private final UUID uniqueId;
        private final int id;
        private final String name;

        public NpcRef(UUID uniqueId, int id, String name) {
            this.uniqueId = uniqueId;
            this.id = id;
            this.name = name;
        }

        public UUID getUniqueId() {
            return uniqueId;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        /** How messages show the NPC, for example {@code Crate Keeper (#3)}. */
        public String describe() {
            return name + " (#" + id + ")";
        }
    }
}
