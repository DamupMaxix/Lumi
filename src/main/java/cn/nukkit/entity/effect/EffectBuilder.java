package cn.nukkit.entity.effect;

import cn.nukkit.utils.Ticks;

import java.time.Duration;

/**
 * Fluent builder for {@link Effect}.
 *
 * <pre>{@code
 * Effect e = Effect.builder(EffectType.SPEED).seconds(30).level(2).hideParticles().build();
 * }</pre>
 */
public final class EffectBuilder {
    private final EffectType type;
    private int duration = 600;
    private int amplifier = 0;
    private boolean visible = true;
    private boolean ambient = false;

    EffectBuilder(EffectType type) {
        if (type == null) throw new IllegalArgumentException("type");
        this.type = type;
    }

    public EffectBuilder ticks(int ticks) {
        if (ticks < 0) throw new IllegalArgumentException("ticks must be >= 0");
        this.duration = ticks;
        return this;
    }

    public EffectBuilder seconds(double seconds) {
        this.duration = Ticks.seconds(seconds);
        return this;
    }

    public EffectBuilder duration(Duration duration) {
        this.duration = Ticks.of(duration);
        return this;
    }

    /** Amplifier, 0 = level I. */
    public EffectBuilder amplifier(int amplifier) {
        this.amplifier = amplifier;
        return this;
    }

    /** Effect level as players see it: 1 = level I. */
    public EffectBuilder level(int level) {
        if (level < 1) throw new IllegalArgumentException("level must be >= 1");
        this.amplifier = level - 1;
        return this;
    }

    public EffectBuilder hideParticles() {
        this.visible = false;
        return this;
    }

    public EffectBuilder visible(boolean visible) {
        this.visible = visible;
        return this;
    }

    public EffectBuilder ambient(boolean ambient) {
        this.ambient = ambient;
        return this;
    }

    public Effect build() {
        return Effect.get(type).setDuration(duration).setAmplifier(amplifier).setVisible(visible).setAmbient(ambient);
    }
}
