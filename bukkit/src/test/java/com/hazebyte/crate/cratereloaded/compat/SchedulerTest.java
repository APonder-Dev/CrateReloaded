package com.hazebyte.crate.cratereloaded.compat;

import com.hazebyte.crate.BukkitTest;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** #592: the scheduler the plugin uses on every server type (here not Folia, so the Bukkit scheduler). */
class SchedulerTest extends BukkitTest {

    @Test
    void notFolia() {
        Assertions.assertFalse(Scheduler.isFolia());
    }

    @Test
    void delayedAndEntityTasksRun() {
        AtomicInteger runs = new AtomicInteger();
        PlayerMock player = server.addPlayer();
        Scheduler.runLater(plugin, runs::incrementAndGet, 2L);
        Scheduler.run(plugin, player, runs::incrementAndGet);
        server.getScheduler().performTicks(3);
        Assertions.assertEquals(2, runs.get());
    }

    @Test
    void timersRepeatUntilCancelled() {
        AtomicInteger runs = new AtomicInteger();
        Scheduler.Task task = Scheduler.runTimer(plugin, runs::incrementAndGet, 1L, 1L);
        server.getScheduler().performTicks(3);
        task.cancel();
        int seen = runs.get();
        server.getScheduler().performTicks(3);
        Assertions.assertTrue(seen >= 2);
        Assertions.assertEquals(seen, runs.get());
        Assertions.assertTrue(task.isCancelled());
    }

    @Test
    void scheduledRunnable_cancelledBeforeItRuns() {
        AtomicInteger runs = new AtomicInteger();
        ScheduledRunnable runnable = new ScheduledRunnable() {
            @Override
            public void run() {
                runs.incrementAndGet();
            }
        };
        runnable.runTaskLater(plugin, 2L);
        Assertions.assertThrows(IllegalStateException.class, () -> runnable.runTaskLater(plugin, 2L));
        runnable.cancel();
        server.getScheduler().performTicks(4);
        Assertions.assertEquals(0, runs.get());
        Assertions.assertTrue(runnable.isCancelled());
    }
}
