<div align="center">

<img width="2720" height="1530" alt="uba_banner" src="https://github.com/user-attachments/assets/15602311-325b-4713-8927-52f09168d36b" />


**Create animated builds, moving gates, cutscenes, and 3D particle effects right inside Minecraft—no config editing needed.**

[[https://img.shields.io/badge/Discord-Join%20Server-5865F2?style=for-the-badge&logo=discord&logoColor=white]](https://discord.gg/your-invite)
[[https://img.shields.io/badge/Wiki-Guides%20%26%20Docs-9B5DE5?style=for-the-badge&logo=gitbook&logoColor=white]](https://github.com/your-repo/wiki)
[[https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white]](https://github.com/your-repo)
[[https://img.shields.io/badge/Issues-Report%20a%20Bug-0EA5E9?style=for-the-badge&logo=github&logoColor=white]](https://github.com/your-repo/issues)

[https://img.shields.io/badge/Paper-1.21.11%2B%20%2F%2026.2-0EA5E9?style=flat-square]
[https://img.shields.io/badge/Java-21%2B-9B5DE5?style=flat-square]
[https://img.shields.io/badge/Dependencies-None-22C55E?style=flat-square]

</div>

---

[https://img.shields.io/badge/%E2%96%B8%20FEATURES-OVERVIEW-9B5DE5?style=for-the-badge]

* **In-Game Editor** — Select an area with `/uba wand`, build frame by frame like a flipbook, and control everything from clean menus (`/uba`).
* **Flexible Playback** — Play once, loop, bounce (ping-pong), or reverse. Choose between real world blocks or lag-free client-side packet blocks.
* **42 Particle Effects** — Add customizable 3D shapes and motion patterns (magic circles, spirals, waves, pillars, trees, and more) to any frame—or place particle presets permanently in your world.
* **Entity & Armor Stand Support** — Animate mobs and armor stands alongside your blocks, and edit their gear, pose, scale, and hitbox right in-game.
* **Sounds, Commands & Triggers** — Attach sounds and commands to frames, and auto-play animations when players walk close, sneak, look at them, or hold an item.
* **Presets & `.ubapack` Sharing** — Save reusable presets or export animations to move between servers. Place them with a live ghost preview, chat nudge buttons, and automatic terrain restore if deleted.

---

[https://img.shields.io/badge/%E2%96%B8%20QUICK%20START-5%20STEPS-797BF1?style=for-the-badge]

1. Drop `UltimateBlockAnimation-1.0.0.jar` into your `plugins/` folder and restart your server.
2. Run `/uba wand` and left-click / right-click two opposite corners of your build.
3. Run `/uba create <name>` (or open `/uba` and click **Create**).
4. Build Frame #1 and **Shift + Right-Click** your Editor star to save it. Change blocks and capture as many frames as you want.
5. Hit **Play** in the menu or run `/uba play <name>`. Run `/uba exit` when you're done.

---

[https://img.shields.io/badge/%E2%96%B8%20COMMANDS-AND%20PERMISSIONS-0EA5E9?style=for-the-badge]

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/uba` or `/uba menu` | Open the main menu | `uba.menu` |
| `/uba wand` | Get the selection wand (`Q` to remove) | `uba.edit` |
| `/uba create <name>` / `/uba delete <name>` | Create or delete an animation | `uba.edit` |
| `/uba edit <name>` / `/uba exit` | Enter or leave Editor Mode | `uba.edit` |
| `/uba play\|pause\|resume\|rewind\|stop <name>` | Control playback | `uba.play` |
| `/uba animpresets` | Open saved animation presets | `uba.edit` |
| `/uba presets` | Open the Particle Presets Studio | `uba.edit` |
| `/uba export <name>` / `/uba import` | Export or import `.ubapack` files | `uba.edit` |
| `/uba reload` | Reload config and messages | `uba.reload` |

> **Aliases:** `/ubanim`, `/blockanim` &nbsp;|&nbsp; **Admin Wildcard:** `uba.admin` (default: OP)

---

[https://img.shields.io/badge/%E2%96%B8%20FAQ-COMMON%20QUESTIONS-9B5DE5?style=for-the-badge]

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

[https://img.shields.io/badge/%E2%96%B8%20REQUIREMENTS-SETUP-0EA5E9?style=for-the-badge]

* **Server:** Paper `1.21.11+` / `26.2` (or Purpur / Paper forks)
* **Java:** Java 21 or newer
* **Dependencies:** None
