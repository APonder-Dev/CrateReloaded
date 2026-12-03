package com.hazebyte.crate.cratereloaded.provider.holographic.hd2;

import com.gmail.filoghost.holographicdisplays.api.Hologram;
import com.gmail.filoghost.holographicdisplays.api.HologramsAPI;
import com.gmail.filoghost.holographicdisplays.api.VisibilityManager;
import com.hazebyte.crate.cratereloaded.provider.holographic.HologramWrapper;
import com.hazebyte.crate.cratereloaded.provider.holographic.VisibilityAPI;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** A HolographicDisplays 2.x hologram. */
public class HD2Hologram implements HologramWrapper {

    private final Hologram hologram;
    private final VisibilityAPI visibility;

    public HD2Hologram(JavaPlugin plugin, Location location) {
        this(HologramsAPI.createHologram(plugin, location));
    }

    public HD2Hologram(Hologram hologram) {
        this.hologram = hologram;
        this.visibility = new Visibility(hologram.getVisibilityManager());
    }

    @Override
    public void addItemLine(ItemStack item) {
        hologram.appendItemLine(item);
    }

    @Override
    public void addTextLine(String text) {
        hologram.appendTextLine(text);
    }

    @Override
    public void clearLines() {
        hologram.clearLines();
    }

    @Override
    public void delete() {
        hologram.delete();
    }

    @Override
    public long getCreationTimestamp() {
        return hologram.getCreationTimestamp();
    }

    @Override
    public double getHeight() {
        return hologram.getHeight();
    }

    @Override
    public void getLine(int index) {
        // Not used by CrateReloaded (same as the other providers).
    }

    @Override
    public Location getLocation() {
        return hologram.getLocation();
    }

    @Override
    public VisibilityAPI getVisibilityManager() {
        return visibility;
    }

    @Override
    public World getWorld() {
        return hologram.getWorld();
    }

    @Override
    public double getX() {
        return hologram.getX();
    }

    @Override
    public double getY() {
        return hologram.getY();
    }

    @Override
    public double getZ() {
        return hologram.getZ();
    }

    @Override
    public void insertItemLine(int index, ItemStack item) {
        hologram.insertItemLine(index, item);
    }

    @Override
    public void insertTextLine(int index, String text) {
        hologram.insertTextLine(index, text);
    }

    @Override
    public void setTextLine(int index, String text) {
        com.gmail.filoghost.holographicdisplays.api.line.HologramLine line = hologram.getLine(index);
        if (line instanceof com.gmail.filoghost.holographicdisplays.api.line.TextLine) {
            ((com.gmail.filoghost.holographicdisplays.api.line.TextLine) line).setText(text);
        } else {
            HologramWrapper.super.setTextLine(index, text);
        }
    }

    @Override
    public boolean isDeleted() {
        return hologram.isDeleted();
    }

    @Override
    public void removeLine(int index) {
        hologram.removeLine(index);
    }

    @Override
    public int size() {
        return hologram.size();
    }

    @Override
    public void teleport(Location location) {
        hologram.teleport(location);
    }

    @Override
    public void teleport(World world, double x, double y, double z) {
        hologram.teleport(world, x, y, z);
    }

    private static final class Visibility implements VisibilityAPI {
        private final VisibilityManager manager;

        Visibility(VisibilityManager manager) {
            this.manager = manager;
        }

        @Override
        public void hideTo(Player player) {
            manager.hideTo(player);
        }

        @Override
        public boolean isVisibleByDefault() {
            return manager.isVisibleByDefault();
        }

        @Override
        public void setVisibleByDefault(boolean visibleByDefault) {
            manager.setVisibleByDefault(visibleByDefault);
        }

        @Override
        public boolean isVisibleTo(Player player) {
            return manager.isVisibleTo(player);
        }

        @Override
        public void resetVisibility(Player player) {
            manager.resetVisibility(player);
        }

        @Override
        public void resetVisibilityAll() {
            manager.resetVisibilityAll();
        }

        @Override
        public void showTo(Player player) {
            manager.showTo(player);
        }
    }
}
