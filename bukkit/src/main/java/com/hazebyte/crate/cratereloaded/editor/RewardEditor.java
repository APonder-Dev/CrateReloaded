package com.hazebyte.crate.cratereloaded.editor;

import com.hazebyte.crate.api.CrateAPI;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.util.ItemBuilder;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.menu.BaseHolder;
import com.hazebyte.crate.cratereloaded.model.Config;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import com.hazebyte.crate.cratereloaded.util.ConfigConstants;
import com.hazebyte.crate.cratereloaded.util.format.CustomFormat;
import com.hazebyte.crate.cratereloaded.util.item.ItemParser;
import com.hazebyte.util.Mat;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * The in-game reward editor (#570): {@code /crate edit <crate>}.
 *
 * <p>It shows the crate's {@code reward.rewards} lines. Clicking a reward changes its chance, the drop key
 * removes it, and clicking an item in your own inventory adds it as an item reward. Save writes the list back
 * to the crate's file and reloads the plugin; nothing changes until then. Lines are kept exactly as written,
 * except the {@code chance:()} tag of a reward whose chance was changed.
 */
public final class RewardEditor extends BaseHolder {

    static final String REWARDS_PATH = ".reward.rewards";
    static final int PAGE_SIZE = 45;
    static final int PREVIOUS = 45;
    static final int SAVE = 48;
    static final int INFO = 49;
    static final int DISCARD = 50;
    static final int NEXT = 53;

    private static final Pattern CHANCE = Pattern.compile("(?i)\\bchance:\\(\\s*([^)]*)\\)");

    private final CorePlugin plugin;
    private final Crate crate;
    private final String crateName;
    private final Config config;
    private final List<String> lines;
    private Inventory inventory;
    private int page;
    private boolean changed;
    private boolean finished;

    RewardEditor(CorePlugin plugin, Crate crate, Config config, List<String> lines) {
        super(null);
        this.plugin = plugin;
        this.crate = crate;
        this.crateName = crate.getCrateName();
        this.config = config;
        this.lines = new ArrayList<>(lines);
    }

    /**
     * Opens the editor of a crate, or tells the player why it can't.
     *
     * @return the editor, or {@code null} if the crate can't be edited in game
     */
    public static RewardEditor open(CorePlugin plugin, Player player, Crate crate) {
        Config config = findConfig(plugin, crate.getCrateName());
        if (config == null) {
            Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.editor_no_file"), crate));
            return null;
        }
        if (!config.getConfig().isList(crate.getCrateName() + REWARDS_PATH)) {
            Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.editor_section_format"), crate));
            return null;
        }
        RewardEditor editor = new RewardEditor(
                plugin, crate, config, config.getConfig().getStringList(crate.getCrateName() + REWARDS_PATH));
        editor.show(player);
        return editor;
    }

    /** The crate file that defines {@code crateName}, or {@code null}. */
    static Config findConfig(CorePlugin plugin, String crateName) {
        Collection<Config> configs = CorePlugin.getJavaPluginComponent()
                .getConfigManagerComponent()
                .getConfigsStartingWith(ConfigConstants.CONFIG_CRATE_STORE_SEARCH_INDEX);
        for (Config config : configs) {
            if (config.getConfig() != null && config.getConfig().isConfigurationSection(crateName)) {
                return config;
            }
        }
        return null;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public List<String> getLines() {
        return Collections.unmodifiableList(lines);
    }

    boolean isChanged() {
        return changed;
    }

    void show(Player player) {
        if (inventory == null) {
            inventory = Bukkit.createInventory(this, 54, ChatColor.DARK_GRAY + "Edit " + crateName);
        }
        render();
        player.openInventory(inventory);
    }

    private int pages() {
        return Math.max(1, (lines.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    void render() {
        inventory.clear();
        page = Math.min(page, pages() - 1);
        double total = 0;
        for (String line : lines) {
            RewardImpl reward = new RewardImpl(line);
            if (!reward.isConstant()) {
                total += reward.getChance();
            }
        }
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            int index = page * PAGE_SIZE + slot;
            if (index >= lines.size()) {
                break;
            }
            inventory.setItem(slot, icon(lines.get(index), total));
        }
        if (page > 0) {
            inventory.setItem(PREVIOUS, button(Mat.ARROW, "&ePrevious page"));
        }
        if (page < pages() - 1) {
            inventory.setItem(NEXT, button(Mat.ARROW, "&eNext page"));
        }
        inventory.setItem(
                SAVE,
                button(Mat.LIME_WOOL, "&aSave", "&7Writes the rewards to the crate file", "&7and reloads the plugin."));
        inventory.setItem(DISCARD, button(Mat.RED_WOOL, "&cDiscard", "&7Closes without saving."));
        inventory.setItem(
                INFO,
                button(
                        Mat.BOOK,
                        "&e" + crateName + " &7(" + lines.size() + " rewards, page " + (page + 1) + "/" + pages() + ")",
                        "&7Left / right click: chance +1 / -1",
                        "&7Shift + left / right click: chance +10 / -10",
                        "&7Drop key (Q): remove the reward",
                        "&7Click an item in your inventory to add it",
                        changed ? "&6Not saved yet." : "&7No changes."));
    }

    private ItemStack icon(String line, double total) {
        RewardImpl reward = new RewardImpl(line);
        ItemStack display = null;
        try {
            display = reward.getDisplayItem();
        } catch (RuntimeException e) {
            // A reward without a display item: shown as paper below.
        }
        if (display == null || display.getType() == Material.AIR) {
            display = new ItemStack(Mat.PAPER.toMaterial());
        }
        List<String> lore = new ArrayList<>();
        lore.add("&8" + shorten(line));
        if (reward.isConstant()) {
            lore.add("&bAlways given");
        } else {
            double percent = total > 0 ? reward.getChance() * 100 / total : 0;
            lore.add(String.format(Locale.ROOT, "&7Chance: &f%s &7(%.2f%%)", format(reward.getChance()), percent));
        }
        return ItemBuilder.of(display.clone()).lore(lore).asItemStack();
    }

    private static String shorten(String line) {
        return line.length() <= 60 ? line : line.substring(0, 57) + "...";
    }

    private static ItemStack button(Mat material, String name, String... lore) {
        return ItemBuilder.of(material.toItemStack())
                .displayName(name)
                .lore(lore)
                .asItemStack();
    }

    /** Inventories must not be closed inside their own click event: close on the next tick. */
    private void closeLater(Player player) {
        Scheduler.run(plugin, player, () -> {
            if (com.hazebyte.crate.cratereloaded.compat.InventoryViews.getTopInventory(player.getOpenInventory())
                            .getHolder()
                    == this) {
                player.closeInventory();
            }
        });
    }

    /** Handles a click anywhere in the editor's window. */
    void onClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int raw = event.getRawSlot();
        if (raw < 0) {
            return;
        }
        if (raw >= inventory.getSize()) { // the player's own inventory
            ItemStack item = event.getCurrentItem();
            if (item != null && item.getType() != Material.AIR) {
                lines.add(itemLine(item));
                changed = true;
                page = pages() - 1;
                render();
            }
            return;
        }
        switch (raw) {
            case PREVIOUS:
                if (page > 0) {
                    page--;
                    render();
                }
                return;
            case NEXT:
                if (page < pages() - 1) {
                    page++;
                    render();
                }
                return;
            case SAVE:
                finished = true;
                closeLater(player);
                if (save()) {
                    Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.editor_saved"), crate));
                    Scheduler.run(plugin, plugin::reloadAll);
                } else {
                    Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.editor_save_failed"), crate));
                }
                return;
            case DISCARD:
                finished = true;
                closeLater(player);
                return;
            default:
                break;
        }
        int index = page * PAGE_SIZE + raw;
        if (raw >= PAGE_SIZE || index >= lines.size()) {
            return;
        }
        switch (event.getClick()) {
            case LEFT:
                changeChance(index, 1);
                break;
            case RIGHT:
                changeChance(index, -1);
                break;
            case SHIFT_LEFT:
                changeChance(index, 10);
                break;
            case SHIFT_RIGHT:
                changeChance(index, -10);
                break;
            case DROP:
            case CONTROL_DROP:
                lines.remove(index);
                changed = true;
                break;
            default:
                return;
        }
        render();
    }

    void onClose(Player player) {
        if (!finished && changed) {
            Messenger.tell(player, CustomFormat.format(CrateAPI.getMessage("core.editor_not_saved"), crate));
        }
        finished = true;
    }

    void changeChance(int index, double delta) {
        String line = lines.get(index);
        double chance = Math.max(0, new RewardImpl(line).getChance() + delta);
        lines.set(index, withChance(line, chance));
        changed = true;
    }

    /** Writes the rewards to the crate's file. */
    boolean save() {
        config.getConfig().set(crateName + REWARDS_PATH, new ArrayList<>(lines));
        try {
            config.saveConfig();
            changed = false;
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save the rewards of " + crateName, e);
            return false;
        }
    }

    /** The line with its {@code chance:()} set, or added if it had none. */
    static String withChance(String line, double chance) {
        Matcher matcher = CHANCE.matcher(line);
        String tag = "chance:(" + format(chance) + ")";
        if (matcher.find()) {
            return line.substring(0, matcher.start()) + tag + line.substring(matcher.end());
        }
        String trimmed = line.trim();
        return trimmed.isEmpty() ? tag : trimmed + ", " + tag;
    }

    /** A reward line that gives this item, with chance 1. */
    static String itemLine(ItemStack item) {
        return "item:(" + ItemParser.serialize(item) + "), chance:(1)";
    }

    static String format(double chance) {
        return new BigDecimal(String.valueOf(chance)).stripTrailingZeros().toPlainString();
    }

    /** Sends clicks and closes in editor windows to their editor. */
    public static final class EditorListener implements Listener {

        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(InventoryClickEvent event) {
            if (event.getInventory().getHolder() instanceof RewardEditor) {
                ((RewardEditor) event.getInventory().getHolder()).onClick(event);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onClose(InventoryCloseEvent event) {
            if (event.getInventory().getHolder() instanceof RewardEditor && event.getPlayer() instanceof Player) {
                ((RewardEditor) event.getInventory().getHolder()).onClose((Player) event.getPlayer());
            }
        }
    }
}
