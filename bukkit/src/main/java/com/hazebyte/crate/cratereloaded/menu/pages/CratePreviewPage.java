package com.hazebyte.crate.cratereloaded.menu.pages;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.api.util.ItemBuilder;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.component.PluginSettingComponent;
import com.hazebyte.crate.cratereloaded.menu.Button;
import com.hazebyte.crate.cratereloaded.menu.Menu;
import com.hazebyte.crate.cratereloaded.menu.Size;
import com.hazebyte.crate.cratereloaded.menu.buttons.PreviewCommandButton;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.model.PreviewButton;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import com.hazebyte.util.Mat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class CratePreviewPage extends PaginationPage {

    private final Crate crate;
    private final Player viewer;

    public CratePreviewPage(Crate crate, Size size, PluginSettingComponent settings) {
        this(crate, size, null, settings, null);
    }

    /** @param viewer the player who will see it, for {@code preview.hide-unavailable}; null shows every reward */
    public CratePreviewPage(Crate crate, Size size, Menu parent, PluginSettingComponent settings, Player viewer) {
        super(CorePlugin.getPlugin(), crate.getDisplayName(), size, settings);
        this.crate = crate;
        this.viewer = viewer;
        this.setParent(parent);
        if (crate instanceof CrateImpl) {
            for (PreviewButton button : ((CrateImpl) crate).getPreviewButtons()) {
                rowButtons.put(button.getSlot(), new PreviewCommandButton(button));
            }
        }
        this.addItems();
    }

    @Override
    public void addItems() {
        List<Reward> rewards = Stream.concat(crate.getConstantRewards().stream(), crate.getRewards().stream())
                .filter(reward -> viewer == null || !crate.isPreviewHideUnavailable() || !reward.hasPermission(viewer))
                .collect(Collectors.toList());
        rewards.forEach(reward -> {
            ItemStack item = reward.getDisplayItem();
            if (item == null) {
                String line = reward.getLine().toString();
                item = ItemBuilder.of(Mat.RED_WOOL.toItemStack())
                        .displayName("&4Invalid Button")
                        .lore(line)
                        .asItemStack();
            } else if (!crate.getPreviewLore().isEmpty()) {
                item = withPreviewLore(item, reward);
            }
            addToQueue(new Button(item));
        });
        super.addItems();
    }

    /** Adds the crate's {@code preview.lore} under the reward's own lore (#571). */
    private ItemStack withPreviewLore(ItemStack item, Reward reward) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        for (String line : crate.getPreviewLore()) {
            lore.add(CustomFormat.format(line, crate, reward));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
