# Holograms

**Lightweight, packet-based hologram plugin for Nukkit / Lumi servers.** Spawns holograms using invisible shulkers sent directly as packets — zero server-side entity overhead, full RGB and rainbow color support, per-line Y offsets, and native Bedrock tab completion.

> **Version:** 5.0  
> **Author:** Natro  
> **API:** 1.0.0  
> **Load:** STARTUP  
> **Soft Depend:** PlaceholderAPI

---

## Features

- **Zero server entities** — Holograms are purely packet-based. No server-side entity registration, no ticking overhead, no lag.
- **RGB color codes** — `&#RRGGBB` syntax renders as Minecraft's extended color format.
- **Rainbow animation** — Wrap text in `&z...&r` for a smooth, cycling rainbow effect.
- **Standard & codes** — `&0`–`&f`, `&k`–`&o`, `&r` — all full supported.
- **Per-line offsets** — Every line can have an independent vertical position.
- **Multi-world aware** — Holograms only show in their configured world. Automatically spawn on join and on world change.
- **Persistent storage** — Holograms are saved to `holograms.yml` and survive server restarts.
- **Native tab completion** — Bedrock clients see subcommands and hologram names in the autocomplete list.
- **Dual command aliases** — Use both `/hg` and `/hologram`.

---

## Installation

1. Place the `Holograms.jar` into your server's `plugins/` folder.
2. **Restart the server** — a `/reload` will not work due to `load: STARTUP`.
3. On first run, the plugin creates `config.yml` and `holograms.yml` automatically.

---

## Configuration

```yaml
# config.yml
lines_gap: 0.35        # Vertical gap between lines
async_batch: false     # Experimental async packet compression
debug: false           # Enable debug logging
```

---

## Commands

| Command | Description |
|---|---|
| `/hg create <name>` | Create a hologram at your current position |
| `/hg delete <name>` | Delete a hologram |
| `/hg edit <name> <text>` | Set the first line's text |
| `/hg move <name>` | Move a hologram to your position |
| `/hg list` | List all holograms with world, position, and line count |
| `/hg tp <name>` | Teleport to a hologram |
| `/hg reload` | Reload holograms from `holograms.yml` |
| `/hg debug` | Toggle debug logging |
| `/hg line add <name> <text>` | Append a line |
| `/hg line remove <name> <line>` | Remove a line (1-based index) |
| `/hg line set <name> <line> <text>` | Replace a line's text |

**Alias:** `/hologram`

---

## Color Codes

### Standard
```
&0 black    &1 dark_blue    &2 dark_green    &3 dark_aqua
&4 dark_red &5 dark_purple  &6 gold          &7 gray
&8 dark_gray &9 blue        &a green         &b aqua
&c red       &d light_purple &e yellow       &f white
&k obfuscated &l bold &m strikethrough &n underline &o italic &r reset
```

### RGB
```
&#FF8800   →  orange
&#00FF00   →  green
&#FF00FF   →  magenta
```

### Rainbow
```
&zThis text will cycle through rainbow colors&r
```

You can combine all three in a single line:
```
/hg edit myholo &cBold &lRed &#FF8800Orange &zRainbow&r
```

---

## Permissions

| Permission | Default | Description |
|---|---|---|
| `holograms.command` | `op` | Use `/hg` and all subcommands |
| `holograms.reload` | `op` | Use `/hg reload` |

---

## API Usage

```java
Holograms plugin = (Holograms) Server.getInstance().getPluginManager().getPlugin("Holograms");
HologramManager manager = plugin.getManager();

// Create a hologram
HologramInstance holo = manager.create("shop", "world", x, y, z, Arrays.asList("Line 1", "Line 2"));

// Update a line and broadcast
holo.setLine(0, "&aUpdated text");
holo.broadcastUpdate();

// Delete
manager.delete("shop");
```

---

## How It Works

Each hologram line is sent as an `AddEntityPacket` with entity type `minecraft:shulker`, scaled to 0 with `ALWAYS_SHOW_NAMETAG` set. The nametag contains the formatted text. Updates use `SetEntityDataPacket`, movement uses `MoveEntityAbsolutePacket`, and removal uses `RemoveEntityPacket`. No server-side entities are registered — the entity IDs are taken from the global counter but never added to the entity list.

Rainbow animations run on a scheduler (every 2 ticks, applying every 3rd cycle = ~300ms intervals) and only update lines that actually contain a `§z` marker.

---

## Building

```bash
javac -cp Lumi-1.6.0.jar -d build src/gt/creeperface/holograms/**/*.java
jar cf Holograms.jar -C build . -C . plugin.yml config.yml
```

---

## License

MIT License — see [LICENSE](LICENSE).
