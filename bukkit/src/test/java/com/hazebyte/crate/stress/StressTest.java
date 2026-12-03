package com.hazebyte.crate.stress;

import com.hazebyte.crate.BukkitTest;
import com.hazebyte.crate.api.claim.Claim;
import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.event.CrateRewardEvent;
import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.claim.CrateClaim;
import com.hazebyte.crate.cratereloaded.claim.storage.sql.SqlClaimStorage;
import com.hazebyte.crate.cratereloaded.crate.OpeningLedger;
import com.hazebyte.crate.cratereloaded.model.RewardImpl;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Load tests: many players at once, many claims, repeated reloads. Each checks that nothing is lost or paid twice
 * and prints how long it took. Not part of the normal build: {@code mvn -Pmc26 test -Dcrate.testGroups=stress}.
 */
@Tag("stress")
class StressTest extends BukkitTest {

    private final Map<UUID, AtomicInteger> rewardEvents = new ConcurrentHashMap<>();
    private Listener counter;

    @TempDir
    File folder;

    @BeforeEach
    void countRewards() {
        counter = new Listener() {
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onReward(CrateRewardEvent event) {
                rewardEvents
                        .computeIfAbsent(event.getPlayer().getUniqueId(), id -> new AtomicInteger())
                        .incrementAndGet();
            }
        };
        Bukkit.getPluginManager().registerEvents(counter, plugin);
    }

    @AfterEach
    void stopCounting() {
        HandlerList.unregisterAll(counter);
    }

    private static void report(String name, long startNanos, String detail) {
        System.out.printf("[stress] %-38s %7d ms  %s%n", name, (System.nanoTime() - startNanos) / 1_000_000, detail);
    }

    private int events(PlayerMock player) {
        AtomicInteger n = rewardEvents.get(player.getUniqueId());
        return n == null ? 0 : n.get();
    }

    private static int keys(PlayerMock player, Crate crate) {
        int n = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && crate.is(item)) {
                n += item.getAmount();
            }
        }
        return n;
    }

    private static PlayerMock withKeys(Crate crate, int amount) {
        PlayerMock player = server.addPlayer();
        ItemStack key = crate.getItem().clone();
        key.setAmount(amount);
        player.getInventory().setItemInMainHand(key);
        return player;
    }

    @Test
    void instantOpenings_300players_x5() {
        Crate crate = plugin.getCrateRegistrar().getCrate("FoodKey");
        List<PlayerMock> players = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            players.add(withKeys(crate, 5));
        }
        long start = System.nanoTime();
        for (int round = 0; round < 5; round++) {
            for (PlayerMock player : players) {
                plugin.getCrateRegistrar().open(crate, player, player.getLocation());
            }
            server.getScheduler().performTicks(5);
        }
        report("1500 instant openings (300 players)", start, "");
        for (PlayerMock player : players) {
            Assertions.assertEquals(0, keys(player, crate), "every key used");
            Assertions.assertEquals(5, events(player), "one payout per opening");
        }
    }

    @Test
    void animatedOpenings_withQuitters_payExactlyOnce() {
        String[] animated = {"FoodKeyT2", "FoodKeyT3", "FoodKeyT4", "FoodKeyT5", "FoodKeyT6", "FoodKeyT7", "FoodKeyT8"};
        OpeningLedger ledger = plugin.getOpeningLedger();
        List<PlayerMock> players = new ArrayList<>();
        Map<PlayerMock, Crate> crateOf = new java.util.HashMap<>();
        for (int i = 0; i < 210; i++) {
            Crate crate = plugin.getCrateRegistrar().getCrate(animated[i % animated.length]);
            PlayerMock player = withKeys(crate, 1);
            players.add(player);
            crateOf.put(player, crate);
        }
        long start = System.nanoTime();
        for (PlayerMock player : players) {
            plugin.getCrateRegistrar().open(crateOf.get(player), player, player.getLocation());
        }
        server.getScheduler().performTicks(20);
        List<PlayerMock> quitters = new ArrayList<>();
        for (int i = 0; i < players.size(); i += 4) { // every fourth player leaves mid-animation
            PlayerMock player = players.get(i);
            player.closeInventory();
            player.disconnect();
            quitters.add(player);
        }
        int ticks = 0;
        while (ticks < 4000 && players.stream().anyMatch(p -> ledger.hasSession(p.getUniqueId()))) {
            server.getScheduler().performTicks(20);
            ticks += 20;
        }
        server.getScheduler().performTicks(40);
        report("210 animated openings, 53 quit", start, "settled after " + ticks + " ticks");

        int claimsMade = 0;
        for (PlayerMock player : players) {
            Assertions.assertFalse(ledger.hasSession(player.getUniqueId()), "every opening settled");
            Assertions.assertEquals(0, keys(player, crateOf.get(player)), "the key was used");
            int claims = plugin.getClaimRegistrar().getClaims(player).join().size();
            claimsMade += claims;
            Assertions.assertEquals(
                    1,
                    events(player) + claims,
                    player.getName() + (quitters.contains(player) ? " (quit)" : "") + ": paid " + events(player)
                            + " time(s), " + claims + " claim(s)");
        }
        System.out.printf("[stress]   %d quitters, %d paid as claims%n", quitters.size(), claimsMade);
    }

    @Test
    void yamlClaims_3000added_thenClaimAll() {
        List<PlayerMock> players = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            players.add(server.addPlayer());
        }
        long start = System.nanoTime();
        List<CompletableFuture<Claim>> adds = new ArrayList<>();
        for (int n = 0; n < 10; n++) {
            for (PlayerMock player : players) {
                adds.add(plugin.getClaimRegistrar()
                        .addClaim(player, Collections.singletonList(new RewardImpl("item:(diamond 1)"))));
            }
        }
        CompletableFuture.allOf(adds.toArray(new CompletableFuture[0])).join();
        report("3000 YAML claims written", start, "");
        for (PlayerMock player : players) {
            Assertions.assertEquals(
                    10, plugin.getClaimRegistrar().getClaims(player).join().size());
        }

        start = System.nanoTime();
        for (PlayerMock player : players) {
            CorePlugin.getJavaPluginComponent().getClaimCrateComponent().claimAllRewards(player);
        }
        for (PlayerMock player : players) {
            plugin.getClaimRegistrar().getClaims(player).join(); // waits for the queued reads
        }
        server.getScheduler().performTicks(5);
        for (PlayerMock player : players) {
            plugin.getClaimRegistrar().getClaims(player).join(); // waits for the deletes
        }
        report("300 x /crate claim all", start, "");
        for (PlayerMock player : players) {
            int diamonds = Arrays.stream(player.getInventory().getStorageContents())
                    .filter(item -> item != null && item.getType() == Material.DIAMOND)
                    .mapToInt(ItemStack::getAmount)
                    .sum();
            Assertions.assertEquals(10, diamonds, "each claim paid once");
            Assertions.assertTrue(
                    plugin.getClaimRegistrar().getClaims(player).join().isEmpty());
        }
    }

    @Test
    void sqliteClaims_5000() throws Exception {
        SqlClaimStorage storage = new SqlClaimStorage(
                plugin,
                CorePlugin.getJavaPluginComponent().getClaimExecutor(),
                "jdbc:sqlite:" + new File(folder, "claims.db").getAbsolutePath(),
                null,
                null,
                "stress_claims");
        storage.open();
        try {
            List<PlayerMock> players = new ArrayList<>();
            for (int i = 0; i < 250; i++) {
                players.add(server.addPlayer());
            }
            long start = System.nanoTime();
            List<CompletableFuture<?>> saves = new ArrayList<>();
            List<Claim> all = new ArrayList<>();
            for (int n = 0; n < 20; n++) {
                for (PlayerMock player : players) {
                    Claim claim = CrateClaim.builder()
                            .owner(player)
                            .rewards(Collections.singletonList(new RewardImpl("item:(emerald " + (n + 1) + ")")))
                            .executor(CorePlugin.getJavaPluginComponent().getClaimExecutor())
                            .build();
                    all.add(claim);
                    saves.add(storage.saveClaim(claim));
                }
            }
            CompletableFuture.allOf(saves.toArray(new CompletableFuture[0])).join();
            report("5000 SQLite claims written", start, "");

            start = System.nanoTime();
            for (PlayerMock player : players) {
                Collection<Claim> claims = storage.getClaims(player).join();
                Assertions.assertEquals(20, claims.size());
            }
            report("250 SQLite claim reads", start, "");

            start = System.nanoTime();
            List<CompletableFuture<?>> deletes = new ArrayList<>();
            for (Claim claim : all) {
                deletes.add(storage.deleteClaim(claim));
            }
            CompletableFuture.allOf(deletes.toArray(new CompletableFuture[0])).join();
            report("5000 SQLite claim deletes", start, "");
            for (PlayerMock player : players) {
                Assertions.assertTrue(storage.getClaims(player).join().isEmpty());
            }
        } finally {
            Assertions.assertTrue(storage.close(10));
        }
    }

    @Test
    void reload_20times_noLeaks() {
        int crates = plugin.getCrateRegistrar().getCrates().size();
        plugin.reloadAll();
        int listeners = HandlerList.getRegisteredListeners(plugin).size();
        int tasks = server.getScheduler().getPendingTasks().size();
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            plugin.reloadAll();
            server.getScheduler().performTicks(2);
        }
        report("20 reloads", start, "");
        Assertions.assertTrue(plugin.isEnabled());
        Assertions.assertEquals(crates, plugin.getCrateRegistrar().getCrates().size(), "same crates");
        Assertions.assertEquals(
                listeners, HandlerList.getRegisteredListeners(plugin).size(), "listeners are not registered twice");
        Assertions.assertTrue(
                server.getScheduler().getPendingTasks().size() <= tasks + 2,
                "repeating tasks are not started twice: " + tasks + " -> "
                        + server.getScheduler().getPendingTasks().size());
        System.out.printf(
                "[stress]   listeners %d, pending tasks %d -> %d%n",
                listeners, tasks, server.getScheduler().getPendingTasks().size());
    }

    @Test
    void crateLookups_1million() {
        List<Crate> crates = new ArrayList<>(plugin.getCrateRegistrar().getCrates());
        List<ItemStack> items = new ArrayList<>();
        for (Crate crate : crates) {
            items.add(crate.getItem().clone());
        }
        Random random = new Random(1);
        Material[] plain = {Material.STONE, Material.DIRT, Material.DIAMOND_SWORD, Material.NETHER_STAR, Material.CHEST
        };
        for (int i = 0; i < 40; i++) {
            ItemStack item = new ItemStack(plain[random.nextInt(plain.length)]);
            if (i % 2 == 0) {
                com.hazebyte.crate.cratereloaded.util.item.ItemUtil.setName(item, "&7Item " + i);
            }
            items.add(item);
        }
        long start = System.nanoTime();
        int found = 0;
        for (int i = 0; i < 1_000_000; i++) {
            if (plugin.getCrateRegistrar().getCrate(items.get(i % items.size())) != null) {
                found++;
            }
        }
        report("1,000,000 crate lookups", start, found + " were crates");
        Assertions.assertEquals(1_000_000 / items.size() * crates.size(), found, 0.01 * found + crates.size());
    }

    @Test
    void simulate_100000() {
        long start = System.nanoTime();
        server.dispatchCommand(server.getConsoleSender(), "crate simulate FoodKeyT3 100000");
        long longestTick = 0;
        int ticks = 0;
        File folder = new File(plugin.getDataFolder(), "simulations");
        int before = folder.isDirectory() ? folder.list().length : 0;
        while (ticks < 20_000 && (folder.isDirectory() ? folder.list().length : 0) == before) {
            long tick = System.nanoTime();
            server.getScheduler().performOneTick();
            longestTick = Math.max(longestTick, System.nanoTime() - tick);
            ticks++;
        }
        report("/crate simulate, 100000 openings", start, ticks + " ticks, longest " + longestTick / 1_000_000 + " ms");
        Assertions.assertTrue(longestTick < 60_000_000L, "no tick is frozen by the simulation");
        Assertions.assertTrue(new File(plugin.getDataFolder(), "simulations").isDirectory());
    }
}
