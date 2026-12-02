package com.hazebyte.crate.cratereloaded.provider;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.exception.items.DependencyNotEnabledException;
import com.hazebyte.crate.exception.items.InvalidInputException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** HolographicDisplays is a supported hologram-plugin choice again (2.x and 3.x). */
class HologramProviderSelectorTest extends BukkitTest {

    @Test
    void holographicDisplays_isRecognised_andNeedsThePlugin() {
        HologramProviderSelector selector = new HologramProviderSelector(plugin);
        Assertions.assertThrows(DependencyNotEnabledException.class, () -> selector.getProvider("HolographicDisplays"));
        Assertions.assertThrows(DependencyNotEnabledException.class, () -> selector.getProvider("holographicdisplays"));
    }

    @Test
    void unknownPlugin_isInvalidInput() {
        HologramProviderSelector selector = new HologramProviderSelector(plugin);
        Assertions.assertThrows(InvalidInputException.class, () -> selector.getProvider("NoSuchHolograms"));
    }

    @Test
    void holographicDisplays_isAFallback() {
        Assertions.assertTrue(
                HologramProviderSelector.FALLBACK_ORDER.contains(HologramProviderSelector.HOLOGRAPHIC_DISPLAYS));
    }
}
