package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.ParticlePresetManager;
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
 * Categorized, paginated 54-slot visual picker for ALL Paper 1.21.11+ particles
 * with intuitive Material icons, live right-click preview, and custom chat input for future versions.
 */
public final class ParticlePickerGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };
    private static final int[] CATEGORY_SLOTS = {1, 2, 3, 5, 6, 7};

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final int particleIndex;
    private final ParticleCatalog.Category category;
    private final int page;
    private final boolean returnToAnimationGui;
    private final String presetName;
    private final String worldEffectId;
    private final Inventory inventory;

    public ParticlePickerGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                             int frameIndex, int particleIndex, ParticleCatalog.Category category,
                             int page, boolean returnToAnimationGui) {
        this(plugin, viewer, animation, frameIndex, particleIndex, category, page, returnToAnimationGui, null, null);
    }

    public ParticlePickerGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                             int frameIndex, int particleIndex, ParticleCatalog.Category category,
                             int page, boolean returnToAnimationGui, String presetName, String worldEffectId) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.particleIndex = particleIndex;
        this.category = category != null ? category : ParticleCatalog.Category.ALL;
        this.returnToAnimationGui = returnToAnimationGui;
        this.presetName = presetName;
        this.worldEffectId = worldEffectId;
        int totalPages = Math.max(1, (int) Math.ceil((double) ParticleCatalog.getByCategory(this.category).size() / GRID_SLOTS.length));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("select particle")
                        + " &8(" + (this.page + 1) + "/" + totalPages + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int particleIndex, ParticleCatalog.Category category,
                            int page, boolean returnToAnimationGui) {
        ParticlePickerGui gui = new ParticlePickerGui(plugin, player, animation,
                frameIndex, particleIndex, category, page, returnToAnimationGui, null, null);
        player.openInventory(gui.getInventory());
    }

    public static void openForPreset(UltimateBlockAnimation plugin, Player player, String presetName,
                                     ParticleCatalog.Category category, int page) {
        openForPreset(plugin, player, presetName, null, category, page);
    }

    public static void openForPreset(UltimateBlockAnimation plugin, Player player, String presetName,
                                     String worldEffectId, ParticleCatalog.Category category, int page) {
        ParticlePickerGui gui = new ParticlePickerGui(plugin, player, null,
                -1, -1, category, page, false, presetName, worldEffectId);
        player.openInventory(gui.getInventory());
    }

    private FrameParticle getTargetParticle() {
        if (presetName != null) {
            return plugin.getParticlePresetManager().getPreset(presetName);
        }
        if (animation == null) return null;
        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) return null;
        List<FrameParticle> list = frame.getParticles();
        if (particleIndex < 0 || particleIndex >= list.size()) return null;
        return list.get(particleIndex);
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.PURPLE_STAINED_GLASS_PANE);

        // Category tabs on top row
        ParticleCatalog.Category[] cats = ParticleCatalog.Category.values();
        for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
            ParticleCatalog.Category c = cats[i];
            boolean active = c == category;
            inventory.setItem(CATEGORY_SLOTS[i], new ItemBuilder(c.getIcon())
                    .name((active ? "&a&l" : "&f&l") + SmallCapsUtil.toSmallCaps(c.getDisplayName()))
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("count") + ": &f" + ParticleCatalog.getByCategory(c).size(),
                            active ? "&a✔ " + SmallCapsUtil.toSmallCaps("selected") : "&e▸ " + SmallCapsUtil.toSmallCaps("click to filter")
                    )
                    .glow(active)
                    .hideFlags()
                    .build());
        }

        FrameParticle current = getTargetParticle();
        String activeKey = current != null ? current.getParticleKey() : "";

        List<ParticleCatalog.ParticleEntry> entries = ParticleCatalog.getByCategory(category);
        int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / GRID_SLOTS.length));
        int start = page * GRID_SLOTS.length;

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            int slot = GRID_SLOTS[i];
            if (idx >= entries.size()) {
                inventory.setItem(slot, new ItemBuilder(Material.LIGHT_GRAY_STAINED_GLASS_PANE).name(" ").build());
                continue;
            }
            ParticleCatalog.ParticleEntry entry = entries.get(idx);
            boolean selected = entry.key().equalsIgnoreCase(activeKey);
            inventory.setItem(slot, new ItemBuilder(entry.icon())
                    .name((selected ? "&a&l" : "&f&l") + entry.displayName())
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("key") + ": &b" + entry.key(),
                            "",
                            selected
                                    ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently selected")
                                    : "&e▸ " + SmallCapsUtil.toSmallCaps("left-click: select"),
                            "&b▸ " + SmallCapsUtil.toSmallCaps("right-click: preview in front of you")
                    )
                    .glow(selected)
                    .hideFlags()
                    .build());
        }

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to particle editor"))
                .build());

        if (page > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(49, new ItemBuilder(Material.NAME_TAG)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("custom / future particle key"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("enter any minecraft particle key via chat"),
                        "&7" + SmallCapsUtil.toSmallCaps("(supports newer versions automatically!)."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to type in chat")
                )
                .glow(true)
                .build());

        if (page + 1 < totalPages) {
            inventory.setItem(51, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e" + SmallCapsUtil.toSmallCaps("next page") + " »")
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
            reopenEditor();
            return;
        }
        if (slot == 47 && page > 0) {
            clickSound();
            reopenSelf(category, page - 1);
            return;
        }
        if (slot == 51) {
            int totalPages = Math.max(1, (int) Math.ceil((double) ParticleCatalog.getByCategory(category).size() / GRID_SLOTS.length));
            if (page + 1 < totalPages) {
                clickSound();
                reopenSelf(category, page + 1);
            }
            return;
        }

        // Category tabs
        ParticleCatalog.Category[] cats = ParticleCatalog.Category.values();
        for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
            if (CATEGORY_SLOTS[i] == slot) {
                clickSound();
                reopenSelf(cats[i], 0);
                return;
            }
        }

        FrameParticle target = getTargetParticle();
        if (target == null) {
            if (presetName != null) {
                ParticlePresetGui.openStandalone(plugin, viewer, 0);
            } else {
                ParticleListGui.open(plugin, viewer, animation, frameIndex, 0, returnToAnimationGui);
            }
            return;
        }

        if (slot == 49) {
            clickSound();
            viewer.closeInventory();
            plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "particle key (e.g. soul_fire_flame)");
            plugin.getChatInputManager().requestInput(viewer, input -> {
                String norm = FrameParticle.normalizeKey(input);
                if (FrameParticle.resolveParticle(norm) == null) {
                    plugin.getMessageManager().send(viewer, "particle.invalid-key", "%value%", norm);
                } else {
                    target.setParticleKey(norm);
                    saveTarget();
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                }
                reopenEditor();
            }, this::reopenEditor);
            return;
        }

        List<ParticleCatalog.ParticleEntry> entries = ParticleCatalog.getByCategory(category);
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                int idx = page * GRID_SLOTS.length + i;
                if (idx < 0 || idx >= entries.size()) return;
                ParticleCatalog.ParticleEntry entry = entries.get(idx);

                if (event.getClick() == ClickType.RIGHT) {
                    Location origin = getPreviewOrigin(target);
                    FrameParticle preview = target.copy();
                    preview.setParticleKey(entry.key());
                    plugin.getMessageManager().send(viewer, "particle.previewed", "%particle%", entry.displayName());
                    preview.previewForTwoSeconds(plugin, viewer, animation != null ? animation.getName() : null, origin,
                            () -> reopenSelf(category, page));
                } else {
                    target.setParticleKey(entry.key());
                    saveTarget();
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                    reopenEditor();
                }
                return;
            }
        }
    }

    private void saveTarget() {
        if (presetName != null) {
            plugin.getParticlePresetManager().save();
        } else if (animation != null) {
            plugin.getAnimationManager().save(animation);
        }
    }

    private Location getPreviewOrigin(FrameParticle fp) {
        if (presetName != null) {
            ParticlePresetManager pm = plugin.getParticlePresetManager();
            ParticlePresetManager.WorldPresetEffect wpe = worldEffectId != null
                    ? pm.getWorldEffectById(worldEffectId)
                    : pm.findNearestWorldEffectForPreset(presetName, viewer.getLocation(), 32.0);
            if (wpe != null) {
                Location loc = wpe.toLocation();
                if (loc != null) return loc;
            }
        } else if (animation != null) {
            Location loc = fp.toWorldLocation(animation.getRegion());
            if (loc != null) return loc;
        }
        return viewer.getEyeLocation().clone()
                .add(viewer.getEyeLocation().getDirection().normalize().multiply(2.5));
    }

    private void reopenEditor() {
        if (presetName != null) {
            ParticleEditGui.openPlacedPreset(plugin, viewer, presetName, worldEffectId);
        } else {
            ParticleEditGui.open(plugin, viewer, animation, frameIndex, particleIndex, returnToAnimationGui);
        }
    }

    private void reopenSelf(ParticleCatalog.Category cat, int p) {
        if (presetName != null) {
            openForPreset(plugin, viewer, presetName, worldEffectId, cat, p);
        } else {
            open(plugin, viewer, animation, frameIndex, particleIndex, cat, p, returnToAnimationGui);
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
