# UltimateBlockAnimation

Bring your builds to life with smooth, multi-frame block and entity animations — built right inside Minecraft using a simple in-game GUI and structure-block style workflow.

Create animated gates, rising bridges, moving statues, custom boss arenas, ambient hub effects, and interactive secrets without writing a single script.

## Key Features

- **In-Game GUI for Everything:** Manage all animations from `/uba menu` and edit every setting, frame, timing, sound, and condition from `/uba gui <name>`.
- **Non-Intrusive Editor Mode:** Uses only **1 hotbar slot (Slot 9)** so slots 1–8 stay completely free for your building blocks. Right-click to open the GUI, Shift + Right-Click to quick-save, Left-Click air to step frames, and run `/uba exit` when finished.
- **Real & Client-Side Block Updates:** Choose between real world block changes (default) or packet-based client-side updates that only visible/qualifying players see.
- **Smart Air Block Control:** Toggle **Include Air Blocks** per animation to either clear old blocks cleanly between frames or overlay blocks without erasing air.
- **Entity Snapshots & Mob Protection:** Optionally capture and spawn entities inside your region with **Freeze Entity AI & Movement**. Frozen mobs cannot be targeted or damaged by other mobs or stray arrows, and operators in Editor Mode can 1-hit remove any non-player entity inside the region.
- **Per-Frame Timing, Conditions & Sounds:**
  - Set custom tick delays for individual frames.
  - Add conditional **Jump** or **Skip** rules on any frame (with built-in infinite-loop protection).
  - Attach custom or vanilla sounds to individual frames with adjustable **Volume**, **Pitch**, **Hearing Distance**, and instant **Preview**.
- **11 Play Conditions:** Trigger or pause playback based on **Time of Day** (Day, Night, Sunset, Midnight), **Weather** (Clear, Rain, Thunder), **Moon Phase**, **Player Distance**, **Minimum Players Nearby**, **Permission**, **Held/Worn Item**, **Sneaking**, **Looking at Region**, **Redstone Power**, plus an **Invert Conditions** toggle.
- **Auto-Play & Playback Modes:** Supports **Once**, **Loop**, and **Ping-Pong** playback, customizable start delays and loop pauses, instant **Rewind**, and automatic startup on server boot.
- **Lightweight GZIP Storage:** Frames are stored in a compact binary format with full backward compatibility.

## Quick Start

1. Run `/uba wand` (or `/uba pos1` and `/uba pos2`) to select your region.
2. Run `/uba create <name>` to create the animation, enter Editor Mode, and open the Edit GUI.
3. Build your first frame and click **+ Capture New Frame** (or Shift + Right-Click with the Slot 9 tool).
4. Edit your build, capture more frames, and click **Play Animation** to watch it run.
5. Run `/uba exit` to leave Editor Mode.

## Commands

| Command | Description |
| :--- | :--- |
| `/uba menu` | Open the main animations browser GUI |
| `/uba gui [name]` | Open the edit GUI for an animation |
| `/uba wand` | Get the region selection wand |
| `/uba pos1` / `/uba pos2` / `/uba deselect` | Set or clear your region selection |
| `/uba create <name>` / `/uba delete <name>` | Create or delete an animation |
| `/uba edit <name>` / `/uba exit` | Enter or exit Editor Mode |
| `/uba frame <action> <name> ...` | Add, save, load, insert, duplicate, delete, move, set delay/condition, or open single-frame GUI |
| `/uba set <name> <setting> <value>` | Change animation settings and play conditions |
| `/uba play \| pause \| resume \| rewind \| stop <name>` | Control animation playback |
| `/uba list` / `/uba info <name>` / `/uba reload` | List animations, view details, or reload configs |

## Permissions

| Permission | Description |
| :--- | :--- |
| `uba.admin` | Full access to all UltimateBlockAnimation features |
| `uba.menu` | Access `/uba menu`, `/uba list`, and `/uba info` |
| `uba.gui` | Open animation edit GUIs |
| `uba.edit` | Select regions, create/delete animations, edit frames, and change settings |
| `uba.play` | Play, pause, resume, rewind, and stop animations |
| `uba.reload` | Reload plugin configuration and messages |

## Requirements

- **Server:** Paper `1.21.11` or newer (and Paper forks)
- **Java:** Java 21+
