package com.hazebyte.crate.cratereloaded.crate.npc;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.api.crate.CrateType;
import com.hazebyte.crate.api.crate.NpcCrateRegistrar;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Crates bound to NPCs, saved in {@code npcs.yml} as NPC unique id to crate names:
 *
 * <pre>
 * npcs:
 *   7c9a...-uuid:
 *   - FoodKey
 * </pre>
 *
 * <p>Crate names are resolved when used, so a crate that is renamed or removed from the configuration simply stops
 * showing up, and comes back if it is added again. Runs on the main thread, like block crates.</p>
 */
public class NpcCrateHandler implements NpcCrateRegistrar {

    public static final String FILE_NAME = "npcs.yml";
    static final String ROOT = "npcs";

    /** The old CrateReloadedNPC add-on's data, imported once when {@code npcs.yml} doesn't exist yet. */
    static final String ADDON_FOLDER = "CrateReloadedNPC";

    static final String ADDON_FILE = "store.yml";
    private static final String ADDON_ROOT = "data";
    /** The add-on saved a serialized object; its class tag can't be read without the add-on, so it is dropped. */
    private static final Pattern ADDON_CLASS_TAG = Pattern.compile("(?m)^\\s*==:.*$");

    private final Supplier<CrateRegistrar> crates;
    private final File file;
    private final Logger logger;
    private final Map<UUID, Set<String>> bindings = new LinkedHashMap<>();
    private boolean available;

    /**
     * @param importAddon whether to import the add-on's data when {@code npcs.yml} doesn't exist yet. False while the
     *     add-on is still installed, since it keeps changing its own file: the import then happens on the first start
     *     without it.
     */
    public NpcCrateHandler(Supplier<CrateRegistrar> crates, File dataFolder, Logger logger, boolean importAddon) {
        this.crates = crates;
        this.file = new File(dataFolder, FILE_NAME);
        this.logger = logger;
        load(dataFolder, importAddon);
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    private void load(File dataFolder, boolean importAddon) {
        if (file.exists()) {
            readInto(YamlConfiguration.loadConfiguration(file).getConfigurationSection(ROOT), FILE_NAME);
            return;
        }
        File addon = new File(new File(dataFolder.getParentFile(), ADDON_FOLDER), ADDON_FILE);
        if (importAddon && addon.isFile()) {
            importAddon(addon);
        }
    }

    private void importAddon(File addon) {
        try {
            String text = new String(Files.readAllBytes(addon.toPath()), StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(ADDON_CLASS_TAG.matcher(text).replaceAll(""));
            readInto(yaml.getConfigurationSection(ADDON_ROOT), addon.getPath());
        } catch (IOException | InvalidConfigurationException e) {
            logger.log(Level.WARNING, "Could not import NPC crates from " + addon.getPath(), e);
            return;
        }
        if (!bindings.isEmpty() && save()) {
            logger.info(String.format(
                    "Imported %d NPC crate binding(s) from %s into %s. The CrateReloadedNPC add-on is no longer needed.",
                    bindings.size(), addon.getPath(), FILE_NAME));
        }
    }

    private void readInto(ConfigurationSection section, String source) {
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            UUID npc;
            try {
                npc = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                logger.warning(String.format("Skipping '%s' in %s: not an NPC unique id.", key, source));
                continue;
            }
            Set<String> names = new LinkedHashSet<>();
            for (String name : section.getStringList(key)) {
                if (name != null && !name.trim().isEmpty()) {
                    names.add(name.trim());
                }
            }
            if (!names.isEmpty()) {
                bindings.put(npc, names);
            }
        }
    }

    @Override
    public boolean setCrate(UUID npc, Crate crate) {
        return setCrate(npc, crate, true);
    }

    @Override
    public boolean setCrate(UUID npc, Crate crate, boolean save) {
        if (npc == null || crate == null || crate.getType() != CrateType.KEY || hasCrate(npc, crate)) {
            return false;
        }
        bindings.computeIfAbsent(npc, key -> new LinkedHashSet<>()).add(crate.getCrateName());
        return !save || save();
    }

    @Override
    public boolean removeCrate(UUID npc, Crate crate) {
        return removeCrate(npc, crate, true);
    }

    @Override
    public boolean removeCrate(UUID npc, Crate crate, boolean save) {
        if (npc == null || crate == null) {
            return false;
        }
        Set<String> names = bindings.get(npc);
        if (names == null || !names.removeIf(name -> name.equalsIgnoreCase(crate.getCrateName()))) {
            return false;
        }
        if (names.isEmpty()) {
            bindings.remove(npc);
        }
        return !save || save();
    }

    @Override
    public int removeAll(UUID npc) {
        Set<String> removed = bindings.remove(npc);
        if (removed == null) {
            return 0;
        }
        save();
        return removed.size();
    }

    @Override
    public boolean save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options()
                .header("Crates bound to NPCs: NPC unique id -> crate names. Change them in game with\n"
                        + "/crate set npc <crate> [npc id] and /crate remove npc <crate> [npc id].");
        for (Map.Entry<UUID, Set<String>> entry : bindings.entrySet()) {
            yaml.set(ROOT + "." + entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        if (bindings.isEmpty()) {
            yaml.createSection(ROOT);
        }
        try {
            yaml.save(file);
            return true;
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save " + file.getPath(), e);
            return false;
        }
    }

    @Override
    public List<Crate> getCrates(UUID npc) {
        Set<String> names = bindings.get(npc);
        if (names == null) {
            return Collections.emptyList();
        }
        CrateRegistrar registrar = crates.get();
        return names.stream().map(registrar::getCrate).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public boolean hasCrate(UUID npc, Crate crate) {
        Set<String> names = bindings.get(npc);
        return crate != null && names != null && names.stream().anyMatch(crate.getCrateName()::equalsIgnoreCase);
    }

    @Override
    public boolean hasCrates(UUID npc) {
        return !getCrates(npc).isEmpty();
    }

    @Override
    public Set<UUID> getNpcs() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(bindings.keySet()));
    }
}
