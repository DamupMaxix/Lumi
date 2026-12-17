package cn.nukkit.utils;

import java.time.Duration;

/**
 * Conversions between real time and server ticks (20 ticks = 1 second).
 */
public final class Ticks {
    public static final int PER_SECOND = 20;

    private Ticks() {
    }

    public static int seconds(double seconds) {
        if (Double.isNaN(seconds) || seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0: " + seconds);
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.round(seconds * PER_SECOND));
    }

    public static int minutes(double minutes) {
        return seconds(minutes * 60);
    }

    public static int of(Duration duration) {
        if (duration.isNegative()) {
            throw new IllegalArgumentException("duration must not be negative: " + duration);
        }
        return (int) Math.min(Integer.MAX_VALUE, duration.toMillis() / 50);
    }

    public static Duration toDuration(int ticks) {
        return Duration.ofMillis(ticks * 50L);
    }
}
