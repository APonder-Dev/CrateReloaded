package com.hazebyte.crate.cratereloaded.provider.holographic;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.cratereloaded.compat.MiniMessageText;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** #584: rainbow and gradient hologram lines get a new phase every step, so their colours move. */
class HologramColorAnimatorTest extends BukkitTest {

    @Test
    void phasesAreSetPerStep() {
        Assertions.assertEquals(
                "<rainbow:3>Prize</rainbow>", HologramColorAnimator.atStep("<rainbow>Prize</rainbow>", 3));
        Assertions.assertEquals("<rainbow:!3>Prize", HologramColorAnimator.atStep("<rainbow:!>Prize", 3));
        Assertions.assertEquals(
                "<gradient:red:gold:-0.50>Key</gradient>",
                HologramColorAnimator.atStep("<gradient:red:gold>Key</gradient>", 10));
        Assertions.assertEquals(
                "<gradient:#ff0000:#00ff00:0.00>Key",
                HologramColorAnimator.atStep("<gradient:#ff0000:#00ff00:0.8>Key", 20));
        Assertions.assertEquals("&aStill", HologramColorAnimator.atStep("&aStill", 5));
    }

    @Test
    void successiveSteps_giveDifferentColours() {
        String first =
                MiniMessageText.apply(HologramColorAnimator.atStep("<gradient:red:blue>Legendary</gradient>", 0));
        String later =
                MiniMessageText.apply(HologramColorAnimator.atStep("<gradient:red:blue>Legendary</gradient>", 10));
        Assertions.assertNotEquals(first, later);
        Assertions.assertTrue(HologramColorAnimator.isAnimated("<RAINBOW>x"));
        Assertions.assertFalse(HologramColorAnimator.isAnimated("&cPlain"));
    }
}
