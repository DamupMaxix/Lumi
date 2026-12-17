package cn.nukkit.level;

/**
 * Named moments and phases of the Minecraft day (24000 ticks).
 * <p>
 * {@link #ticks()} is the tick that {@link Level#setTime(TimeOfDay)} sets, {@link #phaseAt(int)}
 * tells which phase a world time belongs to.
 */
public enum TimeOfDay {
    /** Morning, 1000 ticks. Phase: DAY. */
    DAY(Level.TIME_DAY),
    /** Noon, 6000 ticks. Phase: DAY. */
    NOON(Level.TIME_NOON),
    /** Sunset starts, 12000 ticks. Phase: SUNSET. */
    SUNSET(Level.TIME_SUNSET),
    /** Night starts, 13000 ticks. Phase: NIGHT. */
    NIGHT(Level.TIME_NIGHT),
    /** Midnight, 18000 ticks. Phase: NIGHT. */
    MIDNIGHT(Level.TIME_MIDNIGHT),
    /** Sunrise starts, 23000 ticks. Phase: SUNRISE. */
    SUNRISE(Level.TIME_SUNRISE);

    private final int ticks;

    TimeOfDay(int ticks) {
        this.ticks = ticks;
    }

    public int ticks() {
        return ticks;
    }

    /**
     * Day phases: DAY 0-11999, SUNSET 12000-12999, NIGHT 13000-22999, SUNRISE 23000-23999.
     * A time outside 0-23999 is wrapped first.
     */
    public enum Phase {
        DAY, SUNSET, NIGHT, SUNRISE
    }

    public static Phase phaseAt(int time) {
        int t = normalize(time);
        if (t < Level.TIME_SUNSET) return Phase.DAY;
        if (t < Level.TIME_NIGHT) return Phase.SUNSET;
        if (t < Level.TIME_SUNRISE) return Phase.NIGHT;
        return Phase.SUNRISE;
    }

    /** Wraps any time (also negative) into 0..23999. */
    public static int normalize(int time) {
        return Math.floorMod(time, Level.TIME_FULL);
    }
}
