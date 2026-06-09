package ru.Natro.holograms;

import cn.nukkit.Player;
import cn.nukkit.command.data.CommandEnum;
import cn.nukkit.utils.Config;
import cn.nukkit.utils.ConfigSection;
import ru.Natro.holograms.hologram.HologramInstance;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HologramManager {

    private final Holograms plugin;
    private final Map<String, HologramInstance> holograms = new ConcurrentHashMap<>();
    private final Map<String, HologramInstance> rainbowHolograms = new ConcurrentHashMap<>();
    private Config hologramConfig;
    private CommandEnum hologramEnum;

    public HologramManager(Holograms plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "holograms.yml");
        if (!file.exists()) {
            plugin.saveResource("holograms.yml", false);
        }
        try {
            hologramConfig = new Config(file, Config.YAML);
        } catch (Exception e) {
            plugin.log("load(): corrupted holograms.yml, recreating");
            file.delete();
            plugin.saveResource("holograms.yml", true);
            hologramConfig = new Config(file, Config.YAML);
        }

        ConfigSection section = hologramConfig.getSection("holograms");
        if (section == null) {
            plugin.log("load(): no 'holograms' section found");
            return;
        }

        int count = 0;
        for (Map.Entry<String, Object> entry : section.getAllMap().entrySet()) {
            String name = entry.getKey();
            if (!(entry.getValue() instanceof Map)) {
                plugin.log("load(): skipping '" + name + "' - not a map");
                continue;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) entry.getValue();
            HologramInstance holo = HologramInstance.fromMap(name, data);
            if (holo != null) {
                holograms.put(name, holo);
                if (holo.hasRainbow()) {
                    rainbowHolograms.put(name, holo);
                }
                count++;
            } else {
                plugin.log("load(): failed to parse hologram '" + name + "' (old format?)");
            }
        }

        plugin.getLogger().info("Loaded " + count + " holograms from " + file.getAbsolutePath());
    }

    public void save() {
        if (hologramConfig == null) return;

        Map<String, Object> section = new LinkedHashMap<>();
        for (HologramInstance holo : holograms.values()) {
            section.put(holo.getName(), holo.toMap());
        }

        hologramConfig.set("holograms", section);

        try {
            hologramConfig.save();
            plugin.log("Saved " + holograms.size() + " holograms to holograms.yml");
        } catch (Exception e) {
            plugin.getLogger().error("Failed to save holograms", e);
        }
    }

    public void reload() {
        plugin.log("Reloading holograms...");
        removeAll();
        holograms.clear();
        rainbowHolograms.clear();
        load();
        for (Player p : plugin.getServer().getOnlinePlayers().values()) {
            spawnHolograms(p);
        }
        plugin.log("Reload complete");
    }

    public void spawnHolograms(Player player) {
        if (player == null || player.isClosed() || !player.isOnline()) {
            plugin.log("spawnHolograms: player invalid (null/closed/offline)");
            return;
        }
        String world = player.getLevel() != null ? player.getLevel().getName() : "";
        if (world.isEmpty()) {
            plugin.log("spawnHolograms: player " + player.getName() + " has no world");
            return;
        }
        int spawned = 0;
        for (HologramInstance holo : holograms.values()) {
            if (holo.getWorld().equals(world)) {
                holo.spawn(player);
                spawned++;
            }
        }
        plugin.log("spawnHolograms: " + spawned + " holograms for " + player.getName() + " in " + world);
    }

    public void despawnHolograms(Player player) {
        if (player == null) return;
        int count = 0;
        for (HologramInstance holo : holograms.values()) {
            holo.despawn(player);
            count++;
        }
        plugin.log("despawnHolograms: " + count + " holograms for " + player.getName());
    }

    public void removeAll() {
        int players = plugin.getServer().getOnlinePlayers().size();
        for (Player p : plugin.getServer().getOnlinePlayers().values()) {
            despawnHolograms(p);
        }
        plugin.log("removeAll: despawned for " + players + " players");
    }

    public HologramInstance create(String name, String world, double x, double y, double z, List<String> lines) {
        if (holograms.containsKey(name)) {
            plugin.log("create: hologram '" + name + "' already exists");
            return null;
        }

        List<Double> offsets = new ArrayList<>();
        double gap = plugin.getLinesGap();
        for (int i = 0; i < lines.size(); i++) {
            offsets.add(i * gap);
        }

        HologramInstance holo = new HologramInstance(name, world, x, y, z, lines, offsets);
        holograms.put(name, holo);

        if (holo.hasRainbow()) {
            rainbowHolograms.put(name, holo);
        }

        plugin.log("create: hologram '" + name + "' at " + String.format("%.1f %.1f %.1f", x, y, z) + " in " + world + " (" + lines.size() + " lines)");
        save();
        if (hologramEnum != null) hologramEnum.updateSoftEnum();
        return holo;
    }

    public boolean delete(String name) {
        HologramInstance holo = holograms.remove(name);
        if (holo == null) {
            plugin.log("delete: hologram '" + name + "' not found");
            return false;
        }
        rainbowHolograms.remove(name);

        for (Player p : plugin.getServer().getOnlinePlayers().values()) {
            holo.despawn(p);
        }
        save();
        if (hologramEnum != null) hologramEnum.updateSoftEnum();
        plugin.log("delete: hologram '" + name + "' removed");
        return true;
    }

    public HologramInstance get(String name) {
        return holograms.get(name);
    }

    public Collection<HologramInstance> getAll() {
        return holograms.values();
    }

    public List<String> getNames() {
        List<String> names = new ArrayList<>(holograms.keySet());
        Collections.sort(names);
        return names;
    }

    public Map<String, HologramInstance> getRainbowHolograms() {
        return rainbowHolograms;
    }

    public void setHologramEnum(CommandEnum hologramEnum) {
        this.hologramEnum = hologramEnum;
    }

    public Holograms getPlugin() {
        return plugin;
    }
}
