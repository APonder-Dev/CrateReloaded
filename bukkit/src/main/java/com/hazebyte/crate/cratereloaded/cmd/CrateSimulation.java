package com.hazebyte.crate.cratereloaded.cmd;

import com.hazebyte.crate.api.crate.Crate;
import com.hazebyte.crate.api.crate.CrateRegistrar;
import com.hazebyte.crate.api.crate.reward.Reward;
import com.hazebyte.crate.cratereloaded.util.item.ItemUtil;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * {@code /crate simulate}: opens a crate many times without giving anything and counts the rewards (#587), to check a
 * crate's odds. Nothing is paid, logged as a win or written to claims.
 */
final class CrateSimulation {

    static final int MAX_OPENINGS = 100_000;
    private static final int SUMMARY_LINES = 15;

    private final Crate crate;
    private final int openings;
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private int rewardsTotal;

    private CrateSimulation(Crate crate, int openings) {
        this.crate = crate;
        this.openings = openings;
    }

    /** Most of a tick a simulation may use, so a large one doesn't freeze the server. */
    static final long BUDGET_NANOS = 15_000_000L;

    private final Map<Reward, String> labels = new java.util.IdentityHashMap<>();
    private int done;

    /**
     * Runs the whole simulation now. For large ones use {@link #start}.
     *
     * @param player whose permissions apply to the rewards, or null to ignore permissions
     */
    static CrateSimulation run(CrateRegistrar registrar, Crate crate, Player player, int openings) {
        CrateSimulation simulation = new CrateSimulation(crate, openings);
        simulation.step(registrar, player, Long.MAX_VALUE);
        return simulation;
    }

    /**
     * Runs the simulation a few milliseconds per tick (on the player's thread on Folia), then calls {@code done}.
     */
    static void start(
            org.bukkit.plugin.Plugin plugin,
            CrateRegistrar registrar,
            Crate crate,
            Player player,
            int openings,
            java.util.function.Consumer<CrateSimulation> done) {
        CrateSimulation simulation = new CrateSimulation(crate, openings);
        com.hazebyte.crate.cratereloaded.compat.ScheduledRunnable task =
                new com.hazebyte.crate.cratereloaded.compat.ScheduledRunnable() {
                    @Override
                    protected org.bukkit.entity.Entity owner() {
                        return player;
                    }

                    @Override
                    public void run() {
                        if (simulation.step(registrar, player, BUDGET_NANOS)) {
                            cancel();
                            done.accept(simulation);
                        }
                    }
                };
        task.runTaskTimer(plugin, 1L, 1L);
    }

    /** Runs openings until all are done or the time budget is used. @return true when finished */
    boolean step(CrateRegistrar registrar, Player player, long budgetNanos) {
        long start = System.nanoTime();
        while (done < openings) {
            for (Reward reward : registrar.generateCrateRewards(crate, player)) {
                counts.merge(labels.computeIfAbsent(reward, CrateSimulation::label), 1, Integer::sum);
                rewardsTotal++;
            }
            done++;
            if ((done & 63) == 0 && System.nanoTime() - start >= budgetNanos) {
                break;
            }
        }
        return done >= openings;
    }

    Map<String, Integer> getCounts() {
        return counts;
    }

    int getRewardsTotal() {
        return rewardsTotal;
    }

    /** Chat lines: the most frequent rewards with how many openings gave them. */
    List<String> summary() {
        List<String> lines = new ArrayList<>();
        lines.add(String.format("&e%s: &f%d openings, %d rewards", crate.getCrateName(), openings, rewardsTotal));
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(SUMMARY_LINES)
                .forEach(entry -> lines.add(String.format(
                        "&7- &f%s&7: %d (%.2f%% of openings)",
                        entry.getKey(), entry.getValue(), 100.0 * entry.getValue() / openings)));
        if (counts.size() > SUMMARY_LINES) {
            lines.add(String.format("&7... and %d more (see the CSV file)", counts.size() - SUMMARY_LINES));
        }
        return lines;
    }

    /** Writes every reward's count to {@code <crate>-<time>.csv} in {@code folder}; null if it can't. */
    File writeCsv(File folder) {
        if (!folder.isDirectory() && !folder.mkdirs()) {
            return null;
        }
        String time = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
        File file = new File(folder, crate.getCrateName() + "-" + time + ".csv");
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8.name())) {
            out.println("reward,wins,percent_of_openings");
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                out.printf(
                        java.util.Locale.ROOT,
                        "\"%s\",%d,%.4f%n",
                        entry.getKey().replace("\"", "\"\""),
                        entry.getValue(),
                        100.0 * entry.getValue() / openings);
            }
        } catch (IOException e) {
            return null;
        }
        return file;
    }

    /** The reward's display name, else its display item's material, else its config line. */
    static String label(Reward reward) {
        ItemStack display = null;
        try {
            display = reward.getDisplayItem();
        } catch (RuntimeException ignored) {
            // no display item
        }
        if (display != null) {
            String name = ItemUtil.hasName(display) ? ChatColor.stripColor(ItemUtil.getName(display)) : null;
            if (name != null && !name.trim().isEmpty()) {
                return name.trim();
            }
            return display.getAmount() + " " + display.getType().name().toLowerCase(java.util.Locale.ROOT);
        }
        return reward.getLine() == null ? "?" : reward.getLine().toString();
    }
}
