package com.hazebyte.crate.cratereloaded.compat;

import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Schedules plugin work on Bukkit, Spigot, Paper and Folia (#592).
 *
 * <p>Folia has no single main thread: the Bukkit scheduler throws there, and work on a player or a block has
 * to run on the thread that owns it. Every task of the plugin goes through this class. On Folia it uses the
 * global region scheduler for plugin-wide work, the entity scheduler for work on a player and the region
 * scheduler for work at a location. Everywhere else it is the usual Bukkit scheduler, so behavior there is
 * unchanged.
 */
public final class Scheduler {

    private static final boolean FOLIA = detectFolia();

    private Scheduler() {}

    /** A scheduled task that can be cancelled. */
    public interface Task {
        void cancel();

        boolean isCancelled();
    }

    private static boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Whether the server is Folia. */
    public static boolean isFolia() {
        return FOLIA;
    }

    /** Runs plugin-wide work on the next tick (the global region on Folia). */
    public static Task run(Plugin plugin, Runnable task) {
        return runLater(plugin, task, 0L);
    }

    /** Runs plugin-wide work after {@code delay} ticks. */
    public static Task runLater(Plugin plugin, Runnable task, long delay) {
        if (FOLIA) {
            return Folia.global(plugin, task, delay);
        }
        return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, Math.max(0L, delay)));
    }

    /** Runs plugin-wide work every {@code period} ticks, the first time after {@code delay} ticks. */
    public static Task runTimer(Plugin plugin, Runnable task, long delay, long period) {
        if (FOLIA) {
            return Folia.globalTimer(plugin, task, delay, period);
        }
        return wrap(Bukkit.getScheduler().runTaskTimer(plugin, task, Math.max(0L, delay), Math.max(1L, period)));
    }

    /** Runs work off the server threads. */
    public static Task runAsync(Plugin plugin, Runnable task) {
        if (FOLIA) {
            return Folia.async(plugin, task);
        }
        return wrap(Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
    }

    /**
     * Runs work on an entity (a player) after {@code delay} ticks, on the thread that owns it on Folia. On
     * Folia the task is dropped if the entity is removed first, as when the player leaves.
     */
    public static Task runLater(Plugin plugin, Entity entity, Runnable task, long delay) {
        if (entity == null) {
            return runLater(plugin, task, delay);
        }
        if (FOLIA) {
            return Folia.entity(plugin, entity, task, delay);
        }
        return runLater(plugin, task, delay);
    }

    /** Runs work on an entity on the next tick. */
    public static Task run(Plugin plugin, Entity entity, Runnable task) {
        return runLater(plugin, entity, task, 0L);
    }

    /** Runs work on an entity every {@code period} ticks. */
    public static Task runTimer(Plugin plugin, Entity entity, Runnable task, long delay, long period) {
        if (entity == null) {
            return runTimer(plugin, task, delay, period);
        }
        if (FOLIA) {
            return Folia.entityTimer(plugin, entity, task, delay, period);
        }
        return runTimer(plugin, task, delay, period);
    }

    /** Runs work at a location (the region that owns it on Folia) after {@code delay} ticks. */
    public static Task runLater(Plugin plugin, Location location, Runnable task, long delay) {
        if (location == null || location.getWorld() == null) {
            return runLater(plugin, task, delay);
        }
        if (FOLIA) {
            return Folia.region(plugin, location, task, delay);
        }
        return runLater(plugin, task, delay);
    }

    /** Runs work at a location on the next tick. */
    public static Task run(Plugin plugin, Location location, Runnable task) {
        return runLater(plugin, location, task, 0L);
    }

    /**
     * Whether this thread may read or change the world at the location: always outside Folia; on Folia only on
     * the thread of the region that owns it.
     */
    public static boolean ownsLocation(Location location) {
        return !FOLIA || location == null || location.getWorld() == null || Folia.owns(location);
    }

    /** Cancels every task of the plugin that can be cancelled at once. */
    public static void cancelAll(Plugin plugin) {
        if (FOLIA) {
            Folia.cancelAll(plugin);
        } else {
            Bukkit.getScheduler().cancelTasks(plugin);
        }
    }

    private static Task wrap(BukkitTask task) {
        return new Task() {
            private boolean cancelled;

            @Override
            public void cancel() {
                cancelled = true;
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return cancelled;
            }
        };
    }

    /** Only loaded on Folia, which has these schedulers. */
    static final class Folia {

        private Folia() {}

        private static Task wrap(io.papermc.paper.threadedregions.scheduler.ScheduledTask task) {
            return new Task() {
                @Override
                public void cancel() {
                    if (task != null) {
                        task.cancel();
                    }
                }

                @Override
                public boolean isCancelled() {
                    return task == null || task.isCancelled();
                }
            };
        }

        private static Consumer<io.papermc.paper.threadedregions.scheduler.ScheduledTask> consumer(Runnable task) {
            return scheduled -> task.run();
        }

        static Task global(Plugin plugin, Runnable task, long delay) {
            if (delay <= 0L) {
                return wrap(Bukkit.getGlobalRegionScheduler().run(plugin, consumer(task)));
            }
            return wrap(Bukkit.getGlobalRegionScheduler().runDelayed(plugin, consumer(task), delay));
        }

        static Task globalTimer(Plugin plugin, Runnable task, long delay, long period) {
            return wrap(Bukkit.getGlobalRegionScheduler()
                    .runAtFixedRate(plugin, consumer(task), Math.max(1L, delay), Math.max(1L, period)));
        }

        static Task async(Plugin plugin, Runnable task) {
            return wrap(Bukkit.getAsyncScheduler().runNow(plugin, consumer(task)));
        }

        static Task entity(Plugin plugin, Entity entity, Runnable task, long delay) {
            return wrap(entity.getScheduler().runDelayed(plugin, consumer(task), null, Math.max(1L, delay)));
        }

        static Task entityTimer(Plugin plugin, Entity entity, Runnable task, long delay, long period) {
            return wrap(entity.getScheduler()
                    .runAtFixedRate(plugin, consumer(task), null, Math.max(1L, delay), Math.max(1L, period)));
        }

        static Task region(Plugin plugin, Location location, Runnable task, long delay) {
            if (delay <= 0L) {
                return wrap(Bukkit.getRegionScheduler().run(plugin, location, consumer(task)));
            }
            return wrap(Bukkit.getRegionScheduler().runDelayed(plugin, location, consumer(task), delay));
        }

        static boolean owns(Location location) {
            return Bukkit.isOwnedByCurrentRegion(location);
        }

        static void cancelAll(Plugin plugin) {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        }
    }
}
