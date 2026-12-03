package com.hazebyte.crate.cratereloaded.util.item;

import com.hazebyte.crate.BukkitTest;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** #566: custom-effect potions get a vanilla-style name, so Bedrock players don't see "Water Bottle". */
class CustomPotionNameTest extends BukkitTest {

    private static String name(String itemString) {
        ItemStack item = ItemParser.parse(itemString);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        return meta.hasDisplayName() ? ChatColor.stripColor(meta.getDisplayName()) : null;
    }

    @ParameterizedTest
    @CsvSource({
        "POTION 1 effect:speed duration:30 power:2, Potion of Swiftness",
        "SPLASH_POTION 1 effect:fire_resistance duration:60, Splash Potion of Fire Resistance",
        "LINGERING_POTION 1 effect:jump duration:60, Lingering Potion of Leaping",
        "TIPPED_ARROW 1 effect:poison duration:5, Arrow of Poison",
        "POTION 1 effect:haste duration:30, Potion of Haste"
    })
    void customEffect_withoutName_isNamed(String item, String expected) {
        Assertions.assertEquals(expected, name(item));
    }

    @ParameterizedTest
    @CsvSource({"POTION 1 effect:speed duration:30 name:&bZoom, Zoom", "POTION 1 type:SWIFTNESS,"})
    void ownNameOrBaseType_isLeftAlone(String item, String expected) {
        Assertions.assertEquals(expected, name(item));
    }
}
