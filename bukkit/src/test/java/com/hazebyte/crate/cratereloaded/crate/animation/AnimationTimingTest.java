package com.hazebyte.crate.cratereloaded.crate.animation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** #546: lag compensation shortens the wait between frames in proportion to the TPS, never below one tick. */
class AnimationTimingTest {

    @AfterEach
    void reset() {
        AnimationTiming.reset();
    }

    @Test
    void scaled_followsTheTps() {
        Assertions.assertEquals(4, AnimationTiming.scaled(4, 20));
        Assertions.assertEquals(4, AnimationTiming.scaled(4, 19.8), "about 20 TPS is no lag");
        Assertions.assertEquals(2, AnimationTiming.scaled(4, 10));
        Assertions.assertEquals(1, AnimationTiming.scaled(2, 5), "never below one tick");
        Assertions.assertEquals(10, AnimationTiming.scaled(20, 10));
    }

    @Test
    void tps_isMeasuredFromTickTimes() {
        Assertions.assertEquals(20, AnimationTiming.tps(), 0.001, "20 until measured");
        long nanos = 0;
        for (int i = 0; i < 100; i++) {
            AnimationTiming.recordTick(nanos);
            nanos += 100_000_000L; // 100 ms per tick = 10 TPS
        }
        Assertions.assertEquals(10, AnimationTiming.tps(), 0.01);

        for (int i = 0; i < 100; i++) {
            AnimationTiming.recordTick(nanos);
            nanos += 50_000_000L; // 50 ms = 20 TPS
        }
        Assertions.assertEquals(20, AnimationTiming.tps(), 0.01);
    }
}
