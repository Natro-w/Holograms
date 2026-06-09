package ru.Natro.holograms.util;

import cn.nukkit.scheduler.Task;
import ru.Natro.holograms.HologramManager;
import ru.Natro.holograms.hologram.HologramInstance;

public class RainbowTask extends Task {

    private final HologramManager manager;
    private int tick = 0;

    public RainbowTask(HologramManager manager) {
        this.manager = manager;
    }

    @Override
    public void onRun(int currentTick) {
        tick++;
        if (tick % 3 != 0) return;

        ColorUtil.shiftRainbowOffset();

        for (HologramInstance holo : manager.getRainbowHolograms().values()) {
            holo.applyRainbowCycle();
        }
    }
}
