package com.hazebyte.crate.cratereloaded.claim;

import com.hazebyte.crate.api.claim.Claim;
import com.hazebyte.crate.api.claim.ClaimRegistrar;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.cratereloaded.claim.storage.ClaimStorage;
import com.hazebyte.crate.cratereloaded.claim.storage.sql.SqlClaimStorage;
import com.hazebyte.crate.cratereloaded.claim.storage.yaml.YamlClaimStorage;
import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import com.hazebyte.crate.cratereloaded.component.PluginSettingComponent;
import com.hazebyte.crate.cratereloaded.crate.OpeningLedger;
import com.hazebyte.crate.cratereloaded.menu.Size;
import com.hazebyte.crate.cratereloaded.menu.pages.ClaimPage;
import com.hazebyte.crate.cratereloaded.util.RewardFactory;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ClaimManager implements ClaimRegistrar, OpeningLedger.PendingClaimStore {

    private final JavaPlugin plugin;
    private final ClaimStorage claimStorage;
    private final ClaimExecutor claimExecutor;
    private final PluginSettingComponent settings;

    public ClaimManager(
            @NonNull JavaPlugin plugin,
            @NonNull ClaimExecutor claimExecutor,
            @NonNull PluginSettingComponent settings) {
        this.plugin = plugin;
        this.claimStorage = createStorage(plugin, claimExecutor);
        this.claimExecutor = claimExecutor;
        this.settings = settings;

        // Claim files used to stay parsed in memory for the whole uptime once read. Drop a player's file when they
        // leave, and sweep files read for offline players (offline gives, admins viewing claims) every five minutes.
        plugin.getServer().getPluginManager().registerEvents(new UnloadOnQuit(), plugin);
        Scheduler.runTimer(plugin, this::unloadOfflineClaimFiles, UNLOAD_PERIOD, UNLOAD_PERIOD);
    }

    private static final long UNLOAD_PERIOD = 20L * 60 * 5;

    /**
     * {@code claim.storage.type}: {@code yaml} (one file per player, the default), {@code sqlite} (one file for all)
     * or {@code mysql} (shared by several servers, #556). If the database can't be reached, YAML files are used and
     * the error is logged.
     */
    private static ClaimStorage createStorage(JavaPlugin plugin, ClaimExecutor claimExecutor) {
        org.bukkit.configuration.ConfigurationSection storage =
                plugin.getConfig().getConfigurationSection("claim.storage");
        String type = storage == null
                ? "yaml"
                : storage.getString("type", "yaml").trim().toLowerCase();
        if (type.equals("yaml")) {
            return new YamlClaimStorage(plugin, claimExecutor);
        }
        try {
            SqlClaimStorage sql;
            String table = storage.getString("table", "cratereloaded_claims");
            if (type.equals("mysql")) {
                String url = String.format(
                        "jdbc:mysql://%s:%d/%s?%s",
                        storage.getString("mysql.host", "localhost"),
                        storage.getInt("mysql.port", 3306),
                        storage.getString("mysql.database", "minecraft"),
                        storage.getString("mysql.properties", "useSSL=false&characterEncoding=utf8"));
                sql = new SqlClaimStorage(
                        plugin,
                        claimExecutor,
                        url,
                        storage.getString("mysql.username", "root"),
                        storage.getString("mysql.password", ""),
                        table);
            } else if (type.equals("sqlite")) {
                java.io.File file = new java.io.File(plugin.getDataFolder(), "claims.db");
                sql = new SqlClaimStorage(
                        plugin, claimExecutor, "jdbc:sqlite:" + file.getAbsolutePath(), null, null, table);
            } else {
                plugin.getLogger().warning("Unknown claim.storage.type '" + type + "': using yaml");
                return new YamlClaimStorage(plugin, claimExecutor);
            }
            sql.open();
            plugin.getLogger().info("Claims are stored in " + type);
            return sql;
        } catch (Exception e) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.SEVERE,
                            "Could not use the " + type + " claim storage; claims are stored in YAML files instead",
                            e);
            return new YamlClaimStorage(plugin, claimExecutor);
        }
    }

    private final class UnloadOnQuit implements org.bukkit.event.Listener {
        @org.bukkit.event.EventHandler(priority = org.bukkit.event.EventPriority.MONITOR)
        public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
            claimStorage.unload(event.getPlayer().getUniqueId());
        }
    }

    /** Main thread: takes the online players, then unloads everyone else's claim file on the claim thread. */
    public CompletableFuture<Integer> unloadOfflineClaimFiles() {
        java.util.Set<UUID> online =
                Bukkit.getOnlinePlayers().stream().map(Player::getUniqueId).collect(Collectors.toSet());
        return claimStorage.unloadAllExcept(online);
    }

    public CompletableFuture<Claim> addClaim(@NonNull Claim claim) {
        plugin.getLogger().finer("Claim: add " + claim.getOwner().getUniqueId());
        return claimStorage.saveClaim(claim).thenApply(v -> claim);
    }

    @Override
    public CompletableFuture<Claim> addClaim(@NonNull OfflinePlayer player, List<Reward> rewards) {
        CrateClaim claim = CrateClaim.builder()
                .owner(player)
                .rewards(rewards)
                .executor(claimExecutor)
                .build();
        return addClaim(claim);
    }

    @Override
    public CompletableFuture<Claim> addClaim(@NonNull OfflinePlayer player, Crate crate, int amount) {
        Reward reward = RewardFactory.createReward(crate, player, amount);
        return addClaim(player, Collections.singletonList(reward));
    }

    @Override
    public CompletableFuture<Void> removeClaim(@NonNull Claim claim) {
        return claimStorage.deleteClaim(claim);
    }

    /**
     * Waits for queued claim writes to reach disk and stops the storage thread. Call once, on disable.
     *
     * @return whether everything was written in time
     */
    public boolean flush() {
        return claimStorage.close(10);
    }

    @Override
    public CompletableFuture<?> save(Claim claim) {
        return addClaim(claim);
    }

    @Override
    public CompletableFuture<?> delete(Claim claim) {
        return removeClaim(claim);
    }

    @Override
    public CompletableFuture<Optional<Claim>> getClaim(@NonNull OfflinePlayer player, @NonNull UUID uuid) {
        return getClaims(player)
                .thenApply(claims -> claims.stream()
                        .filter(claim -> uuid.equals(claim.getId()))
                        .findFirst());
    }

    @Override
    public CompletableFuture<Collection<Claim>> getClaim(@NonNull OfflinePlayer player, @NonNull long timestamp) {
        return getClaims(player)
                .thenApply(claims -> claims.stream()
                        .filter(claim -> claim.getTimestamp() == timestamp)
                        .collect(Collectors.toList()));
    }

    @Override
    public CompletableFuture<Collection<Claim>> getClaims(@NonNull OfflinePlayer player) {
        return claimStorage.getClaims(player);
    }

    @Override
    public void openInventory(@NonNull Player player) {
        plugin.getLogger().finer("Claim: open " + player.getUniqueId());
        spoofInventory(player, player);
    }

    @Override
    public void spoofInventory(@NonNull OfflinePlayer player, @NonNull Player viewer) {
        getClaims(player)
                .thenAccept(claims -> {
                    plugin.getLogger().finer("Claim: spoof " + player.getUniqueId());
                    boolean buttonsEnabled = settings.isMenuInteractionEnabled();

                    // Calculate max slots: 54 max, minus 9 if buttons enabled
                    int maxSlots = buttonsEnabled ? 45 : 54;
                    // Cap claims to max displayable slots, pagination handles overflow
                    int displaySlots = Math.min(claims.size(), maxSlots);
                    // Add button row back if enabled for size calculation
                    int totalSlots = buttonsEnabled ? displaySlots + 9 : displaySlots;

                    Size size = Size.fit(totalSlots);
                    // Build the page on the main thread: its buttons format items and placeholders (Bukkit API,
                    // PlaceholderAPI), which is not safe from the claim storage thread.
                    Scheduler.run(plugin, viewer, () -> {
                        if (viewer.isOnline()) {
                            new ClaimPage(claims, size, settings).open(viewer);
                        }
                    });
                })
                .exceptionally(throwable -> {
                    plugin.getLogger().severe("Failed to spoof claim inventory: " + throwable.getMessage());
                    if (throwable.getCause() != null) {
                        plugin.getLogger()
                                .severe("Caused by: " + throwable.getCause().getMessage());
                    }
                    return null;
                });
    }
}
