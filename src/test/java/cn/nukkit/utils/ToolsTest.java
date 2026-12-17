package cn.nukkit.utils;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

public class ToolsTest {

    @Test
    void ticksConversions() {
        assertEquals(20, Ticks.seconds(1));
        assertEquals(30, Ticks.seconds(1.5));
        assertEquals(1200, Ticks.minutes(1));
        assertEquals(0, Ticks.seconds(0));
        assertEquals(100, Ticks.of(Duration.ofSeconds(5)));
        assertEquals(1, Ticks.of(Duration.ofMillis(50)));
        assertEquals(0, Ticks.of(Duration.ofMillis(49)));
        assertEquals(Duration.ofSeconds(2), Ticks.toDuration(40));
        assertEquals(Integer.MAX_VALUE, Ticks.seconds(1e12));
        assertEquals(Integer.MAX_VALUE, Ticks.of(Duration.ofDays(100000)));
    }

    @Test
    void ticksRejectBadInput() {
        assertThrows(IllegalArgumentException.class, () -> Ticks.seconds(-1));
        assertThrows(IllegalArgumentException.class, () -> Ticks.seconds(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Ticks.of(Duration.ofSeconds(-1)));
    }

    @Test
    void cooldownBlocksUntilTimePasses() {
        AtomicLong now = new AtomicLong(1000);
        Cooldowns<String> c = new Cooldowns<>(now::get);
        assertTrue(c.isReady("a"));
        assertTrue(c.tryUse("a", Duration.ofSeconds(5)));
        assertFalse(c.tryUse("a", Duration.ofSeconds(5)), "second use during cooldown");
        assertFalse(c.isReady("a"));
        assertEquals(5000, c.remainingMillis("a"));
        assertTrue(c.tryUse("b", Duration.ofSeconds(1)), "other keys are independent");
        now.addAndGet(4999);
        assertFalse(c.isReady("a"));
        assertEquals(1, c.remainingMillis("a"));
        now.addAndGet(1);
        assertTrue(c.isReady("a"));
        assertEquals(0, c.remainingMillis("a"));
        assertTrue(c.tryUse("a", Duration.ofSeconds(5)));
    }

    @Test
    void cooldownResetAndPurge() {
        AtomicLong now = new AtomicLong(0);
        Cooldowns<Integer> c = new Cooldowns<>(now::get);
        c.tryUse(1, Duration.ofSeconds(10));
        c.reset(1);
        assertTrue(c.isReady(1));
        c.tryUse(2, Duration.ofSeconds(1));
        now.addAndGet(2000);
        c.purgeExpired();
        assertTrue(c.isReady(2));
    }

    @Test
    void cooldownIsAtomicUnderThreads() throws Exception {
        Cooldowns<String> c = new Cooldowns<>();
        java.util.concurrent.atomic.AtomicInteger wins = new java.util.concurrent.atomic.AtomicInteger();
        Thread[] ts = new Thread[16];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(() -> { if (c.tryUse("k", Duration.ofMinutes(1))) wins.incrementAndGet(); });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        assertEquals(1, wins.get(), "exactly one thread may win the cooldown");
    }
}
