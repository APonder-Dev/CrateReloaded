package com.hazebyte.crate.cratereloaded.provider;

import com.hazebyte.crate.cratereloaded.provider.holographic.HologramProvider;
import com.hazebyte.crate.cratereloaded.provider.holographic.cmi.CMIProvider;
import com.hazebyte.crate.cratereloaded.provider.holographic.dh.DecentHologramProvider;
import com.hazebyte.crate.cratereloaded.provider.holographic.hd2.HD2Provider;
import com.hazebyte.crate.cratereloaded.provider.holographic.hd3.HD3Provider;
import com.hazebyte.crate.cratereloaded.provider.holographic.none.NoHologramProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class HologramProviderSelector extends ProviderSelector<HologramProvider> {

    public static final String CMI = "CMI";
    public static final String DECENT_HOLOGRAM = "DecentHolograms";
    public static final String FANCY_HOLOGRAMS = "FancyHolograms";
    public static final String HOLOGRAPHIC_DISPLAYS = "HolographicDisplays";

    /** CrateReloaded's own holograms (text displays, Minecraft 1.19.4+): no hologram plugin needed. */
    public static final String BUILT_IN = "BuiltIn";

    private static final String BUILT_IN_PROVIDER_CLASS =
            "com.hazebyte.crate.cratereloaded.provider.holographic.builtin.BuiltInHologramProvider";

    /** Only compiled into the Java 21+ builds; see FancyHologramProvider. */
    private static final String FANCY_PROVIDER_CLASS =
            "com.hazebyte.crate.cratereloaded.provider.holographic.fancy.FancyHologramProvider";

    public static final String NONE = "none";

    /** Tried in this order when the configured hologram plugin is not available. */
    public static final java.util.List<String> FALLBACK_ORDER = java.util.Collections.unmodifiableList(
            java.util.Arrays.asList(DECENT_HOLOGRAM, HOLOGRAPHIC_DISPLAYS, FANCY_HOLOGRAMS, CMI));

    public HologramProviderSelector(JavaPlugin plugin) {
        super(plugin);
        addProvider(CMI, CMIProvider.class, true);
        addProvider(DECENT_HOLOGRAM, DecentHologramProvider.class, true);
        addProvider(HOLOGRAPHIC_DISPLAYS, holographicDisplaysProvider(), true);
        try {
            // Only probed on Java 21+: the class is Java 21 bytecode, and loading it on an older Java makes some
            // servers (Paper 1.13 - 1.16, which convert plugin classes as they load) log an ERROR for it.
            if (javaVersion() >= 21) {
                addProvider(
                        FANCY_HOLOGRAMS, Class.forName(FANCY_PROVIDER_CLASS).asSubclass(HologramProvider.class), true);
            }
        } catch (ClassNotFoundException | LinkageError ignored) {
            // No FancyHolograms support: the mc120 build leaves it out, and in the universal jar it is Java 21
            // bytecode, which a server on an older Java can't load (UnsupportedClassVersionError). FancyHolograms
            // itself needs Java 21 or newer anyway.
        }
        if (isBuiltInSupported()) {
            try {
                addProvider(BUILT_IN, Class.forName(BUILT_IN_PROVIDER_CLASS).asSubclass(HologramProvider.class), false);
            } catch (ClassNotFoundException | LinkageError ignored) {
                // not in this build
            }
        }
        addProvider(NONE, NoHologramProvider.class, false);
    }

    /** Whether built-in holograms work here: the server has text display entities (Minecraft 1.19.4 and newer). */
    public static boolean isBuiltInSupported() {
        return classExists("org.bukkit.entity.TextDisplay");
    }

    /**
     * HolographicDisplays 3.x and 2.x have different APIs under the same plugin name: use the provider for the one
     * that is installed (3.x if neither is, which is then never created: the plugin isn't enabled).
     */
    private static Class<? extends HologramProvider> holographicDisplaysProvider() {
        if (!classExists(HD3Provider.API_CLASS) && classExists(HD2Provider.API_CLASS)) {
            return HD2Provider.class;
        }
        return HD3Provider.class;
    }

    /** The running Java's feature version: 8 for "1.8", 21 for "21". */
    static int javaVersion() {
        String spec = System.getProperty("java.specification.version", "8");
        try {
            return Integer.parseInt(spec.startsWith("1.") ? spec.substring(2) : spec);
        } catch (NumberFormatException e) {
            return 8;
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    @Override
    public HologramProvider getNilProvider() {
        return new NoHologramProvider();
    }
}
