package ru.Natro.holograms;

import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.entity.EntityLevelChangeEvent;
import cn.nukkit.event.player.PlayerJoinEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import cn.nukkit.event.Listener;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.Player;
import cn.nukkit.utils.Logger;
import ru.Natro.holograms.command.HologramCommand;
import ru.Natro.holograms.util.RainbowTask;

public class Holograms extends PluginBase implements Listener {

    private static Holograms instance;
    private HologramManager manager;
    private double linesGap = 0.35;
    private boolean debug = false;

    public static Holograms get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        saveResource("holograms.yml", false);

        reloadConfig();
        linesGap = getConfig().getDouble("lines_gap", 0.35);
        debug = getConfig().getBoolean("debug", false);

        manager = new HologramManager(this);
        manager.load();

        getServer().getPluginManager().registerEvents(this, this);

        HologramCommand cmd = new HologramCommand(manager);
        getServer().getCommandMap().register("hg", cmd);
        log("Registered /hg command (alias: /hologram)");

        getServer().getScheduler().scheduleRepeatingTask(this, new RainbowTask(manager), 2, true);

        getLogger().info("Holograms v5.0 enabled (Packet-based, RGB/Rainbow/Line-offsets, debug=" + debug + ")");
    }

    @Override
    public void onDisable() {
        log("Shutting down, despawning all holograms...");
        manager.removeAll();
        manager.save();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        log("Player joined: " + p.getName() + " - spawning holograms");
        manager.spawnHolograms(p);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        log("Player quit: " + p.getName() + " - despawning holograms");
        manager.despawnHolograms(p);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevelChange(EntityLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Player p = (Player) e.getEntity();
        log("Player level change: " + p.getName() + " from=" + e.getOrigin().getName() + " to=" + e.getTarget().getName());
        manager.despawnHolograms(p);
        getServer().getScheduler().scheduleDelayedTask(this, () -> {
            if (p.isOnline() && !p.isClosed()) {
                log("Respawning holograms for " + p.getName() + " in new world");
                manager.spawnHolograms(p);
            }
        }, 1, true);
    }

    public HologramManager getManager() {
        return manager;
    }

    public double getLinesGap() {
        return linesGap;
    }

    public boolean isDebug() {
        return debug;
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    public void log(String msg) {
        if (debug) {
            getLogger().info("[DEBUG] " + msg);
        }
    }
}
