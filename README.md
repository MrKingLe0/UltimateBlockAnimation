<div align="center">
<img width="1280" height="640" alt="uba_banner" src="https://github.com/user-attachments/assets/125250a7-0a0b-4529-b85f-1948a055c379" />

**Create animated builds, moving gates, cutscenes, and 3D particle effects right inside Minecraft—no config editing needed.**

<a href="https://discord.com/invite/r4gRhda8Mw"><img alt="Discord" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/social/discord-plural_vector.svg"></a>
<a href="https://github.com/MrKingLe0/UltimateBlockAnimation/wiki"><img alt="Documentation" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/documentation/generic_vector.svg"></a>
<a href="https://modrinth.com/plugin/ultimateblockanimation"><img alt="Download on Modrinth" height="40" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/available/modrinth_vector.svg" /></a>

<kbd>Paper 1.21.11+ / 26.x</kbd> &nbsp; <kbd>Java 21+</kbd> &nbsp; <kbd>No Dependencies</kbd>

</div>

---

## ▸ Features

* **In-Game Editor** — Select an area with `/uba wand`, build frame by frame like a flipbook, and control everything from clean menus (`/uba`).
* **Easy Playback** — Play once, loop, bounce (ping-pong), or reverse. Choose between real blocks or fake client-side blocks.
* **40+ Particle Effects** — Add customizable 3D shapes and motion patterns (magic circles, spirals, waves, pillars, trees, and more) to any frame—or place particle presets permanently in your world.
* **Entity & Armor Stand Support** — Animate mobs and armor stands alongside your blocks, and edit their gear, pose, scale, and hitbox right in-game.
* **Sounds, Commands & Triggers** — Attach sounds and commands to each frame, and auto-play animations when it meets the condition that you set.
* **Presets & `.ubapack` Sharing** — Save your presets or export animations to move between servers easily! Place them with a live ghost preview, control place using chat buttons, and automatically restore terrain if deleted.

---

## ▸ Quick Start

1. Drop `UltimateBlockAnimation-1.0.0.jar` into your `plugins/` folder and restart your server.
2. Run `/uba wand` and <kbd>Left-Click</kbd> / <kbd>Right-Click</kbd> two opposite corners of your build.
3. Run `/uba create <name>` (or open `/uba` and click **Create**).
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

## ▸ FAQ

<details>
<summary><strong>Will this lag my server?</strong></summary>

No. It skips unchanged blocks between frames, saves off the main thread, and supports Packet Mode for lightweight decorative loops.
</details>

<details>
<summary><strong>What happens if I delete a placed preset?</strong></summary>

The plugin backs up the original blocks before placing a preset or import—deleting it restores your terrain automatically.
</details>

<details>
<summary><strong>Can I move animations to another server?</strong></summary>

Yes. Use `/uba export <name>` to create a `.ubapack` file, drop it in the other server's `imports/` folder, and place it with `/uba import`.
</details>

<details>
<summary><strong>Does it work on Spigot or older versions?</strong></summary>

No—this plugin is built for **Paper `1.21.11+` / `26.2`** (and Paper forks like Purpur) on **Java 21+**.
</details>

---

## ▸ Requirements

* **Server:** Paper `1.21.11+` (or Purpur / Paper forks)
* **Java:** Java 21 or newer
* **Dependencies:** None
