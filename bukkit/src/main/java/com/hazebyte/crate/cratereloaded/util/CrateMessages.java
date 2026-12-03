package com.hazebyte.crate.cratereloaded.util;

import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Crate broadcasts players can turn off with {@code /crate toggle} (#572), and messages a player can trigger over and
 * over (no key, inventory full) sent at most once per {@code message-cooldown} seconds (#518).
 */
public final class CrateMessages {

    static final String FILE_NAME = "broadcast-toggles.yml";
    private static final String HIDDEN_KEY = "hidden";

    private static Set<UUID> hidden;
    private static final Map<String, Long> lastSent = new ConcurrentHashMap<>();

    private CrateMessages() {}

    /** Sends a crate broadcast to every online player who hasn't turned broadcasts off. */
    public static void broadcast(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        for (Player player : new ArrayList<>(Bukkit.getOnlinePlayers())) {
            if (!isHidden(player.getUniqueId())) {
                Messenger.tell(player, message);
            }
        }
    }

    /** {@link #broadcast(String)} for chat components (messages with hover or click text). */
    public static void broadcast(BaseComponent... components) {
        if (components == null || components.length == 0) {
            return;
        }
        for (Player player : new ArrayList<>(Bukkit.getOnlinePlayers())) {
            if (!isHidden(player.getUniqueId())) {
                for (BaseComponent component : components) {
                    Messenger.tell((CommandSender) player, component);
                }
            }
        }
    }

    /** Whether the player turned crate broadcasts off. */
    public static synchronized boolean isHidden(UUID player) {
        return hidden().contains(player);
    }

    /** Turns crate broadcasts off or on for the player and saves it. */
    public static synchronized void setHidden(UUID player, boolean hide) {
        boolean changed = hide ? hidden().add(player) : hidden().remove(player);
        if (changed) {
            save();
        }
    }

    /** Forgets the loaded toggles, so they are read from disk again (reload, tests). */
    public static synchronized void reload() {
        hidden = null;
        lastSent.clear();
    }

    /**
     * Tells the player the message unless the same message key was sent to them less than {@code message-cooldown}
     * seconds ago.
     */
    public static void tellLimited(Player player, String key, String message) {
        double cooldown = CorePlugin.getPlugin().getSettings().getMessageCooldown();
        if (cooldown > 0) {
            long now = System.currentTimeMillis();
            String id = player.getUniqueId() + ":" + key;
            Long last = lastSent.get(id);
            if (last != null && now - last < cooldown * 1000) {
                return;
            }
            lastSent.put(id, now);
            if (lastSent.size() > 10_000) {
                lastSent.entrySet().removeIf(entry -> now - entry.getValue() >= cooldown * 1000);
            }
        }
        Messenger.tell(player, message);
    }

    private static Set<UUID> hidden() {
        if (hidden == null) {
            hidden = new HashSet<>();
            File file = file();
            if (file.exists()) {
                for (String id : YamlConfiguration.loadConfiguration(file).getStringList(HIDDEN_KEY)) {
                    try {
                        hidden.add(UUID.fromString(id));
                    } catch (IllegalArgumentException ignored) {
                        // not a UUID: skip it
                    }
                }
            }
        }
        return hidden;
    }

    private static void save() {
        List<String> ids = new ArrayList<>();
        for (UUID id : hidden) {
            ids.add(id.toString());
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(HIDDEN_KEY, ids);
        try {
            yaml.save(file());
        } catch (IOException e) {
            CorePlugin.getPlugin().getLogger().log(Level.WARNING, "Could not save " + FILE_NAME, e);
        }
    }

    private static File file() {
        return new File(CorePlugin.getPlugin().getDataFolder(), FILE_NAME);
    }
}
