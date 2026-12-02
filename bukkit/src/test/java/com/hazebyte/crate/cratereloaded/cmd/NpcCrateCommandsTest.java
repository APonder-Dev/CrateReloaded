package com.hazebyte.crate.cratereloaded.cmd;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcCrateHandler;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcHook;
import com.hazebyte.crate.cratereloaded.crate.npc.NpcHook.NpcRef;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * {@code /cnpc set|remove|list} and {@code /crate set|remove npc}, with comma-separated NPCs and crates. On the mock
 * server messages are their keys.
 */
class NpcCrateCommandsTest extends BukkitTest {

    /** Stands in for Citizens: NPCs 1, 2 and 3. */
    private static final class FakeHook implements NpcHook {
        final Map<Integer, NpcRef> npcs = new LinkedHashMap<>();
        NpcRef selected;

        FakeHook() {
            for (int id = 1; id <= 3; id++) {
                npcs.put(id, new NpcRef(UUID.randomUUID(), id, "Npc" + id));
            }
        }

        @Override
        public String getName() {
            return "Fake";
        }

        @Override
        public Optional<NpcRef> byId(int id) {
            return Optional.ofNullable(npcs.get(id));
        }

        @Override
        public Optional<NpcRef> selected(CommandSender sender) {
            return Optional.ofNullable(selected);
        }

        @Override
        public Optional<NpcRef> byUniqueId(UUID uniqueId) {
            return npcs.values().stream()
                    .filter(npc -> npc.getUniqueId().equals(uniqueId))
                    .findFirst();
        }

        @Override
        public List<NpcRef> all() {
            return new ArrayList<>(npcs.values());
        }
    }

    @TempDir
    File dataFolder;

    private FakeHook hook;
    private NpcCrateHandler npcCrates;
    private NpcCrateCommands commands;
    private PlayerMock player;

    @BeforeEach
    void setUpCommands() {
        hook = new FakeHook();
        npcCrates = new NpcCrateHandler(plugin::getCrateRegistrar, dataFolder, Logger.getLogger("test"), false);
        commands = new NpcCrateCommands(() -> hook, () -> npcCrates, plugin::getCrateRegistrar);
        player = server.addPlayer();
        player.setOp(true);
    }

    private List<String> messages() {
        List<String> all = new ArrayList<>();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            all.add(message);
        }
        return all;
    }

    private static long count(List<String> messages, String key) {
        return messages.stream().filter(message -> message.contains(key)).count();
    }

    private List<String> cratesOf(int id) {
        return npcCrates.getCrates(hook.npcs.get(id).getUniqueId()).stream()
                .map(Crate::getCrateName)
                .collect(Collectors.toList());
    }

    @Test
    void set_oneCrateOnOneNpc() {
        commands.set(player, "1", "FoodKey");

        Assertions.assertEquals(1, count(messages(), "core.successful_npc_set"));
        Assertions.assertEquals(java.util.Collections.singletonList("FoodKey"), cratesOf(1));
        Assertions.assertTrue(cratesOf(2).isEmpty());
    }

    @Test
    void set_commaListsSetEveryCrateOnEveryNpc() {
        commands.set(player, "1,2, 3", "FoodKey,FoodKeyT2");

        Assertions.assertEquals(6, count(messages(), "core.successful_npc_set"));
        for (int id = 1; id <= 3; id++) {
            Assertions.assertEquals(java.util.Arrays.asList("FoodKey", "FoodKeyT2"), cratesOf(id), "NPC " + id);
        }
        Assertions.assertEquals(3, npcCrates.getNpcs().size());
    }

    @Test
    void set_reportsWhatItSkips() {
        commands.set(player, "1", "FoodKey");
        messages();

        commands.set(player, "1,9,abc", "FoodKey,NoSuchCrate,FoodPack");
        List<String> messages = messages();

        Assertions.assertEquals(1, count(messages, "core.npc_already_set"), messages.toString());
        Assertions.assertEquals(2, count(messages, "core.invalid_npc_id"), "9 and abc");
        Assertions.assertEquals(1, count(messages, "core.invalid_crate_name"), messages.toString());
        Assertions.assertEquals(1, count(messages, "core.invalid_crate_key"), "FoodPack is a mystery crate");
        Assertions.assertEquals(0, count(messages, "core.successful_npc_set"));
    }

    @Test
    void set_withoutIds_usesTheSelectedNpc() {
        commands.set(player, null, "FoodKey");
        Assertions.assertEquals(1, count(messages(), "core.npc_none_selected"));

        hook.selected = hook.npcs.get(2);
        commands.set(player, null, "FoodKey");

        Assertions.assertEquals(1, count(messages(), "core.successful_npc_set"));
        Assertions.assertEquals(java.util.Collections.singletonList("FoodKey"), cratesOf(2));
    }

    @Test
    void remove_commaLists() {
        commands.set(player, "1,2", "FoodKey,FoodKeyT2");
        messages();

        commands.remove(player, "1,2", "FoodKey");
        Assertions.assertEquals(2, count(messages(), "core.successful_npc_remove"));
        Assertions.assertEquals(java.util.Collections.singletonList("FoodKeyT2"), cratesOf(1));

        commands.remove(player, "1", "FoodKey,FoodKeyT2");
        List<String> messages = messages();
        Assertions.assertEquals(1, count(messages, "core.invalid_npc_remove"), "FoodKey was already removed");
        Assertions.assertEquals(1, count(messages, "core.successful_npc_remove"));
        Assertions.assertTrue(cratesOf(1).isEmpty());
    }

    @Test
    void list_showsEveryNpcWithCrates() {
        commands.list(player, null);
        Assertions.assertEquals(1, count(messages(), "core.npc_list_empty"));

        commands.set(player, "1,3", "FoodKey");
        messages();
        commands.list(player, null);
        Assertions.assertEquals(2, count(messages(), "core.npc_list"));

        commands.list(player, "3");
        Assertions.assertEquals(1, count(messages(), "core.npc_list"));
    }

    @Test
    void listLine_showsOnlyThatNpcsCrates() {
        Assertions.assertEquals(
                "NPC Gary: FoodKey, FoodKeyT2",
                NpcCrateCommands.listLine("NPC {npc}: {crates}", "Gary", "FoodKey, FoodKeyT2"));
    }

    @Test
    void changesAreSaved() {
        commands.set(player, "1,2", "FoodKey");

        NpcCrateHandler reloaded =
                new NpcCrateHandler(plugin::getCrateRegistrar, dataFolder, Logger.getLogger("test"), false);
        Assertions.assertEquals(2, reloaded.getNpcs().size());
    }

    @Test
    void withoutCitizens_theCommandsSaySo() {
        NpcCrateCommands noCitizens = new NpcCrateCommands(() -> null, () -> npcCrates, plugin::getCrateRegistrar);

        noCitizens.set(player, "1", "FoodKey");
        noCitizens.list(player, null);

        Assertions.assertEquals(2, count(messages(), "core.npc_unavailable"));
        Assertions.assertTrue(npcCrates.getNpcs().isEmpty());
    }

    @Test
    void realCommands_areRegistered() {
        // The mock server has no Citizens, so each one ends with "needs Citizens" instead of a usage error.
        player.performCommand("cnpc set 1,2 FoodKey,FoodKeyT2");
        player.performCommand("cnpc remove 1 FoodKey");
        player.performCommand("cnpc list");
        player.performCommand("crate set npc FoodKey 1");
        player.performCommand("crate remove npc FoodKey");
        List<String> messages = messages();

        Assertions.assertEquals(5, count(messages, "core.npc_unavailable"), messages.toString());
        Assertions.assertEquals(0, count(messages, "core.successful_block_set"), "not taken as /crate set <crate>");
    }
}
