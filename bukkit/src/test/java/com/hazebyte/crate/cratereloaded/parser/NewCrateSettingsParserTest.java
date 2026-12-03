package com.hazebyte.crate.cratereloaded.parser;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.model.Config;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.CrateV2;
import com.hazebyte.crate.cratereloaded.model.PreviewButton;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import org.bukkit.Material;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The crate.yml settings added for the upstream issues, read from YAML exactly as a server would. */
class NewCrateSettingsParserTest extends BukkitTest {

    @TempDir
    File folder;

    private CrateImpl parse(String yaml) throws Exception {
        File file = new File(folder, "crate.yml");
        Files.write(file.toPath(), yaml.getBytes(StandardCharsets.UTF_8));
        CrateV2 v2 =
                CorePlugin.getJavaPluginComponent().getYamlCrateV2Parser().parseCrate("Test", new Config(plugin, file));
        Assertions.assertNotNull(v2, "the crate parses");
        return CorePlugin.CRATE_MAPPER.toImplementation(v2);
    }

    private static final String BASE = "Test:\n"
            + "  type: KEY\n"
            + "  item: 'TRIPWIRE_HOOK 1 name:&aTest_Key'\n"
            + "  reward:\n"
            + "    rewards:\n"
            + "      - 'chance:(1), cmd:(say hi), require-permission:(vip.a), win-effect:(boom), points:(5)'\n";

    @Test
    void newSettings_areRead() throws Exception {
        CrateImpl crate = parse(BASE
                + "  open-permission: crates.open.test\n"
                + "  preview:\n"
                + "    hide-unavailable: true\n"
                + "    lore:\n"
                + "      - '&7Get keys at /vote'\n"
                + "    buttons:\n"
                + "      vote:\n"
                + "        slot: 0\n"
                + "        item: 'BOOK 1 name:&eVote'\n"
                + "        commands:\n"
                + "          - 'player: vote'\n"
                + "        close: true\n"
                + "      wrong:\n"
                + "        slot: 4\n"
                + "        item: 'BOOK 1'\n");

        Assertions.assertEquals("crates.open.test", crate.getOpenPermission());
        Assertions.assertTrue(crate.isPreviewHideUnavailable());
        Assertions.assertEquals(Collections.singletonList("&7Get keys at /vote"), crate.getPreviewLore());
        Assertions.assertEquals(1, crate.getPreviewButtons().size(), "slot 4 is the close button: skipped");
        PreviewButton button = crate.getPreviewButtons().get(0);
        Assertions.assertEquals(0, button.getSlot());
        Assertions.assertEquals(Material.BOOK, button.getItem().getType());
        Assertions.assertEquals(Collections.singletonList("player: vote"), button.getCommands());
        Assertions.assertTrue(button.isClose());

        com.hazebyte.crate.cratereloaded.model.RewardImpl reward = (com.hazebyte.crate.cratereloaded.model.RewardImpl)
                crate.getRewards().get(0);
        Assertions.assertEquals(Collections.singletonList("vip.a"), reward.getRequiredPermissions());
        Assertions.assertEquals(Collections.singletonList("boom"), reward.getWinEffects());
        Assertions.assertEquals(Arrays.asList("5"), reward.getCustomTags().get("points"));
    }

    /** The commented example at the end of the bundled crate.yml parses as documented. */
    @Test
    void bundledExample_parses() throws Exception {
        String bundled;
        try (java.io.InputStream in = getClass().getClassLoader().getResourceAsStream("crate.yml")) {
            Assertions.assertNotNull(in);
            bundled = new String(com.google.common.io.ByteStreams.toByteArray(in), StandardCharsets.UTF_8);
        }
        String block = bundled.substring(bundled.indexOf("# ExampleKey:"));
        StringBuilder yaml = new StringBuilder();
        for (String line : block.split("\\r?\\n")) {
            yaml.append(line.startsWith("# ") ? line.substring(2) : line.replaceFirst("^#$", ""))
                    .append('\n');
        }
        CrateImpl crate = parse(yaml.toString().replace("ExampleKey:", "Test:"));
        Assertions.assertEquals("crates.open.example", crate.getOpenPermission());
        Assertions.assertEquals(3, crate.getOpenCost().getKeys());
        Assertions.assertEquals(5, crate.getOpenCost().getXpLevels());
        Assertions.assertEquals(100, crate.getOpenCost().getMoney(), 0.0001);
        Assertions.assertTrue(crate.isPreviewHideUnavailable());
        Assertions.assertEquals(1, crate.getPreviewButtons().size());
        Assertions.assertEquals(3, crate.getRewards().size());
        com.hazebyte.crate.cratereloaded.model.RewardImpl first = (com.hazebyte.crate.cratereloaded.model.RewardImpl)
                crate.getRewards().get(0);
        Assertions.assertEquals(Collections.singletonList("jackpot"), first.getWinEffects());
    }

    @Test
    void withoutThem_defaultsApply() throws Exception {
        CrateImpl crate = parse(BASE);
        Assertions.assertNull(crate.getOpenPermission());
        Assertions.assertFalse(crate.isPreviewHideUnavailable());
        Assertions.assertTrue(crate.getPreviewLore().isEmpty());
        Assertions.assertTrue(crate.getPreviewButtons().isEmpty());
    }
}
