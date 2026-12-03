package com.hazebyte.crate.cratereloaded.provider.holographic.hd3;

import com.hazebyte.crate.cratereloaded.provider.holographic.HologramWrapper;
import com.hazebyte.crate.cratereloaded.provider.holographic.VisibilityAPI;
import me.filoghost.holographicdisplays.api.hologram.Hologram;
import me.filoghost.holographicdisplays.api.hologram.VisibilitySettings;
import me.filoghost.holographicdisplays.api.hologram.VisibilitySettings.Visibility;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A HolographicDisplays 3.x hologram. */
public class HD3Hologram implements HologramWrapper {

    private final Hologram hologram;
    private final VisibilityAPI visibility;
    /** HolographicDisplays 3 doesn't record when a hologram was made. */
    private final long createdAt = System.currentTimeMillis();

    public HD3Hologram(Hologram hologram) {
        this.hologram = hologram;
        this.visibility = new HD3Visibility(hologram.getVisibilitySettings());
    }

    @Override
    public void addItemLine(ItemStack item) {
        hologram.getLines().appendItem(item);
    }

    @Override
    public void addTextLine(String text) {
        hologram.getLines().appendText(text);
    }

    @Override
    public void clearLines() {
        hologram.getLines().clear();
    }

    @Override
    public void delete() {
        hologram.delete();
    }

    @Override
    public long getCreationTimestamp() {
        return createdAt;
    }

    @Override
    public double getHeight() {
        return hologram.getLines().getHeight();
    }

    @Override
    public void getLine(int index) {
        // Not used by CrateReloaded (same as the other providers).
    }

    @Override
    public Location getLocation() {
        return hologram.getPosition().toLocation();
    }

    @Override
    public VisibilityAPI getVisibilityManager() {
        return visibility;
    }

    @Override
    public World getWorld() {
        return hologram.getPosition().getWorldIfLoaded();
    }

    @Override
    public double getX() {
        return hologram.getPosition().getX();
    }

    @Override
    public double getY() {
        return hologram.getPosition().getY();
    }

    @Override
    public double getZ() {
        return hologram.getPosition().getZ();
    }

    @Override
    public void insertItemLine(int index, ItemStack item) {
        hologram.getLines().insertItem(index, item);
    }

    @Override
    public void insertTextLine(int index, String text) {
        hologram.getLines().insertText(index, text);
    }

    @Override
    public void setTextLine(int index, String text) {
        Object line = hologram.getLines().get(index);
        if (line instanceof me.filoghost.holographicdisplays.api.hologram.line.TextHologramLine) {
            ((me.filoghost.holographicdisplays.api.hologram.line.TextHologramLine) line).setText(text);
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
        hologram.getLines().remove(index);
    }

    @Override
    public int size() {
        return hologram.getLines().size();
    }

    @Override
    public void teleport(Location location) {
        hologram.setPosition(location);
    }

    @Override
    public void teleport(World world, double x, double y, double z) {
        hologram.setPosition(world, x, y, z);
    }

    /** Maps the show/hide calls onto HolographicDisplays 3's global and per-player visibility. */
    private static final class HD3Visibility implements VisibilityAPI {
        private final VisibilitySettings settings;

        HD3Visibility(VisibilitySettings settings) {
            this.settings = settings;
        }

        @Override
        public void hideTo(Player player) {
            settings.setIndividualVisibility(player, Visibility.HIDDEN);
        }

        @Override
        public boolean isVisibleByDefault() {
            return settings.getGlobalVisibility() == Visibility.VISIBLE;
        }

        @Override
        public void setVisibleByDefault(boolean visibleByDefault) {
            settings.setGlobalVisibility(visibleByDefault ? Visibility.VISIBLE : Visibility.HIDDEN);
        }

        @Override
        public boolean isVisibleTo(Player player) {
            return settings.isVisibleTo(player);
        }

        @Override
        public void resetVisibility(Player player) {
            settings.removeIndividualVisibility(player);
        }

        @Override
        public void resetVisibilityAll() {
            settings.clearIndividualVisibilities();
        }

        @Override
        public void showTo(Player player) {
            settings.setIndividualVisibility(player, Visibility.VISIBLE);
        }
    }
}
