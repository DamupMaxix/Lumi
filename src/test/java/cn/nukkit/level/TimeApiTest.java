package cn.nukkit.level;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TimeApiTest {

    @Test
    void phasesCoverWholeDay() {
        assertEquals(TimeOfDay.Phase.DAY, TimeOfDay.phaseAt(0));
        assertEquals(TimeOfDay.Phase.DAY, TimeOfDay.phaseAt(11999));
        assertEquals(TimeOfDay.Phase.SUNSET, TimeOfDay.phaseAt(12000));
        assertEquals(TimeOfDay.Phase.SUNSET, TimeOfDay.phaseAt(12999));
        assertEquals(TimeOfDay.Phase.NIGHT, TimeOfDay.phaseAt(13000));
        assertEquals(TimeOfDay.Phase.NIGHT, TimeOfDay.phaseAt(22999));
        assertEquals(TimeOfDay.Phase.SUNRISE, TimeOfDay.phaseAt(23000));
        assertEquals(TimeOfDay.Phase.SUNRISE, TimeOfDay.phaseAt(23999));
    }

    @Test
    void phaseWrapsOutOfRangeTimes() {
        assertEquals(TimeOfDay.Phase.DAY, TimeOfDay.phaseAt(24000));
        assertEquals(TimeOfDay.Phase.NIGHT, TimeOfDay.phaseAt(24000 + 18000));
        assertEquals(TimeOfDay.Phase.SUNRISE, TimeOfDay.phaseAt(-1));
        assertEquals(23999, TimeOfDay.normalize(-1));
        assertEquals(0, TimeOfDay.normalize(24000));
        assertEquals(1000, TimeOfDay.normalize(-47000));
    }

    @Test
    void namedMomentsMatchLevelConstants() {
        assertEquals(Level.TIME_DAY, TimeOfDay.DAY.ticks());
        assertEquals(Level.TIME_NOON, TimeOfDay.NOON.ticks());
        assertEquals(Level.TIME_SUNSET, TimeOfDay.SUNSET.ticks());
        assertEquals(Level.TIME_NIGHT, TimeOfDay.NIGHT.ticks());
        assertEquals(Level.TIME_MIDNIGHT, TimeOfDay.MIDNIGHT.ticks());
        assertEquals(Level.TIME_SUNRISE, TimeOfDay.SUNRISE.ticks());
        for (TimeOfDay t : TimeOfDay.values()) {
            assertTrue(t.ticks() >= 0 && t.ticks() < Level.TIME_FULL);
        }
    }

    @Test
    void triggerCrossingWithoutWrap() {
        assertTrue(TimeTrigger.crossed(100, 105, 103));
        assertTrue(TimeTrigger.crossed(100, 105, 105), "end is inclusive");
        assertFalse(TimeTrigger.crossed(100, 105, 100), "start is exclusive");
        assertFalse(TimeTrigger.crossed(100, 105, 99));
        assertFalse(TimeTrigger.crossed(100, 105, 106));
        assertFalse(TimeTrigger.crossed(100, 100, 100), "no movement passes nothing");
    }

    @Test
    void triggerCrossingAcrossMidnight() {
        assertTrue(TimeTrigger.crossed(23998, 2, 23999));
        assertTrue(TimeTrigger.crossed(23998, 2, 0));
        assertTrue(TimeTrigger.crossed(23998, 2, 2));
        assertFalse(TimeTrigger.crossed(23998, 2, 3));
        assertFalse(TimeTrigger.crossed(23998, 2, 23998));
        assertFalse(TimeTrigger.crossed(23998, 2, 12000));
    }

    @Test
    void everyTickFiresEachTriggerOncePerDay() {
        // one full day in steps of 1 and of 7: every time value is passed exactly once
        for (int step : new int[]{1, 7, 20}) {
            int[] hits = new int[24000];
            int time = 5;
            for (int i = 0; i < 24000 / step * step; i += step) {
                int next = (time + step) % 24000;
                for (int t = 0; t < 24000; t++) {
                    if (TimeTrigger.crossed(time, next, t)) hits[t]++;
                }
                time = next;
            }
            int total = 24000 / step * step;
            int sum = 0;
            for (int h : hits) { assertTrue(h <= 1, "a time must not be passed twice in one day"); sum += h; }
            assertEquals(total, sum);
        }
    }
}
