package com.hazebyte.crate.cratereloaded.provider.holographic.builtin;

import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.provider.holographic.HologramProvider;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Crate holograms without a hologram plugin, as text display entities (Minecraft 1.19.4+).
 *
 * <p>Used when {@code hologram-plugin} is {@code BuiltIn}, or when the configured hologram plugin isn't available
 * and no other one is installed. The entities are never saved with the world; a check every two seconds spawns the
 * ones whose chunk is loaded but whose entity is missing (after the chunk unloaded and loaded again, for example).
 * Only loaded by name, after {@code HologramProviderSelector} found text displays: older servers lack them.
 */
public class BuiltInHologramProvider implements HologramProvider<BuiltInHologram> {

    public static final String NAME = "BuiltIn";

    /** How often missing entities are spawned again, in ticks. */
    static final long RESPAWN_PERIOD = 40L;

    private final JavaPlugin plugin;
    private final List<BuiltInHologram> holograms = new CopyOnWriteArrayList<>();
    private Scheduler.Task respawnTask;

    public BuiltInHologramProvider(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Optional<BuiltInHologram> createHologram(Location location) {
        if (location == null || location.getWorld() == null) {
            return Optional.empty();
        }
        BuiltInHologram hologram = new BuiltInHologram(plugin, location);
        holograms.add(hologram);
        startRespawnTask();
        hologram.spawnIfLoaded();
        return Optional.of(hologram);
    }

    private synchronized void startRespawnTask() {
        if (respawnTask == null && plugin.isEnabled()) {
            respawnTask = Scheduler.runTimer(plugin, this::respawnMissing, RESPAWN_PERIOD, RESPAWN_PERIOD);
        }
    }

    /** Spawns the entities of holograms whose chunk is loaded but whose entity is gone. */
    void respawnMissing() {
        for (BuiltInHologram hologram : holograms) {
            if (hologram.isDeleted()) {
                holograms.remove(hologram);
                continue;
            }
            World world = hologram.getWorld();
            if (hologram.needsSpawn() && world != null && world.isChunkLoaded(hologram.chunkX(), hologram.chunkZ())) {
                hologram.spawnIfLoaded();
            }
        }
    }

    @Override
    public void removeHologram(BuiltInHologram hologram) {
        hologram.delete();
        holograms.remove(hologram);
    }

    @Override
    public synchronized void removeAll() {
        for (BuiltInHologram hologram : holograms) {
            hologram.delete();
        }
        holograms.clear();
        if (respawnTask != null) {
            respawnTask.cancel();
            respawnTask = null;
        }
    }

    @Override
    public Optional<Collection<BuiltInHologram>> getHolograms() {
        List<BuiltInHologram> live = new ArrayList<>();
        for (BuiltInHologram hologram : holograms) {
            if (!hologram.isDeleted()) {
                live.add(hologram);
            }
        }
        return Optional.of(live);
    }

    @Override
    public Optional<Collection<BuiltInHologram>> getHolograms(Location location) {
        return Optional.of(holograms.stream()
                .filter(hologram -> !hologram.isDeleted())
                .filter(hologram ->
                        hologram.getWorld() != null && hologram.getWorld().equals(location.getWorld()))
                .filter(hologram -> hologram.getLocation().distance(location) < 1)
                .collect(Collectors.toList()));
    }

    @Override
    public String getName() {
        return NAME;
    }
}
