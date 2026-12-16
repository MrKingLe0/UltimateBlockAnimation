package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameParticle;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.ParticleCatalog;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Paginated 54-slot GUI for viewing, adding, previewing, toggling, deleting per-frame particles,
 * and giving the admin the interactive Particle Editor Tool.
 */
public final class ParticleListGui implements MenuHolder {

    private static final int[] ITEM_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final int page;
    private final boolean returnToAnimationGui;
    private final Inventory inventory;

    public ParticleListGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                           int frameIndex, int page, boolean returnToAnimationGui) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.returnToAnimationGui = returnToAnimationGui;
        int totalPages = Math.max(1, (int) Math.ceil((double) getParticles().size() / ITEM_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " particles")
                        + " &8| &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int page, boolean returnToAnimationGui) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            if (returnToAnimationGui) {
                AnimationEditGui.open(plugin, player, animation);
            } else {
                FrameListGui.open(plugin, player, animation, 0);
            }
            return;
        }
        ParticleListGui gui = new ParticleListGui(plugin, player, animation, frameIndex, page, returnToAnimationGui);
        player.openInventory(gui.getInventory());
    }

    private List<FrameParticle> getParticles() {
        AnimationFrame frame = animation.getFrame(frameIndex);
        return frame != null ? frame.getParticles() : List.of();
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        List<FrameParticle> particles = getParticles();
        int perPage = ITEM_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) particles.size() / perPage));
        int start = page * perPage;

        // Slot 4: Header
        inventory.setItem(4, new ItemBuilder(Material.AMETHYST_CLUSTER)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " particle effects")
                        + " &7(" + particles.size() + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("place particles with the particle tool or add here."),
                        "&7" + SmallCapsUtil.toSmallCaps("tool left-click: place particle at your spot."),
                        "&7" + SmallCapsUtil.toSmallCaps("tool right-click: edit last placed particle."),
                        "&7" + SmallCapsUtil.toSmallCaps("tool shift + right-click: open this particle list.")
                )
                .glow(!particles.isEmpty())
                .build());

        for (int slotIdx = 0; slotIdx < perPage; slotIdx++) {
            int pIdx = start + slotIdx;
            int guiSlot = ITEM_SLOTS[slotIdx];
            if (pIdx >= particles.size()) {
                inventory.setItem(guiSlot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .name("&8" + SmallCapsUtil.toSmallCaps("empty slot"))
                        .build());
                continue;
            }
            FrameParticle fp = particles.get(pIdx);
            Material icon = fp.isEnabled() ? ParticleCatalog.iconForKey(fp.getParticleKey()) : Material.GRAY_DYE;

            inventory.setItem(guiSlot, new ItemBuilder(icon)
                    .name((fp.isEnabled() ? "&d&l" : "&8&l") + "#" + (pIdx + 1) + " &f" + ParticleCatalog.formatName(fp.getParticleKey()))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("status") + ": " + (fp.isEnabled() ? "&aEnabled" : "&cDisabled"),
                            "&7" + SmallCapsUtil.toSmallCaps("pattern") + ": &b" + fp.getPattern().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("count") + ": &f" + fp.getCount()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("size") + ": &f" + String.format("%.1f", fp.getRadius())
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("duration") + ": &f" + fp.formatDuration()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("delay") + ": &f" + fp.getDelayTicks() + "t",
                            "&7" + SmallCapsUtil.toSmallCaps("offset") + ": &f" + fp.formatCoords(),
                            "",
                            "&e▸ " + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("edit properties"),
                            "&a▸ " + SmallCapsUtil.toSmallCaps("shift + left") + ": &f" + SmallCapsUtil.toSmallCaps("preview now"),
                            "&b▸ " + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("toggle on / off"),
                            "&c▸ " + SmallCapsUtil.toSmallCaps("shift + right") + ": &f" + SmallCapsUtil.toSmallCaps("delete")
                    )
                    .glow(fp.isEnabled())
                    .hideFlags()
                    .build());
        }

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps(returnToAnimationGui ? "back to animation" : "back to frame editor"))
                .build());

        if (page > 0) {
            inventory.setItem(46, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(47, new ItemBuilder(Material.BOOKSHELF)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("add from preset"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("import a saved particle preset into"),
                        "&7" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " at your current location.")
                )
                .build());

        inventory.setItem(48, new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("get particle editor tool"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("gives you the particle placement wand."),
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: place particle where you stand/look."),
                        "&7" + SmallCapsUtil.toSmallCaps("right-click: open particle property editor."),
                        "&7" + SmallCapsUtil.toSmallCaps("removed automatically when exiting editor mode."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to receive tool")
                )
                .glow(true)
                .build());

        boolean liveVisible = plugin.getEditorManager().isEditorParticlesVisible(viewer.getUniqueId());
        inventory.setItem(49, new ItemBuilder(liveVisible ? Material.ENDER_EYE : Material.ENDER_PEARL)
                .name((liveVisible ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps("live particles") + ": "
                        + (liveVisible ? "&a" + SmallCapsUtil.toSmallCaps("shown") : "&c" + SmallCapsUtil.toSmallCaps("hidden")))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("shows or hides this frame's live particles"),
                        "&7" + SmallCapsUtil.toSmallCaps("while you are in editor mode."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to " + (liveVisible ? "hide" : "show"))
                )
                .glow(liveVisible)
                .build());

        inventory.setItem(50, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("add particle at my spot"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("adds a new particle at your current location"),
                        "&7" + SmallCapsUtil.toSmallCaps("and opens its property editor immediately.")
                )
                .build());

        if (page + 1 < totalPages) {
            inventory.setItem(52, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next page") + " »")
                    .build());
        }

        if (!particles.isEmpty()) {
            inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                    .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all particles"))
                    .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to clear all " + particles.size() + " particles"))
                    .build());
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == 45) {
            clickSound();
            if (returnToAnimationGui) {
                AnimationEditGui.open(plugin, viewer, animation);
            } else {
                SingleFrameEditGui.open(plugin, viewer, animation, frameIndex);
            }
            return;
        }
        if (slot == 46 && page > 0) {
            clickSound();
            open(plugin, viewer, animation, frameIndex, page - 1, returnToAnimationGui);
            return;
        }
        if (slot == 52) {
            int totalPages = Math.max(1, (int) Math.ceil((double) getParticles().size() / ITEM_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                open(plugin, viewer, animation, frameIndex, page + 1, returnToAnimationGui);
            }
            return;
        }

        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            AnimationEditGui.open(plugin, viewer, animation);
            return;
        }

        if (slot == 47) {
            clickSound();
            ParticlePresetGui.openForFrame(plugin, viewer, animation, frameIndex, -1, returnToAnimationGui, 0);
            return;
        }

        if (slot == 48) {
            // Ensure admin is in editor mode for this animation so exiting editor mode takes back the tool
            EditorManager editorManager = plugin.getEditorManager();
            EditorManager.EditorSession session = editorManager.getSession(viewer.getUniqueId());
            if (session == null || !session.animationName.equalsIgnoreCase(animation.getName())) {
                editorManager.enterEditor(viewer, animation);
                session = editorManager.getSession(viewer.getUniqueId());
            }
            if (session != null) {
                session.currentFrameIndex = frameIndex;
                editorManager.refreshEditorItem(viewer, animation, session);
            }
            editorManager.giveParticleTool(viewer, animation);
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
            plugin.getMessageManager().send(viewer, "particle.tool-given", "%frame%", String.valueOf(frameIndex + 1));
            viewer.closeInventory();
            return;
        }

        if (slot == 49) {
            plugin.getEditorManager().toggleEditorParticlesVisible(viewer.getUniqueId());
            clickSound();
            render();
            return;
        }

        if (slot == 50) {
            Location loc = viewer.getLocation().clone().add(0, 1.0, 0);
            FrameParticle fp = new FrameParticle(0, 0, 0);
            fp.setFromWorldLocation(animation.getRegion(), loc);
            frame.addParticle(fp);
            plugin.getAnimationManager().save(animation);
            fp.spawnAt(loc);
            int newIdx = frame.getParticles().size() - 1;
            EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
            if (session != null && session.animationName.equalsIgnoreCase(animation.getName())) {
                session.lastParticleIndex = newIdx;
            }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            ParticleEditGui.open(plugin, viewer, animation, frameIndex, newIdx, returnToAnimationGui);
            return;
        }

        if (slot == 53 && event.isShiftClick()) {
            if (!frame.getParticles().isEmpty()) {
                frame.clearParticles();
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.0f);
                open(plugin, viewer, animation, frameIndex, 0, returnToAnimationGui);
            }
            return;
        }

        for (int slotIdx = 0; slotIdx < ITEM_SLOTS.length; slotIdx++) {
            if (ITEM_SLOTS[slotIdx] == slot) {
                int pIdx = page * ITEM_SLOTS.length + slotIdx;
                List<FrameParticle> list = frame.getParticles();
                if (pIdx < 0 || pIdx >= list.size()) return;
                FrameParticle fp = list.get(pIdx);

                if (event.getClick() == ClickType.LEFT) {
                    clickSound();
                    ParticleEditGui.open(plugin, viewer, animation, frameIndex, pIdx, returnToAnimationGui);
                } else if (event.getClick() == ClickType.SHIFT_LEFT) {
                    Location pLoc = fp.toWorldLocation(animation.getRegion());
                    if (pLoc != null) {
                        plugin.getMessageManager().send(viewer, "particle.previewed",
                                "%particle%", ParticleCatalog.formatName(fp.getParticleKey()));
                        fp.previewForTwoSeconds(plugin, viewer, animation.getName(), pLoc,
                                () -> open(plugin, viewer, animation, frameIndex, page, returnToAnimationGui));
                    }
                } else if (event.getClick() == ClickType.RIGHT) {
                    fp.setEnabled(!fp.isEnabled());
                    plugin.getAnimationManager().save(animation);
                    clickSound();
                    render();
                } else if (event.getClick() == ClickType.SHIFT_RIGHT) {
                    frame.removeParticle(pIdx);
                    plugin.getAnimationManager().save(animation);
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.1f);
                    open(plugin, viewer, animation, frameIndex, page, returnToAnimationGui);
                }
                return;
            }
        }
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
