package com.hazebyte.crate.cratereloaded.menu.buttons;

import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.menu.Button;
import com.hazebyte.crate.cratereloaded.menu.ItemClickEvent;
import com.hazebyte.crate.cratereloaded.menu.Menu;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class PageButton extends Button {

    private final JavaPlugin plugin;
    private final Menu menu;

    public PageButton(JavaPlugin plugin, ItemStack item, Menu menu) {
        super(item);
        this.plugin = plugin;
        this.menu = menu;
    }

    @Override
    public void onItemClick(ItemClickEvent event) {
        Scheduler.runLater(plugin, event.getPlayer(), () -> menu.open(event.getPlayer()), 3);
    }
}
