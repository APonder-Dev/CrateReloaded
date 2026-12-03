package com.hazebyte.crate.cratereloaded.listener.crate;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.component.RateLimitServiceComponent;
import com.hazebyte.crate.cratereloaded.util.CrateMessages;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Opening a key crate from something the player clicked: a crate block or an NPC. */
public final class CrateOpening {

    private CrateOpening() {}

    /**
     * Opens the crate, or its confirmation menu when the crate asks for one.
     *
     * @param item the key to take from the player when the crate opens
     */
    public static void openOrConfirm(
            CrateRegistrar crates, Crate crate, Player player, Location location, ItemStack item) {
        if (crate.hasConfirmationToggle()) {
            crates.openConfirmationPage(crate, player, location);
        } else {
            Map<String, Object> settings = new HashMap<>();
            settings.put("itemToRemove", item);
            crates.open(crate, player, location, settings);
        }
    }

    /**
     * Applies the open cooldown: tells the player how long is left when it is still running, otherwise starts it.
     *
     * @return true if the player must wait, otherwise false
     */
    public static boolean isRateLimitExceeded(Player player) {
        RateLimitServiceComponent rateLimit =
                CorePlugin.getJavaPluginComponent().getRateLimitManagerComponent();
        if (rateLimit.isRateLimited(player.getUniqueId())) {
            double timeLeft = ((double) rateLimit.getMillisTilRateIsLifted(player.getUniqueId())) / 1000;
            String message = CorePlugin.getPlugin().getMessage("core.cooldown");
            CrateMessages.tellLimited(
                    player, "core.cooldown", message.replace("{cooldown}", String.format("%.2f", timeLeft)));
            return true;
        }
        rateLimit.request(player.getUniqueId());
        return false;
    }
}
