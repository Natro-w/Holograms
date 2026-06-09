package ru.Natro.holograms.hologram;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.entity.Entity;
import cn.nukkit.entity.data.EntityMetadata;
import cn.nukkit.network.protocol.AddEntityPacket;
import cn.nukkit.network.protocol.MoveEntityAbsolutePacket;
import cn.nukkit.network.protocol.RemoveEntityPacket;
import cn.nukkit.network.protocol.SetEntityDataPacket;
import ru.Natro.holograms.Holograms;
import ru.Natro.holograms.util.ColorUtil;

import java.util.*;

public class HologramInstance {

    private static final int SHULKER_TYPE = 61;

    private final Holograms plugin;
    private final String name;
    private String world;
    private double x;
    private double y;
    private double z;
    private final List<String> lines;
    private final List<Double> offsets;
    private long[] entityIds;
    private boolean hasRainbow;

    public HologramInstance(String name, String world, double x, double y, double z,
                            List<String> lines, List<Double> offsets) {
        this.plugin = Holograms.get();
        this.name = name;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.lines = new ArrayList<>(lines);
        this.offsets = new ArrayList<>(offsets);
        this.entityIds = new long[lines.size()];

        for (int i = 0; i < lines.size(); i++) {
            this.entityIds[i] = Entity.entityCount++;
        }

        updateRainbowFlag();
    }

    private void updateRainbowFlag() {
        this.hasRainbow = false;
        for (String line : lines) {
            if (line.contains("&z")) {
                this.hasRainbow = true;
                return;
            }
        }
    }

    public static HologramInstance fromMap(String name, Map<String, Object> data) {
        try {
            String world = (String) data.get("world");
            double x = ((Number) data.get("x")).doubleValue();
            double y = ((Number) data.get("y")).doubleValue();
            double z = ((Number) data.get("z")).doubleValue();

            @SuppressWarnings("unchecked")
            List<String> lines = (List<String>) data.get("lines");
            if (lines == null || lines.isEmpty()) return null;

            @SuppressWarnings("unchecked")
            List<Double> offsets = (List<Double>) data.get("offsets");
            if (offsets == null || offsets.size() != lines.size()) {
                offsets = new ArrayList<>();
                double gap = 0.35;
                for (int i = 0; i < lines.size(); i++) {
                    offsets.add(i * gap);
                }
            }

            return new HologramInstance(name, world, x, y, z, lines, offsets);
        } catch (Exception e) {
            Holograms.get().log("fromMap error for '" + name + "': " + e.getMessage());
            return null;
        }
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("world", world);
        map.put("x", x);
        map.put("y", y);
        map.put("z", z);
        map.put("lines", new ArrayList<>(lines));
        map.put("offsets", new ArrayList<>(offsets));
        return map;
    }

    public void spawn(Player player) {
        if (player == null || player.isClosed() || !player.isOnline()) {
            plugin.log("spawn: player invalid");
            return;
        }
        if (!world.equals(player.getLevel().getName())) {
            plugin.log("spawn: world mismatch for '" + name + "' - player=" + player.getLevel().getName() + " holo=" + world);
            return;
        }

        plugin.log("spawn: '" + name + "' (" + lines.size() + " lines) for " + player.getName() + " at " + String.format("%.1f %.1f %.1f", x, y, z));

        for (int i = 0; i < lines.size(); i++) {
            long eid = entityIds[i];
            String text = formatText(lines.get(i));
            double lineY = y + offsets.get(i);

            AddEntityPacket pk = new AddEntityPacket();
            pk.entityUniqueId = eid;
            pk.entityRuntimeId = eid;
            pk.type = SHULKER_TYPE;
            pk.id = "minecraft:shulker";
            pk.x = (float) x;
            pk.y = (float) lineY;
            pk.z = (float) z;
            pk.speedX = 0;
            pk.speedY = 0;
            pk.speedZ = 0;
            pk.yaw = 0;
            pk.pitch = 0;
            pk.headYaw = 0;
            pk.bodyYaw = 0;
            pk.metadata = createMetadata(text);
            pk.attributes = new cn.nukkit.entity.Attribute[0];
            pk.links = new cn.nukkit.network.protocol.types.EntityLink[0];
            pk.properties = new cn.nukkit.network.protocol.types.PropertySyncData(new int[0], new float[0]);
            player.dataPacket(pk);
        }

        plugin.log("spawn: done for '" + name + "'");
    }

    public void despawn(Player player) {
        if (player == null || player.isClosed()) return;

        for (long eid : entityIds) {
            RemoveEntityPacket remove = new RemoveEntityPacket();
            remove.eid = eid;
            player.dataPacket(remove);
        }

        plugin.log("despawn: '" + name + "' (" + entityIds.length + " lines) for " + player.getName());
    }

    public void updateText(Player player) {
        plugin.log("updateText: '" + name + "' for " + player.getName());
        for (int i = 0; i < lines.size(); i++) {
            String text = formatText(lines.get(i));

            SetEntityDataPacket pk = new SetEntityDataPacket();
            pk.eid = entityIds[i];
            pk.metadata = createMetadata(text);
            player.dataPacket(pk);
        }
    }

    public void broadcastUpdate() {
        int count = 0;
        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            if (p.getLevel() != null && p.getLevel().getName().equals(world)) {
                updateText(p);
                count++;
            }
        }
        plugin.log("broadcastUpdate: '" + name + "' updated for " + count + " players");
    }

    public void move(double x, double y, double z, String world) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;

        int moved = 0, despawned = 0;
        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            if (p.isClosed() || !p.isOnline()) continue;
            if (!p.getLevel().getName().equals(world)) {
                despawn(p);
                despawned++;
                continue;
            }
            for (int i = 0; i < entityIds.length; i++) {
                MoveEntityAbsolutePacket move = new MoveEntityAbsolutePacket();
                move.eid = entityIds[i];
                move.x = x;
                move.y = y + offsets.get(i);
                move.z = z;
                move.yaw = 0;
                move.headYaw = 0;
                move.pitch = 0;
                move.onGround = true;
                move.teleport = true;
                move.forceMoveLocalEntity = true;
                move.forceCompletion = false;
                p.dataPacket(move);
            }
            moved++;
        }
        plugin.log("move: '" + name + "' to " + String.format("%.1f %.1f %.1f", x, y, z) + " moved=" + moved + " despawned=" + despawned);
    }

    public void refreshPositions() {
        int count = 0;
        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            if (p.isClosed() || !p.isOnline()) continue;
            if (!p.getLevel().getName().equals(world)) continue;
            for (int i = 0; i < entityIds.length; i++) {
                MoveEntityAbsolutePacket move = new MoveEntityAbsolutePacket();
                move.eid = entityIds[i];
                move.x = x;
                move.y = y + offsets.get(i);
                move.z = z;
                move.yaw = 0;
                move.headYaw = 0;
                move.pitch = 0;
                move.onGround = true;
                move.teleport = true;
                move.forceMoveLocalEntity = true;
                move.forceCompletion = false;
                p.dataPacket(move);
            }
            count++;
        }
        plugin.log("refreshPositions: '" + name + "' for " + count + " players");
    }

    public void setLine(int index, String text) {
        if (index < 0 || index >= lines.size()) {
            plugin.log("setLine: index " + index + " out of range (0-" + (lines.size() - 1) + ")");
            return;
        }
        lines.set(index, text);
        updateRainbowFlag();
        plugin.log("setLine: '" + name + "' line " + (index + 1) + " = '" + text + "'");
    }

    public void addLine(String text) {
        lines.add(text);
        double gap = 0.35;
        offsets.add((lines.size() - 1) * gap);

        long[] newIds = new long[lines.size()];
        System.arraycopy(this.entityIds, 0, newIds, 0, this.entityIds.length);
        newIds[lines.size() - 1] = Entity.entityCount++;
        this.entityIds = newIds;

        updateRainbowFlag();
        plugin.log("addLine: '" + name + "' new line " + (lines.size()) + " = '" + text + "'");
    }

    public boolean removeLine(int index) {
        if (index < 0 || index >= lines.size()) {
            plugin.log("removeLine: index " + index + " out of range");
            return false;
        }
        lines.remove(index);
        offsets.remove(index);

        long[] newIds = new long[lines.size()];
        int j = 0;
        for (int i = 0; i < this.entityIds.length; i++) {
            if (i != index) {
                newIds[j] = this.entityIds[i];
                j++;
            }
        }
        this.entityIds = newIds;

        updateRainbowFlag();
        plugin.log("removeLine: '" + name + "' removed line " + (index + 1) + " remaining=" + lines.size());
        return true;
    }

    public void setOffset(int lineIndex, double offset) {
        if (lineIndex < offsets.size()) {
            offsets.set(lineIndex, offset);
            plugin.log("setOffset: '" + name + "' line " + (lineIndex + 1) + " offset=" + offset);
        }
    }

    public void applyRainbowCycle() {
        int updated = 0;
        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            if (p.isClosed() || !p.isOnline()) continue;
            if (p.getLevel() != null && p.getLevel().getName().equals(world)) {
                for (int i = 0; i < lines.size(); i++) {
                    String newText = ColorUtil.applyRainbow(formatTextBase(lines.get(i)));
                    if (newText.equals(formatText(lines.get(i)))) continue;

                    SetEntityDataPacket pk = new SetEntityDataPacket();
                    pk.eid = entityIds[i];
                    pk.metadata = createMetadata(newText);
                    p.dataPacket(pk);
                    updated++;
                }
            }
        }
        plugin.log("applyRainbowCycle: '" + name + "' updated " + updated + " packets");
    }

    private String formatText(String raw) {
        String result = ColorUtil.parseColors(raw);
        result = ColorUtil.stripRainbowMarker(result);
        if (this.hasRainbow) {
            result = ColorUtil.applyRainbow(result);
        }
        return result;
    }

    private String formatTextBase(String raw) {
        String result = ColorUtil.parseColors(raw);
        return ColorUtil.stripRainbowMarker(result);
    }

    private EntityMetadata createMetadata(String text) {
        EntityMetadata meta = new EntityMetadata();
        meta.putString(Entity.DATA_NAMETAG, text);
        meta.putLong(Entity.DATA_FLAGS, (1L << Entity.DATA_FLAG_CAN_SHOW_NAMETAG)
                | (1L << Entity.DATA_FLAG_ALWAYS_SHOW_NAMETAG)
                | (1L << Entity.DATA_FLAG_NO_AI)
                | (1L << Entity.DATA_FLAG_SILENT));
        meta.putFloat(Entity.DATA_SCALE, 0f);
        meta.putFloat(Entity.DATA_BOUNDING_BOX_WIDTH, 0f);
        meta.putFloat(Entity.DATA_BOUNDING_BOX_HEIGHT, 0f);
        meta.putLong(Entity.DATA_LEAD_HOLDER_EID, -1L);
        meta.putByte(Entity.DATA_ALWAYS_SHOW_NAMETAG, 1);
        return meta;
    }

    public String getName() { return name; }
    public String getWorld() { return world; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public List<String> getLines() { return Collections.unmodifiableList(lines); }
    public List<Double> getOffsets() { return Collections.unmodifiableList(offsets); }
    public boolean hasRainbow() { return hasRainbow; }
    public int getLineCount() { return lines.size(); }
}
