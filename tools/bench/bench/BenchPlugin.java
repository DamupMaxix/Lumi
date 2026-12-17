package bench;

import cn.nukkit.Server;
import cn.nukkit.entity.Entity;
import cn.nukkit.level.Level;
import cn.nukkit.level.Position;
import cn.nukkit.plugin.PluginBase;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Спавнит N сущностей в каждом мире, прогревается, затем измеряет загрузку тика и останавливает сервер.
 * Параметры (-D): bench.entities (на мир), bench.mob, bench.warmup (тики), bench.measure (тики).
 */
public class BenchPlugin extends PluginBase {
    /** Держит чанки загруженными, как это делал бы игрок. */
    static final class Anchor implements cn.nukkit.level.ChunkLoader {
        final Level level; final int id = Level.generateChunkLoaderId(this); final Position pos;
        Anchor(Level level, Position pos) { this.level = level; this.pos = pos; }
        public int getLoaderId() { return id; }
        public boolean isLoaderActive() { return true; }
        public Position getPosition() { return pos; }
        public double getX() { return pos.x; }
        public double getZ() { return pos.z; }
        public Level getLevel() { return level; }
        public void onChunkChanged(cn.nukkit.level.format.FullChunk c) {}
        public void onChunkLoaded(cn.nukkit.level.format.FullChunk c) {}
        public void onChunkUnloaded(cn.nukkit.level.format.FullChunk c) {}
        public void onChunkPopulated(cn.nukkit.level.format.FullChunk c) {}
        public void onBlockChanged(cn.nukkit.math.Vector3 b) {}
    }

    @Override
    public void onEnable() {
        int perLevel = Integer.getInteger("bench.entities", 1500);
        String mob = System.getProperty("bench.mob", "Zombie");
        int warmup = Integer.getInteger("bench.warmup", 600);
        int measure = Integer.getInteger("bench.measure", 1200);
        Server server = getServer();

        getServer().getScheduler().scheduleDelayedTask(this, () -> {
            int total = 0;
            for (Level level : server.getLevels().values()) {
                Position spawn = level.getSpawnLocation();
                Anchor anchor = new Anchor(level, spawn);
                int sx = (int) spawn.x >> 4, sz = (int) spawn.z >> 4;
                for (int cx = sx - 4; cx <= sx + 4; cx++) for (int cz = sz - 4; cz <= sz + 4; cz++) level.registerChunkLoader(anchor, cx, cz, true);
                for (int i = 0; i < perLevel; i++) {
                    double x = spawn.x + ThreadLocalRandom.current().nextInt(-48, 48);
                    double z = spawn.z + ThreadLocalRandom.current().nextInt(-48, 48);
                    level.getChunk((int) x >> 4, (int) z >> 4, true);
                    Entity e = Entity.createEntity(mob, new Position(x, spawn.y + 1, z, level));
                    if (e != null) {
                        e.spawnToAll();
                        total++;
                    }
                }
            }
            getLogger().info("BENCH spawned " + total + " entities in " + server.getLevels().size() + " levels");

            List<Long> samples = new ArrayList<>();
            final int[] n = {0};
            getServer().getScheduler().scheduleRepeatingTask(this, () -> {
                n[0]++;
                if (n[0] > warmup) {
                    samples.add(server.getLastTickNanos());
                }
                if (n[0] >= warmup + measure) {
                    List<Long> sorted = new ArrayList<>(samples);
                    java.util.Collections.sort(sorted);
                    double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
                    double p95 = sorted.isEmpty() ? 0 : sorted.get((int) (sorted.size() * 0.95) - 1) / 1e6;
                    double max = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1) / 1e6;
                    int alive = 0;
                    for (Level l : server.getLevels().values()) alive += l.getEntities().length;
                    getLogger().info(String.format("BENCH RESULT mspt_avg=%.2f mspt_p95=%.2f mspt_max=%.2f entities_alive=%d samples=%d",
                            avg, p95, max, alive, sorted.size()));
                    server.shutdown();
                }
            }, 1);
        }, 200);
    }
}
