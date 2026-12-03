package com.hazebyte.crate.cratereloaded.claim.storage.sql;

import com.hazebyte.crate.api.claim.Claim;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.claim.ClaimExecutor;
import com.hazebyte.crate.cratereloaded.claim.CrateClaim;
import com.hazebyte.crate.cratereloaded.claim.storage.ClaimStorage;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.stream.Collectors;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Claims in a MySQL or SQLite database ({@code claim.storage} in config.yml, #556), so several servers can share
 * them. One row per claim; the rewards are stored the same way as in the YAML claim files.
 */
public class SqlClaimStorage implements ClaimStorage {

    private static final String REWARDS = "rewards";

    private final JavaPlugin plugin;
    private final ClaimExecutor claimExecutor;
    private final String url;
    private final String username;
    private final String password;
    private final String table;

    /** One thread for all database work, so a player's claims are written and read in order. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CrateReloaded-claims-sql");
        thread.setDaemon(true);
        return thread;
    });

    private Connection connection;

    /**
     * @param url a JDBC URL, e.g. {@code jdbc:mysql://localhost:3306/minecraft} or {@code jdbc:sqlite:claims.db}
     * @param table the table name (letters, digits and {@code _})
     */
    public SqlClaimStorage(
            JavaPlugin plugin,
            ClaimExecutor claimExecutor,
            String url,
            String username,
            String password,
            String table) {
        if (!table.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid claim table name: " + table);
        }
        this.plugin = plugin;
        this.claimExecutor = claimExecutor;
        this.url = url;
        this.username = username;
        this.password = password;
        this.table = table;
    }

    /** Connects and creates the table if it doesn't exist. Throws if the database can't be reached. */
    public void open() throws SQLException {
        try {
            executor.submit(() -> {
                        if (url.startsWith("jdbc:sqlite:")) {
                            // WAL: a write no longer waits for the whole file to be synced (about 10x faster saves).
                            try (Statement statement = connection().createStatement()) {
                                statement.execute("PRAGMA journal_mode=WAL");
                                statement.execute("PRAGMA synchronous=NORMAL");
                            }
                        }
                        try (Statement statement = connection().createStatement()) {
                            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table + " ("
                                    + "id VARCHAR(36) NOT NULL PRIMARY KEY, "
                                    + "player VARCHAR(36) NOT NULL, "
                                    + "created BIGINT NOT NULL, "
                                    + "rewards TEXT NOT NULL)");
                        }
                        try (Statement statement = connection().createStatement()) {
                            statement.executeUpdate("CREATE INDEX " + table + "_player ON " + table + " (player)");
                        } catch (SQLException exists) {
                            // the index is already there
                        }
                        return null;
                    })
                    .get();
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            throw cause instanceof SQLException ? (SQLException) cause : new SQLException(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException(e);
        }
    }

    private Connection connection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException ignored) {
                    // reconnecting anyway
                }
            }
            connection = username == null
                    ? DriverManager.getConnection(url)
                    : DriverManager.getConnection(url, username, password);
        }
        return connection;
    }

    @Override
    public CompletableFuture<Collection<Claim>> getClaims(OfflinePlayer player) {
        return CompletableFuture.supplyAsync(
                () -> {
                    List<Claim> claims = new ArrayList<>();
                    try (PreparedStatement statement = connection()
                            .prepareStatement("SELECT id, created, rewards FROM " + table + " WHERE player = ?")) {
                        statement.setString(1, player.getUniqueId().toString());
                        try (ResultSet rows = statement.executeQuery()) {
                            while (rows.next()) {
                                Claim claim = toClaim(
                                        player, rows.getString("id"), rows.getLong("created"), rows.getString(REWARDS));
                                if (claim != null) {
                                    claims.add(claim);
                                }
                            }
                        }
                    } catch (SQLException e) {
                        plugin.getLogger()
                                .log(Level.WARNING, "Unable to read the claims of " + player.getUniqueId(), e);
                    }
                    return claims;
                },
                executor);
    }

    private Claim toClaim(OfflinePlayer player, String id, long created, String rewardsText) {
        List<Reward> rewards = readRewards(rewardsText).stream()
                .map(CorePlugin.getPlugin().getCrateRegistrar()::createReward)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (rewards.isEmpty()) {
            // Kept in the database, as with YAML claims: an unreadable reward must never be deleted for good.
            plugin.getLogger()
                    .warning(String.format(
                            "Claim %s of %s has no readable reward; kept, not shown", id, player.getUniqueId()));
            return null;
        }
        return CrateClaim.builder()
                .owner(player)
                .rewards(rewards)
                .timestamp(created)
                .id(UUID.fromString(id))
                .executor(claimExecutor)
                .build();
    }

    static String writeRewards(List<String> rewards) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(REWARDS, rewards);
        return yaml.saveToString();
    }

    static List<String> readRewards(String text) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text == null ? "" : text);
        } catch (InvalidConfigurationException e) {
            return new ArrayList<>();
        }
        return yaml.getStringList(REWARDS);
    }

    @Override
    public CompletableFuture<Void> saveClaim(Claim claim) {
        return CompletableFuture.runAsync(
                () -> {
                    List<String> rewards =
                            claim.getRewards().stream().map(Reward::serialize).collect(Collectors.toList());
                    try {
                        Connection db = connection();
                        boolean autoCommit = db.getAutoCommit();
                        db.setAutoCommit(false);
                        try (PreparedStatement delete = db.prepareStatement("DELETE FROM " + table + " WHERE id = ?");
                                PreparedStatement insert = db.prepareStatement("INSERT INTO " + table
                                        + " (id, player, created, rewards) VALUES (?, ?, ?, ?)")) {
                            delete.setString(1, claim.getId().toString());
                            delete.executeUpdate();
                            insert.setString(1, claim.getId().toString());
                            insert.setString(2, claim.getOwner().getUniqueId().toString());
                            insert.setLong(3, claim.getTimestamp());
                            insert.setString(4, writeRewards(rewards));
                            insert.executeUpdate();
                            db.commit();
                        } catch (SQLException e) {
                            db.rollback();
                            throw e;
                        } finally {
                            db.setAutoCommit(autoCommit);
                        }
                    } catch (SQLException e) {
                        plugin.getLogger()
                                .log(
                                        Level.SEVERE,
                                        "Failed to save a claim for "
                                                + claim.getOwner().getUniqueId(),
                                        e);
                        throw new CompletionException(e);
                    }
                },
                executor);
    }

    @Override
    public CompletableFuture<Void> deleteClaim(Claim claim) {
        return CompletableFuture.runAsync(
                () -> {
                    try (PreparedStatement statement =
                            connection().prepareStatement("DELETE FROM " + table + " WHERE id = ?")) {
                        statement.setString(1, claim.getId().toString());
                        statement.executeUpdate();
                    } catch (SQLException e) {
                        plugin.getLogger()
                                .log(
                                        Level.SEVERE,
                                        "Failed to delete a claim of "
                                                + claim.getOwner().getUniqueId(),
                                        e);
                    }
                },
                executor);
    }

    @Override
    public boolean close(long timeoutSeconds) {
        executor.submit(() -> {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException ignored) {
                    // closing anyway
                }
            }
        });
        executor.shutdown();
        try {
            return executor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
