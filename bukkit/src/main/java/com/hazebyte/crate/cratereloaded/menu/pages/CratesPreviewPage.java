package com.hazebyte.crate.cratereloaded.menu.pages;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.component.PluginSettingComponent;
import com.hazebyte.crate.cratereloaded.menu.Grid;
import com.hazebyte.crate.cratereloaded.menu.Size;
import com.hazebyte.crate.cratereloaded.menu.buttons.PageButton;
import java.util.List;
import org.bukkit.entity.Player;

public class CratesPreviewPage extends PaginationPage {

    private final List<Crate> crates;
    private final Player viewer;

    public CratesPreviewPage(List<Crate> crates, Size size, PluginSettingComponent settings, Player viewer) {
        super(CorePlugin.getPlugin(), settings.getPreviewMenuName(), size, settings);
        this.crates = crates;
        this.viewer = viewer;
        addItems();
    }

    @Override
    public void addItems() {
        crates.forEach(crate -> {
            int size = crate.getPreviewSlots() + (settings.isMenuInteractionEnabled() ? Grid.ROWS : 0);
            CratePreviewPage page = new CratePreviewPage(crate, Size.fit(size), this, settings, viewer);
            PageButton button = new PageButton(this.plugin, crate.getDisplayItem(), page);
            addToQueue(button);
        });
        super.addItems();
    }
}
