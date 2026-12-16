<div align="center">

<img width="100%" alt="UltimateBlockAnimation Banner" src="https://github.com/user-attachments/assets/15602311-325b-4713-8927-52f09168d36b" />

<br />

**Create animated builds, moving gates, cutscenes, and 3D particle effects right inside Minecraft—no config editing needed.**

<br />

<a href="https://modrinth.com/plugin/ultimateblockanimation"><img alt="Download on Modrinth" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/available/modrinth_vector.svg" /></a>
<a href="https://discord.gg/your-invite"><img alt="Join Discord" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/social/discord-plural_vector.svg" /></a>
<a href="https://github.com/MrKingLe0/UltimateBlockAnimation/wiki"><img alt="Read Documentation" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/documentation/generic_vector.svg" /></a>

<br />

<kbd>Paper 1.21.11+ / 26.2</kbd> &nbsp; <kbd>Java 21+</kbd> &nbsp; <kbd>No Dependencies</kbd>

</div>

---

## ▸ Features

* **In-Game Editor** — Select an area with `/uba wand`, build frame by frame like a flipbook, and control everything from clean menus (`/uba`).
* **Flexible Playback** — Play once, loop, bounce (ping-pong), or reverse. Choose between real world blocks or lag-free client-side packet blocks.
* **42 Particle Effects** — Add customizable 3D shapes and motion patterns (magic circles, spirals, waves, pillars, trees, and more) to any frame—or place particle presets permanently in your world.
* **Entity & Armor Stand Support** — Animate mobs and armor stands alongside your blocks, and edit their gear, pose, scale, and hitbox right in-game.
* **Sounds, Commands & Triggers** — Attach sounds and commands to frames, and auto-play animations when players walk close, sneak, look at them, or hold an item.
* **Presets & `.ubapack` Sharing** — Save reusable presets or export animations to move between servers. Place them with a live ghost preview, chat nudge buttons, and automatic terrain restore if deleted.

---

## ▸ Quick Start

1. Download `UltimateBlockAnimation-1.0.0.jar` from [Releases](https://github.com/MrKingLe0/UltimateBlockAnimation/releases) or [Modrinth](https://modrinth.com/plugin/ultimateblockanimation) and drop it into your `plugins/` folder.
2. Restart your server and run `/uba wand`.
3. <kbd>Left-Click</kbd> and <kbd>Right-Click</kbd> two opposite corners of your build, then run `/uba create <name>`.
4. Build Frame #1 and <kbd>Shift</kbd> + <kbd>Right-Click</kbd> your Editor star to save it. Change blocks and capture as many frames as you want.
5. Hit **Play** in the menu or run `/uba play <name>`. Run `/uba exit` when you're done.

---

## ▸ Commands & Permissions

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/uba` or `/uba menu` | Open the main menu | `uba.menu` |
| `/uba wand` | Get the selection wand (<kbd>Q</kbd> to remove) | `uba.edit` |
| `/uba create <name>` / `/uba delete <name>` | Create or delete an animation | `uba.edit` |
| `/uba edit <name>` / `/uba exit` | Enter or leave Editor Mode | `uba.edit` |
| `/uba play\|pause\|resume\|rewind\|stop <name>` | Control playback | `uba.play` |
| `/uba animpresets` | Open saved animation presets | `uba.edit` |
| `/uba presets` | Open the Particle Presets Studio | `uba.edit` |
| `/uba export <name>` / `/uba import` | Export or import `.ubapack` files | `uba.edit` |
| `/uba reload` | Reload config and messages | `uba.reload` |

> **Aliases:** `/ubanim`, `/blockanim` &nbsp;|&nbsp; **Admin Wildcard:** `uba.admin` (default: OP)

---

## ▸ Building from Source

```bash
git clone [https://github.com/MrKingLe0/UltimateBlockAnimation.git](https://github.com/MrKingLe0/UltimateBlockAnimation.git)
cd UltimateBlockAnimation
./gradlew clean build
