package cn.nukkit.event.level;

import cn.nukkit.event.Cancellable;
import cn.nukkit.level.Level;

/**
 * Called when the time of a world is set (plugins, sleeping, commands), not on the natural flow of time.
 * The new time can be changed by a handler.
 */
public class LevelTimeChangeEvent extends LevelEvent implements Cancellable {
    private final int oldTime;
    private int newTime;

    public LevelTimeChangeEvent(Level level, int oldTime, int newTime) {
        super(level);
        this.oldTime = oldTime;
        this.newTime = newTime;
    }

    public int getOldTime() {
        return oldTime;
    }

    public int getNewTime() {
        return newTime;
    }

    public void setNewTime(int newTime) {
        this.newTime = newTime;
    }
}
