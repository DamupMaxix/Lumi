package cn.nukkit.utils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe cooldown tracker keyed by anything (player UUID, name, ability id...).
 * Time is measured in milliseconds of real time, so it does not depend on server lag.
 *
 * <pre>{@code
 * Cooldowns<UUID> dash = new Cooldowns<>();
 * if (dash.tryUse(player.getUniqueId(), Duration.ofSeconds(5))) { ... }
 * }</pre>
 */
public final class Cooldowns<K> {
    private final Map<K, Long> readyAt = new ConcurrentHashMap<>();
    private final java.util.function.LongSupplier clock;

    public Cooldowns() {
        this(System::currentTimeMillis);
    }

    /** For tests: custom clock in milliseconds. */
    Cooldowns(java.util.function.LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Atomically checks and starts the cooldown.
     *
     * @return true if the key was ready (the cooldown is now running), false if it is still cooling down
     */
    public boolean tryUse(K key, java.time.Duration cooldown) {
        long now = clock.getAsLong();
        long until = now + cooldown.toMillis();
        boolean[] used = {false};
        readyAt.compute(key, (k, old) -> {
            if (old == null || old <= now) {
                used[0] = true;
                return until;
            }
            return old;
        });
        return used[0];
    }

    public boolean isReady(K key) {
        Long until = readyAt.get(key);
        return until == null || until <= clock.getAsLong();
    }

    /** Milliseconds until the key is ready again, 0 if ready. */
    public long remainingMillis(K key) {
        Long until = readyAt.get(key);
        if (until == null) return 0;
        return Math.max(0, until - clock.getAsLong());
    }

    public void reset(K key) {
        readyAt.remove(key);
    }

    public void clear() {
        readyAt.clear();
    }

    /** Removes finished cooldowns, call now and then to free memory. */
    public void purgeExpired() {
        long now = clock.getAsLong();
        readyAt.values().removeIf(until -> until <= now);
    }
}
