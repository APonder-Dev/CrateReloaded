package com.hazebyte.crate.api.crate.reward;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.plugin.Plugin;

/**
 * Custom reward tags for other plugins (#565). A plugin registers a tag name and a handler; rewards in
 * {@code crate.yml} can then use {@code name:(values)}, and the handler runs when such a reward is won.
 *
 * <p>Crates can load before your plugin registers its tag: unknown tags are kept on the reward, so registering in
 * {@code onEnable} is enough. Tags are removed when the plugin that registered them is disabled.
 */
public final class RewardTags {

    private static final Map<String, Registration> HANDLERS = new ConcurrentHashMap<>();

    private RewardTags() {}

    /**
     * Registers a custom reward tag.
     *
     * @param plugin the plugin that owns the tag
     * @param name the tag name, letters, digits, {@code _} and {@code -} (case-insensitive)
     * @param handler what to do when a reward with the tag is won
     * @throws IllegalArgumentException if the name is invalid, built in, or registered by another plugin
     */
    public static void register(Plugin plugin, String name, RewardTagHandler handler) {
        if (plugin == null || handler == null) {
            throw new IllegalArgumentException("plugin and handler must not be null");
        }
        String key = normalise(name);
        if (!key.matches("[a-z][a-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid reward tag name: " + name);
        }
        if (Tag.getTagFromValue(key) != null) {
            throw new IllegalArgumentException("Reward tag " + key + " is built in");
        }
        Registration previous = HANDLERS.get(key);
        if (previous != null && !previous.plugin.equals(plugin)) {
            throw new IllegalArgumentException(
                    "Reward tag " + key + " is already registered by " + previous.plugin.getName());
        }
        HANDLERS.put(key, new Registration(plugin, handler));
    }

    /** Removes a custom reward tag. */
    public static void unregister(String name) {
        HANDLERS.remove(normalise(name));
    }

    /** Removes every tag the plugin registered. */
    public static void unregisterAll(Plugin plugin) {
        HANDLERS.values().removeIf(registration -> registration.plugin.equals(plugin));
    }

    /** @return the handler for the tag, or null if none is registered */
    public static RewardTagHandler getHandler(String name) {
        Registration registration = HANDLERS.get(normalise(name));
        return registration == null ? null : registration.handler;
    }

    /** @return the registered tag names */
    public static java.util.Set<String> getNames() {
        return Collections.unmodifiableSet(HANDLERS.keySet());
    }

    private static String normalise(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private static final class Registration {
        private final Plugin plugin;
        private final RewardTagHandler handler;

        private Registration(Plugin plugin, RewardTagHandler handler) {
            this.plugin = plugin;
            this.handler = handler;
        }
    }
}
