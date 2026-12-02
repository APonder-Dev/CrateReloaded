package com.hazebyte.crate.cratereloaded.provider.holographic.hd2;

import com.gmail.filoghost.holographicdisplays.api.HologramsAPI;
import com.hazebyte.crate.cratereloaded.provider.holographic.HologramProvider;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * HolographicDisplays 2.x ({@code com.gmail.filoghost.holographicdisplays.api}), used by 1.8 - 1.19 servers. Restored
 * from the original CrateReloaded. HologramProviderSelector uses it when the installed HolographicDisplays has this
 * API.
 */
public class HD2Provider implements HologramProvider<HD2Hologram> {

    public static final String API_CLASS = "com.gmail.filoghost.holographicdisplays.api.HologramsAPI";
    private static final String DEPENDENCY = "HolographicDisplays";
    private final JavaPlugin plugin;

    public HD2Provider(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Optional<HD2Hologram> createHologram(Location location) {
        return Optional.of(new HD2Hologram(plugin, location));
    }

    @Override
    public void removeHologram(HD2Hologram hologram) {
        hologram.delete();
    }

    @Override
    public void removeAll() {
        getHolograms().ifPresent(list -> list.forEach(HD2Hologram::delete));
    }

    @Override
    public Optional<Collection<HD2Hologram>> getHolograms() {
        return Optional.of(HologramsAPI.getHolograms(plugin).stream()
                .filter(hologram -> !hologram.isDeleted())
                .map(HD2Hologram::new)
                .collect(Collectors.toList()));
    }

    @Override
    public Optional<Collection<HD2Hologram>> getHolograms(Location location) {
        return Optional.of(HologramsAPI.getHolograms(plugin).stream()
                .filter(hologram -> !hologram.isDeleted())
                .filter(hologram -> hologram.getLocation().getWorld().equals(location.getWorld()))
                .filter(hologram -> hologram.getLocation().distance(location) < 1)
                .map(HD2Hologram::new)
                .collect(Collectors.toList()));
    }

    @Override
    public String getName() {
        return DEPENDENCY;
    }
}
