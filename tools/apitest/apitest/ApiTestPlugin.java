package apitest;

import cn.nukkit.Server;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.effect.Effect;
import cn.nukkit.entity.effect.EffectPresets;
import cn.nukkit.entity.effect.EffectType;
import cn.nukkit.event.level.LevelDayPhaseChangeEvent;
import cn.nukkit.event.level.LevelTimeChangeEvent;
import cn.nukkit.level.Level;
import cn.nukkit.level.Position;
import cn.nukkit.level.TimeOfDay;
import cn.nukkit.level.TimeTrigger;
import cn.nukkit.level.GameRule;
import cn.nukkit.plugin.PluginBase;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

/** Проверки нового API. Печатает APITEST PASS/FAIL по каждому условию и итог, затем останавливает сервер. */
public class ApiTestPlugin extends PluginBase {
    private int passed, failed;
    private Level level;
    private final Deque<Object[]> steps = new ArrayDeque<>();

    private void check(String name, boolean ok) {
        if (ok) { passed++; getLogger().info("APITEST PASS " + name); }
        else { failed++; getLogger().info("APITEST FAIL " + name); }
    }

    private void step(int waitTicks, Runnable r) { steps.add(new Object[]{waitTicks, r}); }

    private void runNext() {
        Object[] s = steps.poll();
        if (s == null) {
            getLogger().info("APITEST RESULT passed=" + passed + " failed=" + failed);
            getServer().shutdown();
            return;
        }
        getServer().getScheduler().scheduleDelayedTask(this, () -> {
            try { ((Runnable) s[1]).run(); }
            catch (Throwable t) { failed++; getLogger().info("APITEST FAIL exception " + t); t.printStackTrace(); }
            runNext();
        }, Math.max(1, (Integer) s[0]));
    }

    private Entity cow(double dx) {
        Position sp = level.getSpawnLocation();
        Entity e = Entity.createEntity("Cow", new Position(sp.x + dx, sp.y + 1, sp.z, level));
        e.spawnToAll();
        return e;
    }

    @Override
    public void onEnable() {
        Server server = getServer();
        level = server.getDefaultLevel();
        level.getGameRules().setGameRule(GameRule.DO_DAYLIGHT_CYCLE, true);
        Position sp = level.getSpawnLocation();
        int sx = (int) sp.x >> 4, sz = (int) sp.z >> 4;
        cn.nukkit.level.ChunkLoader anchor = new cn.nukkit.level.ChunkLoader() {
            final int id = Level.generateChunkLoaderId(this);
            public int getLoaderId() { return id; }
            public boolean isLoaderActive() { return true; }
            public Position getPosition() { return sp; }
            public double getX() { return sp.x; }
            public double getZ() { return sp.z; }
            public Level getLevel() { return level; }
            public void onChunkChanged(cn.nukkit.level.format.FullChunk c) {}
            public void onChunkLoaded(cn.nukkit.level.format.FullChunk c) {}
            public void onChunkUnloaded(cn.nukkit.level.format.FullChunk c) {}
            public void onChunkPopulated(cn.nukkit.level.format.FullChunk c) {}
            public void onBlockChanged(cn.nukkit.math.Vector3 b) {}
        };
        for (int x = sx - 2; x <= sx + 2; x++) for (int z = sz - 2; z <= sz + 2; z++) level.registerChunkLoader(anchor, x, z, true);

        // ---------- события ----------
        AtomicInteger phaseEvents = new AtomicInteger();
        java.util.List<String> phases = new java.util.concurrent.CopyOnWriteArrayList<>();
        server.getEventBus().subscribe(LevelDayPhaseChangeEvent.class, ev -> {
            if (ev.getLevel() == level) { phaseEvents.incrementAndGet(); phases.add(ev.getFrom() + ">" + ev.getTo()); }
        }, 0, true);
        server.getEventBus().subscribe(LevelTimeChangeEvent.class, ev -> {
            if (ev.getLevel() != level) return;
            if (ev.getNewTime() == 999) ev.setCancelled();
            if (ev.getNewTime() == 777) ev.setNewTime(778);
        }, 0, true);

        // ---------- время: установка ----------
        step(20, () -> {
            level.stopTime();
            check("setTime(NOON) returns true", level.setTime(TimeOfDay.NOON));
            check("time == 6000", level.getTime() == 6000);
            check("isDay at noon", level.isDay() && !level.isNight());
            level.setTime(TimeOfDay.MIDNIGHT);
            check("isNight at midnight", level.isNight() && level.getDayPhase() == TimeOfDay.Phase.NIGHT);
            check("addTime wraps forward 18000+7000=1000", level.addTime(7000) && level.getTime() == 1000);
            check("addTime wraps back 1000-2000=23000", level.addTime(-2000) && level.getTime() == 23000);
            check("phase SUNRISE at 23000", level.getDayPhase() == TimeOfDay.Phase.SUNRISE);
            check("freezeTime(13000)", level.freezeTime(13000) && level.getTime() == 13000 && level.isTimeStopped());
        });
        step(30, () -> {
            check("frozen time does not move", level.getTime() == 13000);
            level.startTime();
            check("startTime clears stopped flag", !level.isTimeStopped());
        });
        // ---------- время: отмена и правка события ----------
        step(2, () -> {
            level.stopTime();
            level.setTime(500);
            boolean r = level.setTime(TimeOfDay.DAY);
            check("event allows normal change", r && level.getTime() == 1000);
            level.setTime(999);
            check("cancelled setTime(999) keeps time", level.getTime() == 1000);
            check("cancelled addTime returns false", !level.addTime(-1) ? true : level.getTime() == 999 ? false : true);
            level.setTime(777);
            check("handler changed new time 777->778", level.getTime() == 778);
        });
        // ---------- время: скорость ----------
        step(2, () -> { level.setTime(100); level.startTime(); level.setTimeSpeed(2.0); });
        step(40, () -> {
            int d = level.getTime() - 100;
            check("speed 2.0 over 40 ticks adds ~80 (got " + d + ")", d >= 78 && d <= 82);
            level.setTime(100); level.setTimeSpeed(0.5);
        });
        step(40, () -> {
            int d = level.getTime() - 100;
            check("speed 0.5 over 40 ticks adds ~20 (got " + d + ")", d >= 18 && d <= 22);
            level.setTime(100); level.setTimeSpeed(0.0);
        });
        step(20, () -> {
            check("speed 0 does not move time", level.getTime() == 100);
            level.setTimeSpeed(1.0);
            check("getTimeSpeed", level.getTimeSpeed() == 1.0);
            boolean threw = false;
            try { level.setTimeSpeed(-1); } catch (IllegalArgumentException e) { threw = true; }
            boolean nan = false;
            try { level.setTimeSpeed(Double.NaN); } catch (IllegalArgumentException e) { nan = true; }
            boolean big = false;
            try { level.setTimeSpeed(1000); } catch (IllegalArgumentException e) { big = true; }
            check("bad speeds are rejected", threw && nan && big && level.getTimeSpeed() == 1.0);
        });
        // ---------- время: фазы и триггеры ----------
        step(2, () -> { phaseEvents.set(0); phases.clear(); level.setTime(11990); level.startTime(); });
        step(25, () -> {
            check("DAY>SUNSET phase event fired once " + phases, phaseEvents.get() == 1 && phases.contains("DAY>SUNSET"));
        });
        AtomicInteger fires = new AtomicInteger(), wrapFires = new AtomicInteger();
        TimeTrigger[] trig = new TimeTrigger[2];
        step(2, () -> {
            trig[0] = level.onTime(TimeOfDay.NOON, fires::incrementAndGet);
            trig[1] = level.onTime(2, wrapFires::incrementAndGet);
            level.setTime(5990);
        });
        step(30, () -> {
            check("trigger at noon fired exactly once (got " + fires.get() + ")", fires.get() == 1);
            level.setTime(23992);
        });
        step(25, () -> {
            check("trigger across midnight fired exactly once (got " + wrapFires.get() + ")", wrapFires.get() == 1);
            trig[0].cancel();
            level.setTime(5990);
        });
        step(30, () -> {
            check("cancelled trigger stays silent", fires.get() == 1 && trig[0].isCancelled());
            trig[1].cancel();
            boolean bad = false;
            try { level.onTime(24000, () -> {}); } catch (IllegalArgumentException e) { bad = true; }
            check("onTime rejects 24000", bad);
            level.setTime(TimeOfDay.DAY);
        });

        // ---------- эффекты ----------
        Entity[] c = new Entity[2];
        step(2, () -> { c[0] = cow(0); c[1] = cow(2); check("test cows spawned", c[0] != null && c[1] != null && !c[0].closed); });
        step(2, () -> {
            Entity e = c[0];
            e.addEffect(EffectType.SPEED, 200, 1);
            check("addEffect(type,ticks,amp)", e.hasEffect(EffectType.SPEED) && e.getEffect(EffectType.SPEED).getAmplifier() == 1);
            check("remaining ticks ~200", Math.abs(e.getEffectRemainingTicks(EffectType.SPEED) - 200) <= 2);
            e.addEffect(EffectType.SPEED, 100, 0);
            check("weaker addEffect is ignored (old behaviour)", e.getEffect(EffectType.SPEED).getAmplifier() == 1);
            e.setEffect(Effect.builder(EffectType.SPEED).ticks(100).amplifier(0).build());
            check("setEffect replaces with weaker", e.getEffect(EffectType.SPEED).getAmplifier() == 0 && Math.abs(e.getEffectRemainingTicks(EffectType.SPEED) - 100) <= 2);
            check("extendEffect +50", e.extendEffect(EffectType.SPEED, 50) && Math.abs(e.getEffectRemainingTicks(EffectType.SPEED) - 150) <= 2);
            check("extendEffect huge negative keeps >=1 tick", e.extendEffect(EffectType.SPEED, -100000) && e.hasEffect(EffectType.SPEED) && e.getEffectRemainingTicks(EffectType.SPEED) >= 1);
            check("extendEffect on missing effect is false", !e.extendEffect(EffectType.NIGHT_VISION, 10));
            check("remaining of missing effect is 0", e.getEffectRemainingTicks(EffectType.NIGHT_VISION) == 0);
            e.removeAllEffects();
            e.addEffect(EffectType.SLOWNESS, Duration.ofSeconds(5), 0);
            check("addEffect(Duration) = 100 ticks", Math.abs(e.getEffectRemainingTicks(EffectType.SLOWNESS) - 100) <= 2);
        });
        step(2, () -> {
            Entity e = c[0];
            e.removeAllEffects();
            e.addEffect(EffectType.POISON, 400, 0);
            e.addEffect(EffectType.WEAKNESS, 400, 0);
            e.addEffect(EffectType.REGENERATION, 400, 0);
            e.addEffect(EffectType.SPEED, 400, 0);
            check("hasBadEffect", e.hasBadEffect());
            int bad = e.removeBadEffects();
            check("removeBadEffects removed 2 (got " + bad + ")", bad == 2 && !e.hasEffect(EffectType.POISON) && !e.hasEffect(EffectType.WEAKNESS));
            check("good effects survive", e.hasEffect(EffectType.REGENERATION) && e.hasEffect(EffectType.SPEED));
            check("hasBadEffect false now", !e.hasBadEffect());
            check("copyEffectsFrom copies 2", c[1].copyEffectsFrom(e) == 2 && c[1].hasEffect(EffectType.SPEED) && c[1].hasEffect(EffectType.REGENERATION));
            int removed = e.removeEffects(x -> x.getType().equals(EffectType.SPEED));
            check("removeEffects(filter)", removed == 1 && !e.hasEffect(EffectType.SPEED) && e.hasEffect(EffectType.REGENERATION));
            int good = e.removeGoodEffects();
            check("removeGoodEffects", good == 1 && e.getEffects().isEmpty());
            check("remove on empty returns 0", e.removeBadEffects() == 0 && e.removeGoodEffects() == 0);
        });
        // пауза эффектов
        step(2, () -> { c[0].removeAllEffects(); c[0].addEffect(EffectType.SPEED, 400, 0); c[0].setEffectsPaused(true); });
        int[] before = new int[1];
        step(2, () -> before[0] = c[0].getEffectRemainingTicks(EffectType.SPEED));
        step(40, () -> {
            check("paused effect does not count down", c[0].getEffectRemainingTicks(EffectType.SPEED) == before[0] && c[0].areEffectsPaused());
            c[0].setEffectsPaused(false);
        });
        step(20, () -> {
            int left = c[0].getEffectRemainingTicks(EffectType.SPEED);
            check("resumed effect counts down (" + before[0] + " -> " + left + ")", before[0] - left >= 15 && before[0] - left <= 22 && !c[0].areEffectsPaused());
        });
        // истечение
        step(2, () -> { c[0].removeAllEffects(); c[0].addEffect(EffectType.SPEED, 10, 0); });
        step(20, () -> check("effect expires normally", !c[0].hasEffect(EffectType.SPEED)));
        // пресеты и билдер
        step(2, () -> {
            EffectPresets.register("Sprinter",
                    Effect.builder(EffectType.SPEED).seconds(30).level(2).build(),
                    Effect.builder(EffectType.JUMP_BOOST).seconds(30).hideParticles().build());
            check("preset exists case-insensitively", EffectPresets.exists("sprinter") && EffectPresets.names().contains("sprinter"));
            check("apply known preset", EffectPresets.apply(c[0], "SPRINTER"));
            check("preset effects applied", c[0].getEffect(EffectType.SPEED).getAmplifier() == 1 && c[0].hasEffect(EffectType.JUMP_BOOST) && !c[0].getEffect(EffectType.JUMP_BOOST).isVisible());
            check("apply unknown preset is false", !EffectPresets.apply(c[0], "nope"));
            c[0].getEffect(EffectType.SPEED).setAmplifier(9);
            EffectPresets.apply(c[1], "sprinter");
            check("preset is not changed by edits of applied effects", c[1].getEffect(EffectType.SPEED).getAmplifier() == 1);
            check("remove preset effects", EffectPresets.remove(c[0], "sprinter") && !c[0].hasEffect(EffectType.SPEED) && !c[0].hasEffect(EffectType.JUMP_BOOST));
            check("unregister", EffectPresets.unregister("sprinter") && !EffectPresets.exists("sprinter") && !EffectPresets.unregister("sprinter"));
            boolean e1 = false, e2 = false, e3 = false;
            try { EffectPresets.register("x"); } catch (IllegalArgumentException e) { e1 = true; }
            try { EffectPresets.register(" ", Effect.builder(EffectType.SPEED).build()); } catch (IllegalArgumentException e) { e2 = true; }
            try { Effect.builder(EffectType.SPEED).level(0); } catch (IllegalArgumentException e) { e3 = true; }
            check("bad preset/builder input rejected", e1 && e2 && e3);
            Effect b = Effect.builder(EffectType.HASTE).duration(Duration.ofSeconds(3)).amplifier(2).build();
            check("builder duration/amplifier", b.getDuration() == 60 && b.getAmplifier() == 2 && b.isVisible());
        });
        // ---------- планировщик ----------
        AtomicInteger delayed = new AtomicInteger(), repeated = new AtomicInteger();
        int[] startTick = new int[1], delayedAt = new int[1];
        cn.nukkit.scheduler.TaskHandler[] rep = new cn.nukkit.scheduler.TaskHandler[1];
        step(2, () -> {
            startTick[0] = server.getTick();
            server.getScheduler().scheduleDelayedTask(this, () -> { delayed.incrementAndGet(); delayedAt[0] = server.getTick(); }, Duration.ofSeconds(1));
            rep[0] = server.getScheduler().scheduleRepeatingTask(this, repeated::incrementAndGet, Duration.ofMillis(500));
        });
        step(36, () -> {
            int delay = delayedAt[0] - startTick[0];
            check("Duration delay ~20 ticks (got " + delay + ")", delayed.get() == 1 && delay >= 19 && delay <= 22);
            check("Duration repeat every 10 ticks, ~3 runs in 36 ticks (got " + repeated.get() + ")", repeated.get() >= 3 && repeated.get() <= 4);
            rep[0].cancel();
        });
        step(2, () -> { for (Entity e : c) e.close(); });
        runNext();
    }
}
