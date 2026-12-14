package com.hazebyte.crate.cratereloaded.update;

import com.hazebyte.crate.BukkitTest;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The update notice: reading GitHub's answer, comparing versions, and who is told. */
class UpdateCheckerTest extends BukkitTest {

    private static final String LATEST_JSON =
            "{\"url\":\"https://api.github.com/repos/APonder-Dev/CrateReloaded/releases/1\","
                    + "\"html_url\":\"https://github.com/APonder-Dev/CrateReloaded/releases/tag/v2.4.4\","
                    + "\"tag_name\":\"v2.4.4\",\"name\":\"CrateReloaded 2.4.4\",\"draft\":false,\"prerelease\":false,"
                    + "\"assets\":[{\"browser_download_url\":\"https://github.com/x/y/releases/download/v2.4.4/a.jar\"}]}";

    private UpdateChecker checker;

    @BeforeEach
    void setUpChecker() {
        checker = new UpdateChecker(plugin, "2.4.3");
        server.getPluginManager().registerEvents(checker, plugin);
    }

    @AfterEach
    void removeChecker() {
        HandlerList.unregisterAll(checker);
    }

    private static boolean told(PlayerMock player) {
        boolean found = false;
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            found |= message.contains("core.update_available");
        }
        return found;
    }

    @Test
    void parseRelease_readsTagWithoutTheVAndTheReleasePage() {
        UpdateChecker.Release release = UpdateChecker.parseRelease(LATEST_JSON);
        Assertions.assertNotNull(release);
        Assertions.assertEquals("2.4.4", release.version);
        Assertions.assertEquals("https://github.com/APonder-Dev/CrateReloaded/releases/tag/v2.4.4", release.url);
    }

    @Test
    void parseRelease_withoutAPageLinksTheReleasesPage() {
        UpdateChecker.Release release = UpdateChecker.parseRelease("{\"tag_name\": \"2.5.0\"}");
        Assertions.assertNotNull(release);
        Assertions.assertEquals("2.5.0", release.version);
        Assertions.assertEquals(UpdateChecker.RELEASES_PAGE, release.url);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"message\":\"Not Found\"}", "{\"tag_name\":\"nightly\"}", "not json"})
    void parseRelease_ignoresAnswersWithoutAVersion(String json) {
        Assertions.assertNull(UpdateChecker.parseRelease(json));
    }

    @Test
    void isNewer_comparesNumbersNotText() {
        Assertions.assertTrue(UpdateChecker.isNewer("2.4.4", "2.4.3"));
        Assertions.assertTrue(UpdateChecker.isNewer("2.4.10", "2.4.9"));
        Assertions.assertTrue(UpdateChecker.isNewer("2.5", "2.4.3"));
        Assertions.assertTrue(UpdateChecker.isNewer("v3.0.0", "2.4.3"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.3", "2.4.3"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.3", "2.4.3.0"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.2", "2.4.3"));
        // A development build of the next version is not told about the release it comes before or after.
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.4", "2.4.4-SNAPSHOT"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.3", "2.4.4-SNAPSHOT"));
        // An alpha, beta or release candidate is told when its release, or anything later, is out.
        Assertions.assertTrue(UpdateChecker.isNewer("2.4.4", "2.4.4-alpha.1"));
        Assertions.assertTrue(UpdateChecker.isNewer("v2.4.4", "2.4.4-rc.2"));
        Assertions.assertTrue(UpdateChecker.isNewer("2.4.5", "2.4.4-beta"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.3", "2.4.4-alpha.1"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.4-alpha.2", "2.4.4-alpha.1"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.4-alpha.1", "2.4.4-alpha.1"));
        Assertions.assertFalse(UpdateChecker.isNewer("garbage", "2.4.3"));
        Assertions.assertFalse(UpdateChecker.isNewer("2.4.4", "unknown"));
    }

    @Test
    void newerRelease_opIsToldOnJoin() {
        checker.accept(UpdateChecker.parseRelease(LATEST_JSON));
        Assertions.assertNotNull(checker.getNewerRelease());

        PlayerMock op = server.addPlayer();
        op.setOp(true);
        server.getPluginManager().callEvent(new org.bukkit.event.player.PlayerJoinEvent(op, "joined"));
        server.getScheduler().performTicks(45);

        Assertions.assertTrue(told(op));
    }

    @Test
    void notice_opensTheReleasePageOnClickAndSaysSoOnHover() {
        UpdateChecker.Release release = UpdateChecker.parseRelease(LATEST_JSON);
        PlayerMock player = server.addPlayer();

        net.md_5.bungee.api.chat.TextComponent notice = checker.buildNotice(release, player);

        Assertions.assertNotNull(notice);
        Assertions.assertTrue(notice.getText().contains("core.update_available"));
        Assertions.assertNotNull(notice.getClickEvent());
        Assertions.assertEquals(
                net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL,
                notice.getClickEvent().getAction());
        Assertions.assertEquals(
                "https://github.com/APonder-Dev/CrateReloaded/releases/tag/v2.4.4",
                notice.getClickEvent().getValue());
        Assertions.assertNotNull(notice.getHoverEvent());
        Assertions.assertEquals(
                net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                notice.getHoverEvent().getAction());
    }

    @Test
    void newerRelease_playerWithoutPermissionIsNotTold() {
        checker.accept(UpdateChecker.parseRelease(LATEST_JSON));

        PlayerMock player = server.addPlayer();
        player.setOp(false);
        server.getPluginManager().callEvent(new org.bukkit.event.player.PlayerJoinEvent(player, "joined"));
        server.getScheduler().performTicks(45);

        Assertions.assertFalse(told(player));
    }

    @Test
    void sameVersion_nobodyIsTold() {
        checker.accept(UpdateChecker.parseRelease("{\"tag_name\":\"v2.4.3\"}"));
        Assertions.assertNull(checker.getNewerRelease());

        PlayerMock op = server.addPlayer();
        op.setOp(true);
        server.getPluginManager().callEvent(new org.bukkit.event.player.PlayerJoinEvent(op, "joined"));
        server.getScheduler().performTicks(45);

        Assertions.assertFalse(told(op));
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de", "es", "fr", "it", "rf", "vn", "zhs"})
    void everyLanguageHasTheNoticeWithItsPlaceholders(String language) throws IOException {
        Properties messages = new Properties();
        try (InputStream in = getClass().getResourceAsStream("/messages/core_" + language + ".properties")) {
            Assertions.assertNotNull(in, language);
            messages.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        String notice = messages.getProperty("core.update_available");
        String hover = messages.getProperty("core.update_available_hover");
        Assertions.assertNotNull(hover, language + " lacks the hover text");
        Assertions.assertTrue(hover.contains("{version}"), language + " hover lacks {version}");
        Assertions.assertNotNull(notice, language);
        for (String placeholder : new String[] {"{p}", "{version}", "{current}", "{url}"}) {
            Assertions.assertTrue(notice.contains(placeholder), language + " lacks " + placeholder);
        }
    }
}
