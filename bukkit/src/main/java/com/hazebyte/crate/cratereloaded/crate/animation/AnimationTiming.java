package com.hazebyte.crate.cratereloaded.crate.animation;

import com.hazebyte.crate.cratereloaded.CorePlugin;
import com.hazebyte.crate.cratereloaded.compat.Scheduler;
import org.bukkit.plugin.Plugin;

/**
 * Lag compensation for crate animations (#546, {@code crate.lag-compensation}). Below 20 TPS the wait between frames
 * is shortened in proportion, so an animation takes about the same real time. Only the delay changes: the frames and
 * the prize are exactly what they would be without lag.
 */
public final class AnimationTiming {

    private static final int SAMPLES = 100;
    private static final long[] tickTimes = new long[SAMPLES];
    private static int next;
    private static int filled;
    private static Scheduler.Task monitor;

    private AnimationTiming() {}

    /** Starts measuring the server's TPS (one cheap task per tick). */
    public static synchronized void start(Plugin plugin) {
        stop();
        next = 0;
        filled = 0;
        monitor = Scheduler.runTimer(plugin, AnimationTiming::recordTick, 1L, 1L);
    }

    public static synchronized void stop() {
        if (monitor != null) {
            monitor.cancel();
            monitor = null;
        }
    }

    private static synchronized void recordTick() {
        recordTick(System.nanoTime());
    }

    static synchronized void recordTick(long nanos) {
        tickTimes[next] = nanos;
        next = (next + 1) % SAMPLES;
        if (filled < SAMPLES) {
            filled++;
        }
    }

    /** The measured ticks per second over the last 5 seconds at most, capped at 20; 20 until measured. */
    public static synchronized double tps() {
        if (filled < 20) {
            return 20;
        }
        int newest = (next - 1 + SAMPLES) % SAMPLES;
        int oldest = filled < SAMPLES ? 0 : next;
        long span = tickTimes[newest] - tickTimes[oldest];
        if (span <= 0) {
            return 20;
        }
        double tps = (filled - 1) * 1_000_000_000.0 / span;
        return Math.min(20, tps);
    }

    /** The scheduler delay for an animation step of {@code ticks} ticks. */
    public static long delay(long ticks) {
        if (ticks <= 1
                || monitor == null
                || !CorePlugin.getPlugin().getSettings().isAnimationLagCompensation()) {
            return ticks;
        }
        return scaled(ticks, tps());
    }

    static long scaled(long ticks, double tps) {
        if (tps >= 19.5) {
            return ticks;
        }
        return Math.max(1, Math.round(ticks * tps / 20.0));
    }

    static synchronized void reset() {
        next = 0;
        filled = 0;
    }
}
