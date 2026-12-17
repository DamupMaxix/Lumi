package cn.nukkit.entity.effect;

import cn.nukkit.entity.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Named bundles of effects that plugins register once and apply to any entity by name.
 * Names are case-insensitive. Thread-safe.
 *
 * <pre>{@code
 * EffectPresets.register("sprinter",
 *     Effect.builder(EffectType.SPEED).seconds(30).level(2).build(),
 *     Effect.builder(EffectType.JUMP_BOOST).seconds(30).build());
 * EffectPresets.apply(player, "sprinter");
 * }</pre>
 */
public final class EffectPresets {
    private static final Map<String, List<Effect>> PRESETS = new ConcurrentHashMap<>();

    private EffectPresets() {
    }

    private static String key(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("preset name must not be empty");
        return name.toLowerCase(java.util.Locale.ROOT);
    }

    /** Registers or replaces a preset. The effects are copied, later changes to the arguments do not affect it. */
    public static void register(String name, Effect... effects) {
        if (effects == null || effects.length == 0) throw new IllegalArgumentException("a preset needs at least one effect");
        List<Effect> copy = new ArrayList<>(effects.length);
        for (Effect e : effects) {
            if (e == null) throw new IllegalArgumentException("effect must not be null");
            copy.add(e.clone());
        }
        PRESETS.put(key(name), Collections.unmodifiableList(copy));
    }

    public static boolean unregister(String name) {
        return PRESETS.remove(key(name)) != null;
    }

    public static boolean exists(String name) {
        return PRESETS.containsKey(key(name));
    }

    public static Set<String> names() {
        return Collections.unmodifiableSet(PRESETS.keySet());
    }

    /**
     * Applies every effect of the preset with {@link Entity#setEffect(Effect)} (replaces existing ones).
     *
     * @return false if there is no such preset
     */
    public static boolean apply(Entity entity, String name) {
        List<Effect> list = PRESETS.get(key(name));
        if (list == null) return false;
        for (Effect e : list) {
            entity.setEffect(e.clone());
        }
        return true;
    }

    /** Removes the effects of the preset from the entity. */
    public static boolean remove(Entity entity, String name) {
        List<Effect> list = PRESETS.get(key(name));
        if (list == null) return false;
        for (Effect e : list) {
            entity.removeEffect(e.getType());
        }
        return true;
    }
}
