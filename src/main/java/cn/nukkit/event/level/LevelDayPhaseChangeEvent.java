package cn.nukkit.event.level;

import cn.nukkit.level.Level;
import cn.nukkit.level.TimeOfDay;

/**
 * Called when the natural flow of time moves a world into another day phase
 * (DAY, SUNSET, NIGHT, SUNRISE). Not called when time is set directly.
 * With parallel level ticking it is called from the thread of that world.
 */
public class LevelDayPhaseChangeEvent extends LevelEvent {
    private final TimeOfDay.Phase from;
    private final TimeOfDay.Phase to;

    public LevelDayPhaseChangeEvent(Level level, TimeOfDay.Phase from, TimeOfDay.Phase to) {
        super(level);
        this.from = from;
        this.to = to;
    }

    public TimeOfDay.Phase getFrom() {
        return from;
    }

    public TimeOfDay.Phase getTo() {
        return to;
    }
}
