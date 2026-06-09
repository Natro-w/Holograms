package ru.Natro.holograms;

import cn.nukkit.utils.Config;
import java.io.File;

public class HologramConfiguration {

    public static final int VERSION = 2;

    private double linesGaps;
    private boolean asyncBatch;
    private int saveInterval;
    private String gridColumnSeparator;
    private String gridRowExcluder;

    private static double lineGap;
    private static String gridColSeparator;
    private static String gridExcluder;

    HologramConfiguration(Holograms plugin) {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (configFile.exists()) {
            Config config = new Config(configFile, Config.YAML);
            this.linesGaps = config.getDouble("lines_gaps", 0.3d);
            this.asyncBatch = config.getBoolean("async_batch", false);
            this.saveInterval = config.getInt("save_interval", 5);
            this.gridColumnSeparator = config.getString("grid.col_separator", ";");
            this.gridRowExcluder = config.getString("grid.excluder", "^^");
        } else {
            this.linesGaps = 0.3d;
            this.asyncBatch = false;
            this.saveInterval = 5;
            this.gridColumnSeparator = ";";
            this.gridRowExcluder = "^^";
        }
        lineGap = this.linesGaps;
        gridColSeparator = this.gridColumnSeparator;
        gridExcluder = this.gridRowExcluder;
    }

    public double getLinesGaps() {
        return linesGaps;
    }

    public boolean isAsyncBatch() {
        return asyncBatch;
    }

    public int getSaveInterval() {
        return saveInterval;
    }

    public String getGridColumnSeparator() {
        return gridColumnSeparator;
    }

    public String getGridRowExcluder() {
        return gridRowExcluder;
    }

    public static double getLineGap() {
        return lineGap;
    }

    public static String getGridColSeparator() {
        return gridColSeparator;
    }

    public static String getGridExcluder() {
        return gridExcluder;
    }
}
