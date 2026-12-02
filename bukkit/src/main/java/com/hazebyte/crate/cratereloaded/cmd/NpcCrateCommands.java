package com.hazebyte.crate.cratereloaded.cmd;

import com.hazebyte.crate.api.CrateAPI;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.api.crate.CrateType;
import com.hazebyte.crate.api.crate.NpcCrateRegistrar;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcHook;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcHook.NpcRef;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.command.CommandSender;

/**
 * Setting and removing NPC crates, shared by {@code /cnpc} and {@code /crate set|remove npc}. NPCs and crates can be
 * comma-separated lists: every crate is set on (or removed from) every NPC.
 */
public class NpcCrateCommands {

    private final Supplier<NpcHook> hook;
    private final Supplier<NpcCrateRegistrar> npcCrates;
    private final Supplier<CrateRegistrar> crates;

    public NpcCrateCommands(CorePlugin plugin) {
        this(plugin::getNpcHook, plugin::getNpcCrateRegistrar, plugin::getCrateRegistrar);
    }

    /** @param hook supplies the NPC plugin, or null when there is none */
    NpcCrateCommands(Supplier<NpcHook> hook, Supplier<NpcCrateRegistrar> npcCrates, Supplier<CrateRegistrar> crates) {
        this.hook = hook;
        this.npcCrates = npcCrates;
        this.crates = crates;
    }

    /**
     * @param npcIds comma-separated NPC ids, or null for the NPC the sender has selected
     * @param crateNames comma-separated crate names
     */
    public void set(CommandSender sender, String npcIds, String crateNames) {
        List<NpcRef> npcs = resolveNpcs(sender, npcIds);
        List<Crate> toSet = resolveCrates(sender, crateNames, true);
        NpcCrateRegistrar registrar = npcCrates.get();
        boolean changed = false;
        for (NpcRef npc : npcs) {
            for (Crate crate : toSet) {
                if (registrar.hasCrate(npc.getUniqueId(), crate)) {
                    tell(sender, "core.npc_already_set", crate, npc);
                } else if (registrar.setCrate(npc.getUniqueId(), crate, false)) {
                    changed = true;
                    tell(sender, "core.successful_npc_set", crate, npc);
                } else {
                    tell(sender, "core.invalid_npc_set", crate, npc);
                }
            }
        }
        if (changed) {
            registrar.save();
        }
    }

    /**
     * @param npcIds comma-separated NPC ids, or null for the NPC the sender has selected
     * @param crateNames comma-separated crate names
     */
    public void remove(CommandSender sender, String npcIds, String crateNames) {
        List<NpcRef> npcs = resolveNpcs(sender, npcIds);
        List<Crate> toRemove = resolveCrates(sender, crateNames, false);
        NpcCrateRegistrar registrar = npcCrates.get();
        boolean changed = false;
        for (NpcRef npc : npcs) {
            for (Crate crate : toRemove) {
                if (registrar.removeCrate(npc.getUniqueId(), crate, false)) {
                    changed = true;
                    tell(sender, "core.successful_npc_remove", crate, npc);
                } else {
                    tell(sender, "core.invalid_npc_remove", crate, npc);
                }
            }
        }
        if (changed) {
            registrar.save();
        }
    }

    /** @param npcIds comma-separated NPC ids, or null for every NPC with crates */
    public void list(CommandSender sender, String npcIds) {
        NpcHook npcHook = hook.get();
        if (npcHook == null) {
            Messenger.tell(sender, format("core.npc_unavailable"));
            return;
        }
        NpcCrateRegistrar registrar = npcCrates.get();
        List<NpcRef> npcs = new ArrayList<>();
        if (npcIds == null) {
            for (UUID uniqueId : registrar.getNpcs()) {
                // An NPC deleted in Citizens keeps its crates until they are removed; show it by unique id.
                npcs.add(npcHook.byUniqueId(uniqueId).orElse(new NpcRef(uniqueId, -1, uniqueId.toString())));
            }
        } else {
            npcs.addAll(resolveNpcs(sender, npcIds));
        }
        boolean any = false;
        for (NpcRef npc : npcs) {
            List<Crate> bound = registrar.getCrates(npc.getUniqueId());
            if (bound.isEmpty()) {
                continue;
            }
            any = true;
            String names = bound.stream().map(Crate::getCrateName).collect(Collectors.joining(", "));
            Messenger.tell(sender, listLine(CrateAPI.getMessage("core.npc_list"), npc.describe(), names));
        }
        if (!any) {
            Messenger.tell(sender, format("core.npc_list_empty"));
        }
    }

    /** Ids that aren't numbers or aren't NPCs are reported and left out. */
    List<NpcRef> resolveNpcs(CommandSender sender, String npcIds) {
        NpcHook npcHook = hook.get();
        List<NpcRef> npcs = new ArrayList<>();
        if (npcHook == null) {
            Messenger.tell(sender, format("core.npc_unavailable"));
            return npcs;
        }
        if (npcIds == null) {
            Optional<NpcRef> selected = npcHook.selected(sender);
            if (selected.isPresent()) {
                npcs.add(selected.get());
            } else {
                Messenger.tell(sender, format("core.npc_none_selected"));
            }
            return npcs;
        }
        for (String part : split(npcIds)) {
            NpcRef npc = parseId(part).flatMap(npcHook::byId).orElse(null);
            if (npc != null) {
                if (npcs.stream().noneMatch(found -> found.getUniqueId().equals(npc.getUniqueId()))) {
                    npcs.add(npc);
                }
            } else {
                Messenger.tell(sender, format("core.invalid_npc_id").replace("{number}", part));
            }
        }
        return npcs;
    }

    /** Unknown crates are reported and left out; so are crates other than key crates when {@code keysOnly}. */
    List<Crate> resolveCrates(CommandSender sender, String crateNames, boolean keysOnly) {
        List<Crate> resolved = new ArrayList<>();
        for (String name : split(crateNames)) {
            Crate crate = crates.get().getCrate(name);
            if (crate == null) {
                Messenger.tell(sender, format("core.invalid_crate_name").replace("{name}", name));
            } else if (keysOnly && crate.getType() != CrateType.KEY) {
                Messenger.tell(sender, CustomFormat.format(CrateAPI.getMessage("core.invalid_crate_key"), crate));
            } else if (resolved.stream()
                    .noneMatch(found -> found.getCrateName().equalsIgnoreCase(crate.getCrateName()))) {
                resolved.add(crate);
            }
        }
        return resolved;
    }

    private static Optional<Integer> parseId(String id) {
        try {
            return Optional.of(Integer.parseInt(id));
        } catch (NumberFormatException e) {
            return Optional.empty(); // reported like an id that isn't an NPC
        }
    }

    static List<String> split(String list) {
        List<String> parts = new ArrayList<>();
        if (list != null) {
            for (String part : list.split(",")) {
                if (!part.trim().isEmpty()) {
                    parts.add(part.trim());
                }
            }
        }
        return parts;
    }

    private static void tell(CommandSender sender, String key, Crate crate, NpcRef npc) {
        Messenger.tell(
                sender, CustomFormat.format(CrateAPI.getMessage(key), crate).replace("{npc}", npc.describe()));
    }

    /**
     * Fills in this NPC's crates before the message is formatted: formatting replaces {@code {crates}} with every
     * crate on the server.
     */
    static String listLine(String template, String npc, String crates) {
        return CustomFormat.format(template.replace("{npc}", npc).replace("{crates}", crates));
    }

    private static String format(String key) {
        return CustomFormat.format(CrateAPI.getMessage(key));
    }
}
