# UltimateBlockAnimation

A Paper `1.21.11+` block animation plugin with structure-block style multi-frame capture, diff-based playback, full GUI menus, and operator hotbar editor tools.

## Features
- **Main Animations GUI (`/uba menu`)**: Paginated overview of all animations with quick play/stop, create, wand, and reload buttons.
- **Animation Edit GUI (`/uba gui <name>`)**: Opens automatically when an animation is created. Edit frames, block update mode (`REAL` default or `CLIENT_SIDE` packets), entity support (`false` by default), auto-play on boot, playback mode (`ONCE`, `LOOP`, `PING_PONG`), timing delays, and region bounds.
- **Single-Frame Editing (GUI & Command)**: Load, overwrite/save, insert, duplicate, reorder, set custom per-frame delay, or delete any individual frame.
- **Operator Hotbar Editor (`/uba edit <name>`)**: Safely saves and restores your hotbar, provides dedicated frame navigation/capture/GUI tools, and renders a live particle bounding box around the region.
- **Performance First**: Palette-compressed GZIP `.uba` frame files, async disk I/O, chunk-loaded checks, and diff-only block updates.

## Building the Plugin
Requires **Java 21+** (works with JDK 21 or JDK 25 compiling to Java 21 bytecode) and **Gradle**:

```bash
gradle build
```

The compiled JAR will be generated at:
`build/libs/UltimateBlockAnimation-1.0.0.jar`

Drop the JAR into your Paper `1.21.11+` `plugins/` folder and restart the server.

## Commands (`/uba`)
| Command | Description |
| --- | --- |
| `/uba menu` | Open the main GUI listing all animations |
| `/uba gui <name>` | Open the edit GUI for a specific animation |
| `/uba wand` | Receive the Pos1 / Pos2 region selection wand |
| `/uba create <name>` | Create an animation from your selection and open its GUI |
| `/uba edit <name>` | Enter or exit Hotbar Editor Mode |
| `/uba frame <add\|save\|load\|insert\|duplicate\|delete\|move\|delay\|gui> <name> [frame#] [value]` | Manage individual frames by command |
| `/uba set <name> <updatemode\|entities\|autoplay\|mode\|delay\|startdelay\|looppause\|physics\|viewdistance> <value>` | Change animation settings by command |
| `/uba play <name> [once\|loop\|pingpong]` | Play an animation |
| `/uba pause\|resume\|stop <name>` | Control active playback |
| `/uba list` / `/uba info <name>` / `/uba delete <name>` / `/uba reload` | Management utilities |
