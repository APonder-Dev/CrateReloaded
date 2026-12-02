package com.hazebyte.crate.cratereloaded.provider.holographic.hd3;

import com.hazebyte.crate.cratereloaded.provider.holographic.HologramProvider;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;
import me.filoghost.holographicdisplays.api.HolographicDisplaysAPI;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * HolographicDisplays 3.x ({@code me.filoghost.holographicdisplays.api}). HologramProviderSelector uses it when the
 * installed HolographicDisplays has this API.
 */
public class HD3Provider implements HologramProvider<HD3Hologram> {

    public static final String API_CLASS = "me.filoghost.holographicdisplays.api.HolographicDisplaysAPI";
    private static final String DEPENDENCY = "HolographicDisplays";
    private final HolographicDisplaysAPI api;

    public HD3Provider(JavaPlugin plugin) {
        this.api = HolographicDisplaysAPI.get(plugin);
    }

    @Override
    public Optional<HD3Hologram> createHologram(Location location) {
        return Optional.of(new HD3Hologram(api.createHologram(location)));
    }

    @Override
    public void removeHologram(HD3Hologram hologram) {
        hologram.delete();
    }

    @Override
    public void removeAll() {
        getHolograms().ifPresent(list -> list.forEach(HD3Hologram::delete));
    }

    @Override
    public Optional<Collection<HD3Hologram>> getHolograms() {
        return Optional.of(api.getHolograms().stream()
                .filter(hologram -> !hologram.isDeleted())
                .map(HD3Hologram::new)
                .collect(Collectors.toList()));
    }

    @Override
    public Optional<Collection<HD3Hologram>> getHolograms(Location location) {
        return Optional.of(api.getHolograms().stream()
                .filter(hologram -> !hologram.isDeleted())
                .filter(hologram -> hologram.getPosition().isInSameWorld(location))
                .filter(hologram -> hologram.getPosition().distance(location) < 1)
                .map(HD3Hologram::new)
                .collect(Collectors.toList()));
    }

    @Override
    public String getName() {
        return DEPENDENCY;
    }
}
