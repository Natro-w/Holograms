package ru.Natro.holograms.command;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandEnum;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.level.Level;
import ru.Natro.holograms.Holograms;
import ru.Natro.holograms.HologramManager;
import ru.Natro.holograms.hologram.HologramInstance;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class HologramCommand extends Command {

    private enum Action {
        CREATE, DELETE, DEL, REMOVE, EDIT, MOVE, LIST, TP, TELEPORT, RELOAD, DEBUG, LINE;

        static Action from(String s) {
            try { return valueOf(s.toUpperCase()); } catch (IllegalArgumentException e) { return null; }
        }

        String[] getAliases() {
            switch (this) {
                case DELETE: return new String[]{"del", "remove"};
                case TP: return new String[]{"teleport"};
                case DEL: return new String[]{"delete", "remove"};
                case REMOVE: return new String[]{"delete", "del"};
                case TELEPORT: return new String[]{"tp"};
                default: return new String[0];
            }
        }

        Action canonical() {
            switch (this) {
                case DEL: case REMOVE: return DELETE;
                case TELEPORT: return TP;
                default: return this;
            }
        }
    }

    private enum LineAction {
        ADD, REMOVE, DEL, SET;

        static LineAction from(String s) {
            try { return valueOf(s.toUpperCase()); } catch (IllegalArgumentException e) { return null; }
        }

        LineAction canonical() {
            return this == DEL ? REMOVE : this;
        }
    }

    private final HologramManager manager;
    private final Holograms plugin;
    private final CommandEnum hologramEnum;

    public HologramCommand(HologramManager manager) {
        super("hg", "Hologram management command", "/hg <action> [args]");
        this.manager = manager;
        this.plugin = manager.getPlugin();
        this.setAliases(new String[]{"hologram"});
        this.setPermission("holograms.command");

        Supplier<Collection<String>> hologramSupplier = () -> manager.getNames();

        hologramEnum = new CommandEnum("HologramName", hologramSupplier);
        manager.setHologramEnum(hologramEnum);

        CommandEnum subEnum = new CommandEnum("HologramAction",
                List.of("create", "delete", "edit", "move", "list", "tp", "reload", "debug", "line"));

        CommandEnum lineSubEnum = new CommandEnum("LineAction",
                List.of("add", "remove", "set"));

        this.commandParameters = Map.of(
                "create", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("name", false, new CommandEnum("HologramNameCreate", List.of("string")))
                },
                "delete", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("name", false, hologramEnum)
                },
                "edit", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("name", false, hologramEnum),
                        CommandParameter.newType("text", true, cn.nukkit.command.data.CommandParamType.MESSAGE)
                },
                "move", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("name", false, hologramEnum)
                },
                "list", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum)
                },
                "tp", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("name", false, hologramEnum)
                },
                "reload", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum)
                },
                "debug", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum)
                },
                "line", new CommandParameter[]{
                        CommandParameter.newEnum("action", false, subEnum),
                        CommandParameter.newEnum("lineAction", false, lineSubEnum),
                        CommandParameter.newEnum("name", false, hologramEnum),
                        CommandParameter.newType("text", true, cn.nukkit.command.data.CommandParamType.MESSAGE)
                }
        );
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        plugin.log("Command executed: /" + label + " " + String.join(" ", args) + " by " + sender.getName());

        if (!sender.hasPermission("holograms.command")) {
            sender.sendMessage("§cYou don't have permission to use this command");
            return false;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return false;
        }

        Action action = Action.from(args[0]);
        if (action == null) {
            sendHelp(sender);
            return false;
        }

        switch (action.canonical()) {
            case CREATE:
                return cmdCreate(sender, args);
            case DELETE:
                return cmdDelete(sender, args);
            case EDIT:
                return cmdEdit(sender, args);
            case MOVE:
                return cmdMove(sender, args);
            case LIST:
                return cmdList(sender);
            case TP:
                return cmdTp(sender, args);
            case RELOAD:
                return cmdReload(sender);
            case DEBUG:
                return cmdDebug(sender);
            case LINE:
                return cmdLine(sender, args);
            default:
                sendHelp(sender);
                return false;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6=== Holograms v5.0 Commands ===");
        sender.sendMessage("§e/hg create <name> §7- Create hologram at your position");
        sender.sendMessage("§e/hg delete <name> §7- Delete a hologram");
        sender.sendMessage("§e/hg edit <name> <text> §7- Set first line text");
        sender.sendMessage("§e/hg move <name> §7- Move hologram to your position");
        sender.sendMessage("§e/hg list §7- List all holograms");
        sender.sendMessage("§e/hg tp <name> §7- Teleport to a hologram");
        sender.sendMessage("§e/hg reload §7- Reload holograms from file");
        sender.sendMessage("§e/hg debug §7- Toggle debug logging");
        sender.sendMessage("§e/hg line add <name> <text> §7- Add a line");
        sender.sendMessage("§e/hg line remove <name> <line> §7- Remove a line");
        sender.sendMessage("§e/hg line set <name> <line> <text> §7- Set a line");
        sender.sendMessage("§7Color codes: §c&c §6&6 §e&e §a&a §b&b §9&9 §d&d");
        sender.sendMessage("§7RGB: §f&#RRGGBB §7Rainbow: &ztext&r");
    }

    private boolean cmdCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command");
            return false;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /hg create <name>");
            return false;
        }
        Player p = (Player) sender;
        String name = args[1];

        if (manager.get(name) != null) {
            sender.sendMessage("§cHologram '" + name + "' already exists");
            return false;
        }

        String world = p.getLevel().getName();
        double x = p.getX();
        double y = p.getY();
        double z = p.getZ();

        List<String> lines = List.of(name);
        HologramInstance holo = manager.create(name, world, x, y, z, lines);
        if (holo == null) {
            sender.sendMessage("§cFailed to create hologram");
            return false;
        }

        holo.spawn(p);
        sender.sendMessage("§aHologram '" + name + "' created at your position");
        return true;
    }

    private boolean cmdDelete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /hg delete <name>");
            return false;
        }
        String name = args[1];
        if (manager.delete(name)) {
            sender.sendMessage("§aHologram '" + name + "' deleted");
        } else {
            sender.sendMessage("§cHologram '" + name + "' not found");
        }
        return true;
    }

    private boolean cmdEdit(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /hg edit <name> <text>");
            return false;
        }
        String name = args[1];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }

        StringBuilder text = new StringBuilder();
        for (int i = 2; i < args.length; i++) {
            if (text.length() > 0) text.append(" ");
            text.append(args[i]);
        }

        if (holo.getLineCount() == 0) {
            sender.sendMessage("§cHologram has no lines");
            return false;
        }

        holo.setLine(0, text.toString());
        holo.broadcastUpdate();
        sender.sendMessage("§aLine 1 updated");
        return true;
    }

    private boolean cmdMove(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command");
            return false;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /hg move <name>");
            return false;
        }
        Player p = (Player) sender;
        String name = args[1];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }

        holo.move(p.getX(), p.getY(), p.getZ(), p.getLevel().getName());
        sender.sendMessage("§aHologram moved to your position");
        return true;
    }

    private boolean cmdList(CommandSender sender) {
        List<String> names = manager.getNames();
        if (names.isEmpty()) {
            sender.sendMessage("§7No holograms found");
            return true;
        }
        sender.sendMessage("§6=== Holograms (" + names.size() + ") ===");
        for (String name : names) {
            HologramInstance holo = manager.get(name);
            String world = holo.getWorld();
            String pos = String.format("%.1f %.1f %.1f", holo.getX(), holo.getY(), holo.getZ());
            String info = "§e" + name + " §7[" + world + "] " + pos + " §8(" + holo.getLineCount() + " lines)";
            if (holo.hasRainbow()) info += " §d*rainbow*";
            sender.sendMessage(info);
        }
        return true;
    }

    private boolean cmdTp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command");
            return false;
        }
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /hg tp <name>");
            return false;
        }
        Player p = (Player) sender;
        String name = args[1];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }
        Level level = Server.getInstance().getLevelByName(holo.getWorld());
        if (level == null) {
            sender.sendMessage("§cWorld '" + holo.getWorld() + "' not loaded");
            return false;
        }
        p.teleport(new cn.nukkit.level.Location(holo.getX(), holo.getY(), holo.getZ(), level));
        sender.sendMessage("§aTeleported to hologram '" + name + "'");
        return true;
    }

    private boolean cmdReload(CommandSender sender) {
        if (!sender.hasPermission("holograms.reload")) {
            sender.sendMessage("§cYou don't have permission to reload");
            return false;
        }
        manager.reload();
        sender.sendMessage("§aHolograms reloaded from file");
        return true;
    }

    private boolean cmdDebug(CommandSender sender) {
        boolean now = !plugin.isDebug();
        plugin.setDebug(now);
        sender.sendMessage("§aDebug mode: " + (now ? "§eON" : "§7OFF"));
        plugin.getLogger().info("Debug toggled " + (now ? "ON" : "OFF") + " by " + sender.getName());
        return true;
    }

    private boolean cmdLine(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /hg line <add|remove|set> [args]");
            return false;
        }

        LineAction action = LineAction.from(args[1]);
        if (action == null) {
            sender.sendMessage("§cUsage: /hg line <add|remove|set> [args]");
            return false;
        }

        switch (action.canonical()) {
            case ADD:
                return cmdLineAdd(sender, args);
            case REMOVE:
                return cmdLineRemove(sender, args);
            case SET:
                return cmdLineSet(sender, args);
            default:
                sender.sendMessage("§cUsage: /hg line <add|remove|set> [args]");
                return false;
        }
    }

    private boolean cmdLineAdd(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /hg line add <name> <text>");
            return false;
        }
        String name = args[2];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }

        StringBuilder text = new StringBuilder();
        for (int i = 3; i < args.length; i++) {
            if (text.length() > 0) text.append(" ");
            text.append(args[i]);
        }

        holo.addLine(text.toString());
        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            holo.despawn(p);
            holo.spawn(p);
        }
        sender.sendMessage("§aLine added to '" + name + "'");
        return true;
    }

    private boolean cmdLineRemove(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /hg line remove <name> <line>");
            return false;
        }
        String name = args[2];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }

        int lineIndex;
        try {
            lineIndex = Integer.parseInt(args[3]) - 1;
        } catch (NumberFormatException e) {
            sender.sendMessage("§cLine must be a number");
            return false;
        }

        if (!holo.removeLine(lineIndex)) {
            sender.sendMessage("§cInvalid line index");
            return false;
        }

        for (Player p : Server.getInstance().getOnlinePlayers().values()) {
            holo.despawn(p);
            holo.spawn(p);
        }
        sender.sendMessage("§aLine " + (lineIndex + 1) + " removed from '" + name + "'");
        return true;
    }

    private boolean cmdLineSet(CommandSender sender, String[] args) {
        if (args.length < 5) {
            sender.sendMessage("§cUsage: /hg line set <name> <line> <text>");
            return false;
        }
        String name = args[2];
        HologramInstance holo = manager.get(name);
        if (holo == null) {
            sender.sendMessage("§cHologram '" + name + "' not found");
            return false;
        }

        int lineIndex;
        try {
            lineIndex = Integer.parseInt(args[3]) - 1;
        } catch (NumberFormatException e) {
            sender.sendMessage("§cLine must be a number");
            return false;
        }

        StringBuilder text = new StringBuilder();
        for (int i = 4; i < args.length; i++) {
            if (text.length() > 0) text.append(" ");
            text.append(args[i]);
        }

        holo.setLine(lineIndex, text.toString());
        holo.broadcastUpdate();
        sender.sendMessage("§aLine " + (lineIndex + 1) + " updated on '" + name + "'");
        return true;
    }
}
