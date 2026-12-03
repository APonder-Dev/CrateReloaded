package com.hazebyte.crate.cratereloaded.crate.animation;

import com.hazebyte.crate.api.crate.AnimationType;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.api.effect.Category;
import com.hazebyte.crate.api.exception.AnimationException;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.compat.InventoryViews;
import com.hazebyte.crate.cratereloaded.compat.ScheduledRunnable;
import com.hazebyte.crate.cratereloaded.component.PluginSettingComponent;
import com.hazebyte.crate.cratereloaded.crate.OpeningLedger;
import com.hazebyte.crate.cratereloaded.menu.Size;
import com.hazebyte.crate.cratereloaded.model.CrateImpl;
import com.hazebyte.crate.cratereloaded.util.PlayerUtil;
import com.hazebyte.crate.cratereloaded.util.item.ItemUtil;
import com.hazebyte.crate.utils.NumberGenerator;
import com.hazebyte.util.Mat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/** Created by willi on 3/10/2017. */
public abstract class Animation {

    // Backs the open() re-entrancy guard; shared across all Animation instances
    protected static final Set<String> players = ConcurrentHashMap.newKeySet();
    private static final List<Mat> panes = new ArrayList<>();
    protected CrateImpl crate;
    protected AnimationType type;
    protected int length;
    protected Size size;
    protected int numberOfPrizes;
    private final ItemStack item;
    protected Ending ending;
    protected boolean isDisabled = false; // this is not per animation. this is a instance

    static {
        for (Mat mat : Mat.values()) {
            if (mat.name().contains("LIGHT_GRAY_STAINED_GLASS")) {
                continue;
            }
            if (mat.name().contains("STAINED_GLASS_PANE")) {
                panes.add(mat);
            }
        }
    }

    public Animation(Crate crate, PluginSettingComponent settings) {
        this.crate = (CrateImpl) crate;
        this.length = 160;
        this.item = settings.getCrateAnimationShuffleDisplay();
        this.size = Size.THREE_LINE;
        AnimationMenuListener.getInstance().register(CorePlugin.getPlugin());
        checkTicks();
        setDefault();
    }

    public Animation(Crate crate, int length, PluginSettingComponent settings) {
        this.crate = (CrateImpl) crate;
        this.length = length;
        this.item = settings.getCrateAnimationShuffleDisplay();
        this.size = Size.THREE_LINE;
        AnimationMenuListener.getInstance().register(CorePlugin.getPlugin());
        checkTicks();
        setDefault();
    }

    public Animation(Crate crate, int length, Size size, PluginSettingComponent settings) {
        this.crate = (CrateImpl) crate;
        this.length = length;
        this.item = settings.getCrateAnimationShuffleDisplay();
        this.size = size;
        AnimationMenuListener.getInstance().register(CorePlugin.getPlugin());
        checkTicks();
        setDefault();
    }

    public void setEnding(Ending ending) {
        this.ending = ending;
    }

    public abstract void setDefault();

    protected void checkTicks() {
        if (this.length < 60) {
            this.length = 60;
            CorePlugin.getPlugin()
                    .getLogger()
                    .info(String.format(
                            "Crate %s must have an animation length greater than %d sec.",
                            crate.getCrateName(), length / 20));
        }
        CorePlugin.getPlugin()
                .getLogger()
                .finer(String.format("Crate %s, Ticks: %s", crate.getCrateName(), this.length));
    }

    public Inventory open(Player player, Location location) {
        String UUID = player.getUniqueId().toString();
        if (players.contains(UUID)) {
            // Reject only if genuinely mid-animation; otherwise the entry is stale, so recover
            if (isViewingAnimation(player)) {
                return null;
            }
            players.remove(UUID);
        }
        players.add(UUID);
        return openCrate(player, location);
    }

    private static boolean isViewingAnimation(Player player) {
        InventoryView view = player.getOpenInventory();
        return view != null
                && InventoryViews.getTopInventory(view) != null
                && InventoryViews.getTopInventory(view).getHolder() instanceof AnimationHolder;
    }

    // Called on plugin disable so cancelled tasks don't leave players flagged mid-animation
    public static void clearTracked() {
        players.clear();
    }

    protected abstract Inventory openCrate(Player player, Location location);

    public void closeCrate(Player player, Location location, Reward reward, int time) {
        closeCrate(player, location, Collections.singletonList(reward), time);
    }

    /**
     * Delivers the animation's result after {@code time} ticks, unless the opening was already settled by
     * {@link OpeningLedger#abort} (player left, plugin disabled): then the prize was already paid out or
     * kept as a claim, and nothing is delivered here (#540).
     */
    public void closeCrate(Player player, Location location, List<Reward> rewards, int time) {
        final Crate crate = this.crate;

        new ScheduledRunnable() {
            @Override
            protected org.bukkit.entity.Entity owner() {
                return player;
            }

            @Override
            public void run() {
                List<Reward> extras = openingExtras(player);
                boolean deliver = completeOpening(player);
                removePlayerFromOpening(player);
                if (crate == null || !deliver || !player.isOnline()) {
                    if (player.isOnline()) {
                        PlayerUtil.closeInventoryLater(player, 1);
                    }
                    return;
                }

                List<Reward> all = new ArrayList<>(rewards);
                all.addAll(extras); // always:() rewards
                crate.onRewards(player, all, location, (e) -> crate.runEffect(location, Category.END, player));
                PlayerUtil.closeInventoryLater(player, 1);
            }
        }.runTaskLater(CorePlugin.getPlugin(), AnimationTiming.delay(time));
    }

    /** Starts the ledger session for this opening; {@code prize} is paid if the animation can't finish. */
    protected static void beginOpening(Player player, List<Reward> prize) {
        beginOpening(player, prize, Collections.emptyList());
    }

    /** As {@link #beginOpening(Player, List)}, with rewards owed on top of the result ({@code always:()}). */
    protected static void beginOpening(Player player, List<Reward> prize, List<Reward> extras) {
        OpeningLedger ledger = CorePlugin.getPlugin().getOpeningLedger();
        if (ledger != null) {
            ledger.begin(player, prize, extras);
        }
    }

    private static List<Reward> openingExtras(Player player) {
        OpeningLedger ledger = CorePlugin.getPlugin().getOpeningLedger();
        return ledger == null ? Collections.emptyList() : ledger.extras(player.getUniqueId());
    }

    /** @return whether the normal end of the animation should deliver (false if already aborted) */
    private static boolean completeOpening(Player player) {
        OpeningLedger ledger = CorePlugin.getPlugin().getOpeningLedger();
        return ledger == null || ledger.complete(player.getUniqueId());
    }

    /**
     * Settles an interrupted opening (quit, kick, plugin disable) and stops its animation task.
     *
     * @param player the player
     */
    public static void abortOpening(Player player) {
        CorePlugin plugin = CorePlugin.getPlugin();
        OpeningLedger ledger = plugin == null ? null : plugin.getOpeningLedger();
        if (ledger != null) {
            ledger.abort(player.getUniqueId());
        }
        players.remove(player.getUniqueId().toString());
    }

    protected List<Reward> getRewards(Player player) {
        return getRewards(player, (numberOfPrizes + 1));
    }

    protected List<Reward> getRewards(Player player, int amount) {
        return CorePlugin.getJavaPluginComponent()
                .getGenerateCratePrizeComponent()
                .generateCratePrize(crate, player, amount, true, false);
    }

    protected ItemStack getDisplay() {
        ItemStack current = item.clone();
        Mat mat = Mat.from(item.getType());
        if (mat.isGlassPane()) {
            mat = panes.get(NumberGenerator.range(0, panes.size() - 1));
            current = mat.toItemStack();
            ItemUtil.setNameAndLore(current, ItemUtil.getName(item), ItemUtil.getLore(item));
        }
        return current;
    }

    protected boolean isDisplay(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        Mat mat = Mat.from(item);
        if (mat == null) {
            return false;
        }
        return mat.isGlassPane();
    }

    protected Inventory fillEmptySlots(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] == null || isDisplay(contents[i])) {
                contents[i] = getDisplay();
            }
        }
        inventory.setContents(contents);
        return inventory;
    }

    protected void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        String UUID = player.getUniqueId().toString();
        long delay = 1;
        if (players.contains(UUID)) {
            new ScheduledRunnable() {
                @Override
                protected org.bukkit.entity.Entity owner() {
                    return player;
                }

                @Override
                public void run() {
                    // The server closes the inventory on disconnect too; never reopen it for a player who left.
                    if (player.isOnline() && players.contains(UUID)) {
                        player.openInventory(event.getInventory());
                    }
                }
            }.runTaskLater(CorePlugin.getPlugin(), delay);
        }
    }

    public abstract void onDisable(List<Reward> rewards, List<Reward> constant, Player player);

    public abstract void onEnd(Player player, Location location, Reward reward, Inventory inventory);

    public abstract void onEnd(Player player, Location location, List<Reward> reward, Inventory inventory);

    public void onReward(Player player, Location location, Reward reward) {
        closeCrate(player, location, reward, 50);
    }

    public void onReward(Player player, Location location, List<Reward> rewards) {
        // One delivery for the whole list: the ledger session can only be completed once.
        closeCrate(player, location, rewards, 50);
    }

    public abstract AnimationTask task(Inventory inventory, Player player, List<Reward> rewards, Location location);

    public abstract AnimationTask task(AnimationTask task) throws AnimationException;

    public boolean has(Player player) {
        return (players.contains(player.getUniqueId().toString()));
    }

    public int getLength() {
        return length;
    }

    public boolean isDisabled(Player player) {
        return !players.contains(player.getUniqueId().toString());
    }

    public void removePlayerFromOpening(Player player) {
        players.remove(player.getUniqueId().toString());
    }
}
