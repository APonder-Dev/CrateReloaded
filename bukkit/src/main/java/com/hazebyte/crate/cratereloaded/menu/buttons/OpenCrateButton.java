package com.hazebyte.crate.cratereloaded.menu.buttons;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateType;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.crate.CrateHandler;
import com.hazebyte.crate.cratereloaded.menu.Button;
import com.hazebyte.crate.cratereloaded.menu.ItemClickEvent;
import com.hazebyte.crate.cratereloaded.util.PlayerUtil;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class OpenCrateButton extends Button {
    private Crate crate;
    private Location location;

    public OpenCrateButton(ItemStack item) {
        super(item);
    }

    public void setAttributes(Object... objects) {
        for (Object object : objects) {
            if (object instanceof Crate) {
                crate = (Crate) object;
            } else if (object instanceof Location) {
                location = (Location) object;
            }
        }
    }

    @Override
    public void onItemClick(ItemClickEvent event) {
        Player player = event.getPlayer();
        ItemStack item = findKey(player);
        if (item != null) {
            Map<String, Object> settings = new HashMap<>();
            settings.put("itemToRemove", item);
            CorePlugin.getPlugin().getCrateRegistrar().open(crate, player, location, settings);
        } else {
            Messenger.tell(player, CustomFormat.format(CorePlugin.getPlugin().getMessage("core.invalid_crate"), crate));
        }
        event.setWillClose(true);
    }

    /**
     * The key in the player's hand. In creative with creative control on, a key crate also opens with a key anywhere in
     * the inventory, as clicking the block does; without this the menu opened and then Yes said there was no key.
     */
    private ItemStack findKey(Player player) {
        ItemStack hand = PlayerUtil.getItemInHand(player);
        if (CrateHandler.getInstance().isCrate(hand) && crate.is(hand)) {
            return hand;
        }
        if (crate.getType() != CrateType.KEY
                || player.getGameMode() != GameMode.CREATIVE
                || !CorePlugin.getPlugin().getSettings().isCreativeControlEnabled()) {
            return null;
        }
        for (ItemStack content : player.getInventory().getContents()) {
            if (content != null && crate.is(content)) {
                return content;
            }
        }
        return null;
    }
}
