package com.hazebyte.crate.cratereloaded.crate.npc;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** npcs.yml: setting, removing, saving, and importing the old CrateReloadedNPC add-on's data. */
class NpcCrateHandlerTest extends BukkitTest {

    private static final Logger LOGGER = Logger.getLogger(NpcCrateHandlerTest.class.getName());

    @TempDir
    File plugins;

    private File dataFolder;

    @BeforeEach
    void folders() {
        dataFolder = new File(plugins, "CrateReloaded");
        Assertions.assertTrue(dataFolder.mkdirs());
    }

    private NpcCrateHandler handler(boolean importAddon) {
        return new NpcCrateHandler(plugin::getCrateRegistrar, dataFolder, LOGGER, importAddon);
    }

    private static Crate crate(String name) {
        return plugin.getCrateRegistrar().getCrate(name);
    }

    private static List<String> names(List<Crate> crates) {
        return crates.stream().map(Crate::getCrateName).collect(Collectors.toList());
    }

    @Test
    void setCrate_isSavedAndLoadedAgain() {
        UUID npc = UUID.randomUUID();
        NpcCrateHandler handler = handler(true);

        Assertions.assertTrue(handler.setCrate(npc, crate("FoodKey")));
        Assertions.assertTrue(handler.setCrate(npc, crate("FoodKeyT2")));
        Assertions.assertFalse(handler.setCrate(npc, crate("FoodKey")), "already set");

        NpcCrateHandler reloaded = handler(true);
        Assertions.assertEquals(java.util.Arrays.asList("FoodKey", "FoodKeyT2"), names(reloaded.getCrates(npc)));
        Assertions.assertTrue(reloaded.hasCrate(npc, crate("FoodKey")));
        Assertions.assertEquals(Collections.singleton(npc), reloaded.getNpcs());
    }

    @Test
    void onlyKeyCratesCanBeSet() {
        UUID npc = UUID.randomUUID();
        NpcCrateHandler handler = handler(true);

        Assertions.assertFalse(handler.setCrate(npc, crate("FoodPack")), "mystery crate");
        Assertions.assertFalse(handler.setCrate(npc, null));
        Assertions.assertFalse(handler.hasCrates(npc));
    }

    @Test
    void removeCrate_andRemoveAll() {
        UUID npc = UUID.randomUUID();
        NpcCrateHandler handler = handler(true);
        handler.setCrate(npc, crate("FoodKey"));
        handler.setCrate(npc, crate("FoodKeyT2"));

        Assertions.assertTrue(handler.removeCrate(npc, crate("FoodKey")));
        Assertions.assertFalse(handler.removeCrate(npc, crate("FoodKey")), "not set any more");
        Assertions.assertEquals(
                Collections.singletonList("FoodKeyT2"), names(handler(true).getCrates(npc)));

        Assertions.assertEquals(1, handler.removeAll(npc));
        Assertions.assertTrue(handler(true).getNpcs().isEmpty());
    }

    @Test
    void unknownCratesAndBadIds_areLeftOut() throws IOException {
        UUID npc = UUID.randomUUID();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("npcs." + npc, java.util.Arrays.asList("FoodKey", "NoSuchCrate"));
        yaml.set("npcs.not-a-uuid", Collections.singletonList("FoodKey"));
        yaml.save(new File(dataFolder, NpcCrateHandler.FILE_NAME));

        NpcCrateHandler handler = handler(true);

        Assertions.assertEquals(Collections.singletonList("FoodKey"), names(handler.getCrates(npc)));
        Assertions.assertEquals(Collections.singleton(npc), handler.getNpcs());
    }

    private File writeAddonStore(UUID npc) throws IOException {
        File folder = new File(plugins, NpcCrateHandler.ADDON_FOLDER);
        Assertions.assertTrue(folder.mkdirs());
        File store = new File(folder, NpcCrateHandler.ADDON_FILE);
        // What the add-on's YamlNPCStore wrote: a serialized MapNPCRegistrar under "data".
        String text = "data:\n"
                + "  ==: com.hazebyte.crate.npc.registrar.MapNPCRegistrar\n"
                + "  " + npc + ":\n"
                + "  - FoodKey\n"
                + "  - FoodKeyT2\n";
        Files.write(store.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return store;
    }

    @Test
    void addonData_isImportedOnce() throws IOException {
        UUID npc = UUID.randomUUID();
        writeAddonStore(npc);

        NpcCrateHandler handler = handler(true);

        Assertions.assertEquals(java.util.Arrays.asList("FoodKey", "FoodKeyT2"), names(handler.getCrates(npc)));
        File npcs = new File(dataFolder, NpcCrateHandler.FILE_NAME);
        Assertions.assertTrue(npcs.isFile(), "the import is saved to npcs.yml");

        // Once npcs.yml exists it is the only source: removing here is not undone by the add-on's file.
        handler.removeAll(npc);
        Assertions.assertTrue(handler(true).getNpcs().isEmpty());
    }

    @Test
    void addonData_isNotImportedWhileTheAddonIsInstalled() throws IOException {
        UUID npc = UUID.randomUUID();
        writeAddonStore(npc);

        NpcCrateHandler handler = handler(false);

        Assertions.assertTrue(handler.getNpcs().isEmpty());
        Assertions.assertFalse(new File(dataFolder, NpcCrateHandler.FILE_NAME).exists());
        Assertions.assertEquals(2, handler(true).getCrates(npc).size(), "imported on the first start without it");
    }
}
