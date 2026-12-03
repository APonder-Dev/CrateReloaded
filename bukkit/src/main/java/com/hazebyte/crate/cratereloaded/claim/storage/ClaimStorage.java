package com.hazebyte.crate.cratereloaded.claim.storage;

import com.hazebyte.crate.api.claim.Claim;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import org.bukkit.OfflinePlayer;

public interface ClaimStorage {

    CompletableFuture<Collection<Claim>> getClaims(OfflinePlayer player);

    CompletableFuture<Void> saveClaim(Claim claim);

    CompletableFuture<Void> deleteClaim(Claim claim);

    /** Drops a player's cached claims from memory, if this storage caches them. */
    default CompletableFuture<Void> unload(java.util.UUID playerId) {
        return CompletableFuture.completedFuture(null);
    }

    /** Drops the cached claims of everyone not in {@code keep}, if this storage caches them. */
    default CompletableFuture<Integer> unloadAllExcept(java.util.Set<java.util.UUID> keep) {
        return CompletableFuture.completedFuture(0);
    }

    /** Waits for queued writes and stops the storage; called once, on disable. */
    default boolean close(long timeoutSeconds) {
        return true;
    }
}
