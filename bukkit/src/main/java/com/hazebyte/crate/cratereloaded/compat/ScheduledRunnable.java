package com.hazebyte.crate.cratereloaded.compat;

import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

/**
 * A drop-in for {@code BukkitRunnable} that schedules through {@link Scheduler}, so it also runs on Folia.
 * A runnable that works on one player returns it from {@link #owner()}, and on Folia it then runs on that
 * player's thread.
 */
public abstract class ScheduledRunnable implements Runnable {

    private Scheduler.Task task;
    private boolean cancelled;

    /** The entity this work belongs to, or {@code null} for plugin-wide work. */
    protected Entity owner() {
        return null;
    }

    public synchronized Scheduler.Task runTaskLater(Plugin plugin, long delay) {
        checkNotScheduled();
        Entity owner = owner();
        task = owner != null ? Scheduler.runLater(plugin, owner, this, delay) : Scheduler.runLater(plugin, this, delay);
        return task;
    }

    public synchronized Scheduler.Task runTask(Plugin plugin) {
        return runTaskLater(plugin, 0L);
    }

    public synchronized Scheduler.Task runTaskTimer(Plugin plugin, long delay, long period) {
        checkNotScheduled();
        Entity owner = owner();
        task = owner != null
                ? Scheduler.runTimer(plugin, owner, this, delay, period)
                : Scheduler.runTimer(plugin, this, delay, period);
        return task;
    }

    public synchronized void cancel() {
        cancelled = true;
        if (task != null) {
            task.cancel();
        }
    }

    public synchronized boolean isCancelled() {
        return cancelled;
    }

    private void checkNotScheduled() {
        if (task != null) {
            throw new IllegalStateException("Already scheduled");
        }
    }
}
