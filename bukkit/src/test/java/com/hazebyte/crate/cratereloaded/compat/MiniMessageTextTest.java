package com.hazebyte.crate.cratereloaded.compat;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** #547: MiniMessage tags in crate text become legacy colours; other text is unchanged. */
class MiniMessageTextTest extends BukkitTest {

    @Test
    void tagsBecomeColours() {
        Assertions.assertTrue(MiniMessageText.isAvailable(), "the test server ships MiniMessage");
        String red = MiniMessageText.apply("<red>Prize</red>");
        Assertions.assertEquals(ChatColor.RED + "Prize", red);

        String gradient = CustomFormat.format("<gradient:#ff0000:#0000ff>Legendary</gradient> &7key");
        Assertions.assertEquals("Legendary key", ChatColor.stripColor(gradient));
        Assertions.assertTrue(gradient.contains("§x"), "hex colours: " + gradient);
    }

    @Test
    void textWithoutTags_isUnchanged() {
        Assertions.assertEquals("I <3 crates, 5 < 6", MiniMessageText.apply("I <3 crates, 5 < 6"));
        Assertions.assertEquals("&aplain", MiniMessageText.apply("&aplain"));
        Assertions.assertNull(MiniMessageText.apply(null));
    }
}
