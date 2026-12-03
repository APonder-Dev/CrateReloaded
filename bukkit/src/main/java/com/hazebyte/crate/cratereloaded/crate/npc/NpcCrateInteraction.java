package com.hazebyte.crate.cratereloaded.crate.npc;

import com.hazebyte.crate.api.CrateAPI;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateAction;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.api.crate.CrateType;
import com.hazebyte.crate.api.crate.NpcCrateRegistrar;
import com.hazebyte.crate.api.effect.Category;
import com.hazebyte.crate.api.event.CrateNpcInteractEvent;
import com.hazebyte.crate.cratereloaded.component.PluginSettingComponent;
import com.hazebyte.crate.cratereloaded.listener.crate.CrateOpening;
import com.hazebyte.crate.cratereloaded.util.CrateMessages;
import com.hazebyte.crate.cratereloaded.util.PlayerUtil;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What clicking an NPC with crates does. It mirrors key crate blocks: right-click with the key opens (or shows the
 * confirmation menu), left-click previews, and clicking without a matching key explains why and pushes the player
 * back. Contains no NPC plugin code, so it can be tested on its own.
 */
public class NpcCrateInteraction {

    private final Supplier<CrateRegistrar> crates;
    private final NpcCrateRegistrar npcs;
    private final PluginSettingComponent settings;

    public NpcCrateInteraction(
            Supplier<CrateRegistrar> crates, NpcCrateRegistrar npcs, PluginSettingComponent settings) {
        this.crates = crates;
        this.npcs = npcs;
        this.settings = settings;
    }

    /**
     * @param location where the NPC is
     * @return true if the NPC has crates, so the click belongs to CrateReloaded
     */
    public boolean onRightClick(Player player, UUID npc, Location location) {
        List<Crate> bound = npcs.getCrates(npc);
        if (bound.isEmpty()) {
            return false;
        }
        CrateRegistrar registrar = crates.get();
        ItemStack item = PlayerUtil.getItemInMainHand(player);
        Crate held = registrar.getCrate(item, bound::contains);
        if (!callEvent(player, npc, location, bound, held, CrateAction.OPEN)) {
            return true;
        }

        Crate toOpen = matching(bound, held);
        if (toOpen == null
                && held == null
                && player.getGameMode() == GameMode.CREATIVE
                && settings.isCreativeControlEnabled()) {
            // Creative control: use a matching key from anywhere in the inventory, as crate blocks do.
            for (ItemStack content : player.getInventory().getContents()) {
                Crate candidate = matching(bound, registrar.getCrate(content, bound::contains));
                if (candidate != null) {
                    toOpen = candidate;
                    item = content;
                    break;
                }
            }
        }

        if (toOpen != null) {
            if (!CrateOpening.isRateLimitExceeded(player)) {
                CrateOpening.openOrConfirm(registrar, toOpen, player, location, item);
            }
        } else if (held != null) {
            CrateMessages.tellLimited(
                    player,
                    "core.invalid_crate_use",
                    CustomFormat.format(CrateAPI.getMessage("core.invalid_crate_use"), held));
        } else {
            CrateMessages.tellLimited(
                    player,
                    "core.invalid_crate",
                    CustomFormat.format(CrateAPI.getMessage("core.invalid_crate"), bound, bound.get(0)));
            PlayerUtil.pushPlayerBack(player, location, bound.get(0));
        }
        return true;
    }

    /**
     * @param location where the NPC is
     * @return true if the NPC has crates, so the click belongs to CrateReloaded
     */
    public boolean onLeftClick(Player player, UUID npc, Location location) {
        List<Crate> bound = npcs.getCrates(npc);
        if (bound.isEmpty()) {
            return false;
        }
        Crate held = crates.get().getCrate(PlayerUtil.getItemInMainHand(player));
        if (!callEvent(player, npc, location, bound, held, CrateAction.PREVIEW)) {
            return true;
        }
        List<Crate> previewable = bound.stream().filter(Crate::isPreviewable).collect(Collectors.toList());
        if (!previewable.isEmpty()) {
            crates.get().previewAll(previewable, player);
            previewable.get(0).runEffect(location, Category.INSPECT, player);
        }
        return true;
    }

    /** @return false if another plugin cancelled the click */
    private static boolean callEvent(
            Player player, UUID npc, Location location, List<Crate> bound, Crate held, CrateAction action) {
        CrateNpcInteractEvent event = new CrateNpcInteractEvent(player, npc, location, bound, held, action);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    /** The bound key crate the item belongs to, or null. */
    private static Crate matching(List<Crate> bound, Crate held) {
        if (held == null || held.getType() != CrateType.KEY) {
            return null;
        }
        for (Crate crate : bound) {
            if (crate.getCrateName().equalsIgnoreCase(held.getCrateName())) {
                return crate;
            }
        }
        return null;
    }
}
