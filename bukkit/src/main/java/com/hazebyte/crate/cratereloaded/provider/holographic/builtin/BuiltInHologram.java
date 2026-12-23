package com.hazebyte.crate.cratereloaded.provider.holographic.builtin;

import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.provider.holographic.HologramWrapper;
import com.hazebyte.crate.cratereloaded.provider.holographic.VisibilityAPI;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

/**
 * A crate hologram without a hologram plugin: one text display entity (Minecraft 1.19.4+) showing every line.
 *
 * <p>The entity is never saved with the world ({@code setPersistent(false)}), so a crash or restart can't leave a
 * copy behind. The server drops such entities when their chunk unloads, so {@link BuiltInHologramProvider} spawns
 * it again when the chunk loads. Lines are kept here and the whole text is written to the entity on each change.
 * On Folia every entity change runs on the thread of the region that owns the hologram.
 */
public class BuiltInHologram implements HologramWrapper {

    /** Height of one line of text at the default scale, in blocks. */
    static final double LINE_HEIGHT = 0.25;

    /** Wide enough that crate lines are never wrapped (the default wraps at 200 pixels). */
    private static final int LINE_WIDTH = 1000;

    private static final Color TRANSPARENT = Color.fromARGB(0, 0, 0, 0);

    private final Plugin plugin;
    /** Changed on the server or global thread, read from region threads on Folia. */
    private final List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();

    private final long created = System.currentTimeMillis();

    /** Where the top line is, as for the other hologram plugins. */
    private volatile Location top;

    private volatile TextDisplay entity;

    /** Where the entity was spawned; its tasks run in that region. */
    private volatile Location spawnedAt;

    private volatile boolean deleted;

    BuiltInHologram(Plugin plugin, Location top) {
        this.plugin = plugin;
        this.top = top.clone();
    }

    /** Where the entity stands: text displays grow upwards from their position, so below the last line. */
    Location entityLocation() {
        return top.clone().subtract(0, lines.size() * LINE_HEIGHT, 0);
    }

    /** The text of all lines, one per line, with {@code &} colour codes translated. */
    String text() {
        List<String> translated = new ArrayList<>(lines.size());
        for (String line : lines) {
            translated.add(ChatColor.translateAlternateColorCodes('&', line == null ? "" : line));
        }
        return String.join("\n", translated);
    }

    TextDisplay getEntity() {
        return entity;
    }

    /** Whether the hologram's chunk is loaded but its entity is missing (dropped with an unload, or not spawned). */
    boolean needsSpawn() {
        TextDisplay current = entity;
        return !deleted && (current == null || !current.isValid());
    }

    /** Spawns the entity if its chunk is loaded and it isn't there yet. Runs at the hologram's location. */
    void spawnIfLoaded() {
        Location planned = entityLocation();
        if (deleted || planned.getWorld() == null) {
            return;
        }
        runAt(planned, () -> {
            // Lines may have been added since this was scheduled: spawn where the hologram is now.
            Location at = entityLocation();
            World world = at.getWorld();
            if (!needsSpawn() || world == null) {
                return;
            }
            if (!Scheduler.ownsLocation(at)) {
                spawnIfLoaded(); // moved to another region (Folia)
                return;
            }
            if (!world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                return;
            }
            TextDisplay display = world.spawn(at, TextDisplay.class);
            display.setPersistent(false);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBackgroundColor(TRANSPARENT);
            display.setLineWidth(LINE_WIDTH);
            display.setShadowed(true);
            display.setText(text());
            if (deleted) {
                display.remove();
            } else {
                spawnedAt = at;
                entity = display;
            }
        });
    }

    /**
     * Writes the current text to the entity, if it is there. When the hologram moved (lines added or removed, or a
     * teleport) the entity is replaced instead of teleported: Folia doesn't allow teleporting from region tasks.
     */
    private void update() {
        TextDisplay display = entity;
        Location at = spawnedAt;
        if (display == null || at == null) {
            return;
        }
        runAt(at, () -> {
            if (!display.isValid() || entity != display) {
                return;
            }
            if (samePosition(at, entityLocation())) {
                display.setText(text());
            } else {
                entity = null;
                display.remove();
                spawnIfLoaded();
            }
        });
    }

    private static boolean samePosition(Location a, Location b) {
        return a.getWorld() == b.getWorld() && a.distanceSquared(b) < 1.0E-6;
    }

    /** Runs now when this thread owns the location (always outside Folia), otherwise on the owning region. */
    private void runAt(Location location, Runnable task) {
        if (Scheduler.isFolia() && !plugin.isEnabled()) {
            // Folia disables plugins on its shutdown thread, after the regions are gone, and touching an entity there
            // throws. The entities are never saved, so they go with the server.
            return;
        }
        if (Scheduler.ownsLocation(location)) {
            task.run();
        } else if (plugin.isEnabled()) {
            Scheduler.run(plugin, location, task);
        }
    }

    private static String itemText(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        return item.getType().name().toLowerCase().replace('_', ' ');
    }

    @Override
    public void addItemLine(ItemStack item) {
        // A text display can't show an item: show the item's name instead.
        addTextLine(itemText(item));
    }

    @Override
    public void addTextLine(String text) {
        lines.add(text);
        update();
    }

    @Override
    public void clearLines() {
        lines.clear();
        update();
    }

    @Override
    public void delete() {
        if (deleted) {
            return;
        }
        deleted = true;
        TextDisplay display = entity;
        Location at = spawnedAt;
        entity = null;
        if (display != null && at != null) {
            runAt(at, display::remove);
        }
    }

    @Override
    public long getCreationTimestamp() {
        return created;
    }

    @Override
    public double getHeight() {
        return lines.size() * LINE_HEIGHT;
    }

    @Override
    public void getLine(int index) {
        // Not used by CrateReloaded.
    }

    @Override
    public Location getLocation() {
        return top.clone();
    }

    @Override
    public VisibilityAPI getVisibilityManager() {
        return null;
    }

    @Override
    public World getWorld() {
        return top.getWorld();
    }

    @Override
    public double getX() {
        return top.getX();
    }

    @Override
    public double getY() {
        return top.getY();
    }

    @Override
    public double getZ() {
        return top.getZ();
    }

    @Override
    public void insertItemLine(int index, ItemStack item) {
        insertTextLine(index, itemText(item));
    }

    @Override
    public void insertTextLine(int index, String text) {
        lines.add(Math.max(0, Math.min(index, lines.size())), text);
        update();
    }

    @Override
    public void setTextLine(int index, String text) {
        if (index < 0 || index >= lines.size()) {
            return;
        }
        if (text != null && text.equals(lines.get(index))) {
            return;
        }
        lines.set(index, text);
        update();
    }

    @Override
    public boolean isDeleted() {
        return deleted;
    }

    @Override
    public void removeLine(int index) {
        if (index >= 0 && index < lines.size()) {
            lines.remove(index);
            update();
        }
    }

    @Override
    public int size() {
        return lines.size();
    }

    @Override
    public void teleport(Location location) {
        top = location.clone();
        update();
    }

    @Override
    public void teleport(World world, double x, double y, double z) {
        teleport(new Location(world, x, y, z));
    }

    /** Chunk coordinates of the entity's position, to match chunk loads. */
    int chunkX() {
        return entityLocation().getBlockX() >> 4;
    }

    int chunkZ() {
        return entityLocation().getBlockZ() >> 4;
    }
}
