package cn.nukkit.level;

/**
 * A task that runs every time the natural flow of time passes a given world time (once per game day).
 * Created with {@link Level#onTime(int, Runnable)}.
 */
public final class TimeTrigger {
    private final int time;
    private final Runnable task;
    private volatile boolean cancelled;

    TimeTrigger(int time, Runnable task) {
        this.time = time;
        this.task = task;
    }

    public int getTime() {
        return time;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }

    void run() {
        if (!cancelled) {
            task.run();
        }
    }

    /**
     * True if moving forward from {@code from} (exclusive) to {@code to} (inclusive) passes {@code t};
     * all values are in 0..23999 and the move may wrap past midnight.
     */
    static boolean crossed(int from, int to, int t) {
        if (from == to) {
            return false;
        }
        if (to > from) {
            return t > from && t <= to;
        }
        return t > from || t <= to;
    }
}
