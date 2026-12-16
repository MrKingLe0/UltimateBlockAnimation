package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.AnimationManager;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockRegion;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Main paginated GUI (/uba menu) with a symmetrical Purple-Blue gradient theme,
 * 28-slot framed animation grid, centered controls, and full Small Caps styling.
 */
public final class MainMenuGui implements MenuHolder {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final int page;
    private final Inventory inventory;
    private final List<BlockAnimation> pageItems = new ArrayList<>();

    public MainMenuGui(UltimateBlockAnimation plugin, Player viewer, int page) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.page = Math.max(0, page);
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&lᴜ&#8572EE&lʙ&#6F87F7&lᴀ &8| &#79B8FF"
                        + SmallCapsUtil.toSmallCaps("all animations")
                        + " &8(" + SmallCapsUtil.toSmallCaps("page") + " " + (this.page + 1) + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, int page) {
        MainMenuGui gui = new MainMenuGui(plugin, player, page);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillColorfulMainBorder(inventory);
        pageItems.clear();

        List<BlockAnimation> all = new ArrayList<>(plugin.getAnimationManager().getAllAnimations());
        int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) GRID_SLOTS.length));
        int clampedPage = Math.min(page, totalPages - 1);
        int start = clampedPage * GRID_SLOTS.length;

        int playingCount = 0;
        for (BlockAnimation a : all) {
            if (plugin.getPlaybackManager().isPlaying(a.getName())) {
                playingCount++;
            }
        }
        int particlePresetCount = plugin.getParticlePresetManager().getPresetNames().size();
        int animPresetCount = plugin.getAnimationManager().listAnimationPresets().size();
        int worldSpots = plugin.getParticlePresetManager().getTotalWorldEffectsCount();

        // Top Center Brand Header (Slot 4)
        inventory.setItem(4, new ItemBuilder(Material.NETHER_STAR)
                .name("&#9B5DE5&lᴜʟᴛɪᴍᴀᴛᴇ&#7B7FF2&lʙʟᴏᴄᴋ&#5AA2FF&lᴀɴɪᴍᴀᴛɪᴏɴ &8v" + plugin.getPluginMeta().getVersion())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("animations") + ": &b" + all.size()
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("playing") + ": &a" + playingCount,
                        "&7" + SmallCapsUtil.toSmallCaps("anim presets") + ": &#79B8FF" + animPresetCount
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("particle presets") + ": &d" + particlePresetCount,
                        "&7" + SmallCapsUtil.toSmallCaps("forever world spots") + ": &b" + worldSpots
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("by king_le0_")
                )
                .glow(true)
                .build());

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            int slot = GRID_SLOTS[i];
            if (idx >= all.size()) {
                if (all.isEmpty() && i == 10) {
                    inventory.setItem(slot, new ItemBuilder(Material.BLUE_STAINED_GLASS_PANE)
                            .name("&#79B8FF&l" + SmallCapsUtil.toSmallCaps("no animations yet"))
                            .lore(
                                    "&7" + SmallCapsUtil.toSmallCaps("grab the region wand below, select"),
                                    "&7" + SmallCapsUtil.toSmallCaps("pos1 & pos2, then click create!")
                            )
                            .build());
                } else {
                    inventory.setItem(slot, GuiStyle.emptySlotPane(" "));
                }
                continue;
            }
            BlockAnimation anim = all.get(idx);
            pageItems.add(anim);
            boolean playing = plugin.getPlaybackManager().isPlaying(anim.getName());
            boolean paused = plugin.getPlaybackManager().isPaused(anim.getName());

            Material icon = playing ? Material.LIME_CONCRETE : (paused ? Material.LIGHT_BLUE_CONCRETE : Material.PURPLE_CONCRETE);
            String status = playing ? "&a" + SmallCapsUtil.toSmallCaps("playing")
                    : (paused ? "&b" + SmallCapsUtil.toSmallCaps("paused") : "&7" + SmallCapsUtil.toSmallCaps("stopped"));

            ItemStack item = new ItemBuilder(icon)
                    .name("&#9B5DE5&l" + anim.getName())
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("status") + ": " + status,
                            "&7" + SmallCapsUtil.toSmallCaps("frames") + ": &f" + anim.getFrameCount()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("size") + ": &b" + anim.getRegion().getWidth() + "x"
                                    + anim.getRegion().getHeight() + "x" + anim.getRegion().getLength(),
                            "&7" + SmallCapsUtil.toSmallCaps("world") + ": &f" + anim.getRegion().getWorldName()
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("mode") + ": &b" + anim.getUpdateMode().getDisplayName(),
                            "&7" + SmallCapsUtil.toSmallCaps("entities") + ": " + (anim.isIncludeEntities() ? "&a" + SmallCapsUtil.toSmallCaps("on") : "&c" + SmallCapsUtil.toSmallCaps("off"))
                                    + " &8| &7" + SmallCapsUtil.toSmallCaps("auto-play") + ": " + (anim.isAutoPlay() ? "&a" + SmallCapsUtil.toSmallCaps("yes") : "&7" + SmallCapsUtil.toSmallCaps("no")),
                            "&7" + SmallCapsUtil.toSmallCaps("conditions") + ": " + (anim.getPlayCondition().hasAnyCondition() ? "&b" + SmallCapsUtil.toSmallCaps("active") : "&7" + SmallCapsUtil.toSmallCaps("none")),
                            "",
                            "&b▸ " + SmallCapsUtil.toSmallCaps("left-click: open edit gui"),
                            "&a▸ " + SmallCapsUtil.toSmallCaps("right-click: play / stop"),
                            "&d▸ " + SmallCapsUtil.toSmallCaps("shift + right: enter editor mode")
                    )
                    .glow(playing)
                    .hideFlags()
                    .build();

            inventory.setItem(slot, item);
        }

        // Bottom Control Bar — 100% Mirror-Symmetrical:
        // [45 Prev] [46 Particle Presets] [47 Anim Presets] [48 Wand] [49 +CREATE] [50 Import] [51 Reload] [52 Help] [53 Next]
        if (clampedPage > 0) {
            inventory.setItem(45, new ItemBuilder(Material.ARROW)
                    .name("&#79B8FF&l« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .lore("&7" + SmallCapsUtil.toSmallCaps("go to page") + " " + clampedPage)
                    .build());
        }

        inventory.setItem(46, new ItemBuilder(Material.AMETHYST_CLUSTER)
                .name("&#B388FF&l" + SmallCapsUtil.toSmallCaps("particle presets") + " &7(" + particlePresetCount + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("create, edit, preview, and place forever"),
                        "&7" + SmallCapsUtil.toSmallCaps("particle effects in the world or frames."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click to open particle studio")
                )
                .glow(true)
                .build());

        inventory.setItem(47, new ItemBuilder(Material.BOOKSHELF)
                .name("&#79B8FF&l" + SmallCapsUtil.toSmallCaps("animation presets") + " &7(" + animPresetCount + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("place saved reusable animations anywhere"),
                        "&7" + SmallCapsUtil.toSmallCaps("with live ghost preview & chat controller."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click to browse animation presets")
                )
                .glow(animPresetCount > 0)
                .build());

        inventory.setItem(48, new ItemBuilder(Material.BLAZE_ROD)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("region wand"))
                .lore(
                        "&a▸ " + SmallCapsUtil.toSmallCaps("left-click: get selection wand"),
                        "&e▸ " + SmallCapsUtil.toSmallCaps("right-click: deselect pos1 / pos2")
                )
                .glow(true)
                .build());

        inventory.setItem(49, new ItemBuilder(Material.EMERALD_BLOCK)
                .name("&a&l+ " + SmallCapsUtil.toSmallCaps("create new animation"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("creates an animation from your"),
                        "&7" + SmallCapsUtil.toSmallCaps("current pos1 / pos2 wand selection."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click and type the name in chat")
                )
                .glow(true)
                .build());

        inventory.setItem(50, new ItemBuilder(Material.HOPPER)
                .name("&#79B8FF&l" + SmallCapsUtil.toSmallCaps("import pack (.ubapack)"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("import & place shareable .ubapack files"),
                        "&7" + SmallCapsUtil.toSmallCaps("with the interactive chat controller."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click to browse packs")
                )
                .build());

        inventory.setItem(51, new ItemBuilder(Material.SUNFLOWER)
                .name("&#B388FF&l" + SmallCapsUtil.toSmallCaps("reload plugin"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("reloads config.yml, messages.yml,"),
                        "&7" + SmallCapsUtil.toSmallCaps("and particle_presets.yml live."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click to reload")
                )
                .build());

        inventory.setItem(52, new ItemBuilder(Material.KNOWLEDGE_BOOK)
                .name("&#79B8FF&l" + SmallCapsUtil.toSmallCaps("commands & quick guide"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("prints all /uba commands & shortcuts"),
                        "&7" + SmallCapsUtil.toSmallCaps("directly into your chat."),
                        "",
                        "&b▸ " + SmallCapsUtil.toSmallCaps("click to view help")
                )
                .build());

        if (clampedPage + 1 < totalPages) {
            inventory.setItem(53, new ItemBuilder(Material.ARROW)
                    .name("&#79B8FF&l" + SmallCapsUtil.toSmallCaps("next page") + " »")
                    .lore("&7" + SmallCapsUtil.toSmallCaps("go to page") + " " + (clampedPage + 2))
                    .build());
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }

        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == slot) {
                if (i >= pageItems.size()) return;
                BlockAnimation anim = pageItems.get(i);
                ClickType click = event.getClick();
                if (click == ClickType.SHIFT_RIGHT) {
                    if (!hasPerm("uba.edit")) return;
                    viewer.closeInventory();
                    plugin.getEditorManager().enterEditor(viewer, anim);
                } else if (click.isRightClick()) {
                    if (!hasPerm("uba.play")) return;
                    if (plugin.getPlaybackManager().isActive(anim.getName())) {
                        plugin.getPlaybackManager().stop(anim.getName());
                        plugin.getMessageManager().send(viewer, "playback.stopped", "%name%", anim.getName());
                    } else {
                        if (!plugin.getPlaybackManager().play(anim, null)) {
                            plugin.getMessageManager().send(viewer, "animation.no-frames", "%name%", anim.getName());
                        } else {
                            plugin.getMessageManager().send(viewer, "playback.started",
                                    "%name%", anim.getName(),
                                    "%mode%", anim.getPlaybackMode().getDisplayName(),
                                    "%update%", anim.getUpdateMode().getDisplayName());
                        }
                    }
                    render();
                } else {
                    if (!hasPerm("uba.gui")) return;
                    clickSound();
                    AnimationEditGui.open(plugin, viewer, anim);
                }
                return;
            }
        }

        switch (slot) {
            case 45 -> {
                if (page > 0) {
                    clickSound();
                    open(plugin, viewer, page - 1);
                }
            }
            case 46 -> {
                if (!hasPerm("uba.edit")) return;
                clickSound();
                ParticlePresetGui.openStandalone(plugin, viewer, 0);
            }
            case 47 -> {
                if (!hasPerm("uba.edit")) return;
                clickSound();
                AnimationPresetGui.open(plugin, viewer, 0);
            }
            case 48 -> {
                if (!hasPerm("uba.edit")) return;
                clickSound();
                if (event.isRightClick()) {
                    plugin.getAnimationManager().clearSelection(viewer.getUniqueId());
                    plugin.getMessageManager().send(viewer, "selection.deselected");
                } else {
                    plugin.getEditorManager().giveWand(viewer);
                    plugin.getMessageManager().send(viewer, "selection.wand-given");
                }
            }
            case 49 -> handleCreateFromGui();
            case 50 -> {
                if (!hasPerm("uba.edit")) return;
                clickSound();
                ImportListGui.open(plugin, viewer, 0);
            }
            case 51 -> {
                if (!hasPerm("uba.reload")) return;
                clickSound();
                plugin.reloadPlugin();
                plugin.getMessageManager().send(viewer, "general.reloaded");
                render();
            }
            case 52 -> {
                clickSound();
                viewer.closeInventory();
                viewer.performCommand("uba help");
            }
            case 53 -> {
                int totalPages = Math.max(1, (int) Math.ceil(plugin.getAnimationManager().getAllAnimations().size() / (double) GRID_SLOTS.length));
                if (page + 1 < totalPages) {
                    clickSound();
                    open(plugin, viewer, page + 1);
                }
            }
            default -> {
            }
        }
    }

    private void handleCreateFromGui() {
        if (!hasPerm("uba.edit")) return;
        AnimationManager.Selection sel = plugin.getAnimationManager().getSelection(viewer.getUniqueId());
        if (!sel.isComplete()) {
            plugin.getMessageManager().send(viewer, "selection.incomplete");
            return;
        }
        if (!sel.isSameWorld()) {
            plugin.getMessageManager().send(viewer, "selection.different-worlds");
            return;
        }
        BlockRegion region = sel.toRegion();
        int maxVol = plugin.getConfig().getInt("settings.max-region-volume", 32768);
        if (region.getVolume() > maxVol) {
            plugin.getMessageManager().send(viewer, "selection.too-large",
                    "%volume%", String.valueOf(region.getVolume()),
                    "%max%", String.valueOf(maxVol));
            return;
        }

        viewer.closeInventory();
        plugin.getMessageManager().send(viewer, "chat-input.prompt-create-name");
        plugin.getChatInputManager().requestInput(viewer, inputName -> {
            if (!plugin.getAnimationManager().isValidName(inputName)) {
                plugin.getMessageManager().send(viewer, "animation.invalid-name");
                open(plugin, viewer, page);
                return;
            }
            if (plugin.getAnimationManager().exists(inputName)) {
                plugin.getMessageManager().send(viewer, "animation.already-exists", "%name%", inputName);
                open(plugin, viewer, page);
                return;
            }
            BlockAnimation created = plugin.getAnimationManager().createAnimation(inputName, region);
            plugin.getMessageManager().send(viewer, "animation.created",
                    "%name%", created.getName(),
                    "%volume%", String.valueOf(region.getVolume()));
            plugin.getEditorManager().enterEditor(viewer, created);
            AnimationEditGui.open(plugin, viewer, created);
        }, () -> open(plugin, viewer, page));
    }

    private boolean hasPerm(String perm) {
        if (viewer.hasPermission("uba.admin") || viewer.hasPermission(perm)) {
            return true;
        }
        plugin.getMessageManager().send(viewer, "general.no-permission");
        return false;
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
