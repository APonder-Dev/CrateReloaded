package com.hazebyte.crate.cratereloaded.claim.storage.sql;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.claim.Claim;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.claim.CrateClaim;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #556: claims in a database (SQLite here; MySQL uses the same SQL). */
class SqlClaimStorageTest extends BukkitTest {

    @TempDir
    File folder;

    private SqlClaimStorage storage;

    @BeforeEach
    void openDatabase() throws Exception {
        storage = new SqlClaimStorage(
                plugin,
                CorePlugin.getJavaPluginComponent().getClaimExecutor(),
                "jdbc:sqlite:" + new File(folder, "claims.db").getAbsolutePath(),
                null,
                null,
                "test_claims");
        storage.open();
        storage.open(); // creating the table twice is fine
    }

    @AfterEach
    void closeDatabase() {
        Assertions.assertTrue(storage.close(5));
    }

    @Test
    void saveReadAndDelete() {
        PlayerMock player = server.addPlayer();
        Claim claim = CrateClaim.builder()
                .owner(player)
                .rewards(Arrays.asList(
                        new RewardImpl("cmd:(say hi, there), chance:(1)"),
                        new RewardImpl("item:(DIAMOND 2 name:&bShiny lore:a|b), chance:(1)")))
                .executor(CorePlugin.getJavaPluginComponent().getClaimExecutor())
                .build();

        storage.saveClaim(claim).join();
        storage.saveClaim(claim).join(); // saving again replaces it
        Collection<Claim> read = storage.getClaims(player).join();
        Assertions.assertEquals(1, read.size());
        Claim back = read.iterator().next();
        Assertions.assertEquals(claim.getId(), back.getId());
        Assertions.assertEquals(claim.getTimestamp(), back.getTimestamp());
        Assertions.assertEquals(2, back.getRewards().size());
        Assertions.assertEquals(
                claim.getRewards().get(1).serialize(), back.getRewards().get(1).serialize());

        Assertions.assertTrue(storage.getClaims(server.addPlayer()).join().isEmpty(), "only the owner's claims");

        storage.deleteClaim(back).join();
        Assertions.assertTrue(storage.getClaims(player).join().isEmpty());
    }

    @Test
    void rewardsText_roundTrips() {
        List<String> rewards = Arrays.asList("cmd:(say a: b), chance:(1)", "item:(DIRT 1 name:'q')");
        Assertions.assertEquals(rewards, SqlClaimStorage.readRewards(SqlClaimStorage.writeRewards(rewards)));
    }
}
