package com.hazebyte.crate.cratereloaded.crate;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.util.item.ItemUtil;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** #604: the cheap checks and the miss cache of crate lookups give the same answers as before. */
class CrateLookupCacheTest extends BukkitTest {

    @Test
    void plainAndRenamedItemsOfACrateMaterial_areNoCrate() {
        Crate key = plugin.getCrateRegistrar().getCrate("FoodKey");
        ItemStack plain = new ItemStack(key.getItem().getType());
        Assertions.assertNull(plugin.getCrateRegistrar().getCrate(plain));

        ItemStack renamed = plain.clone();
        ItemUtil.setName(renamed, "&cNot a key");
        for (int i = 0; i < 3; i++) {
            Assertions.assertNull(plugin.getCrateRegistrar().getCrate(renamed), "miss, then cached miss");
        }
        Assertions.assertSame(
                key, plugin.getCrateRegistrar().getCrate(key.getItem().clone()));
    }
}
