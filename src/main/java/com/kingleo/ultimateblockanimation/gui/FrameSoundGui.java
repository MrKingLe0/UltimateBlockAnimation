package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.FrameSound;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Per-frame sound system GUI with visual Sound Picker GUI + Chat Input,
 * Volume, Pitch, Random Pitch Variance, Hearing Distance, Sound Category, Delay Offset, and Audio Source.
 */
public final class FrameSoundGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final Inventory inventory;

    public FrameSoundGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, int frameIndex) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.inventory = Bukkit.createInventory(this, 45,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("frame #" + (frameIndex + 1) + " sound")));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            FrameListGui.open(plugin, player, animation, 0);
            return;
        }
        FrameSoundGui gui = new FrameSoundGui(plugin, player, animation, frameIndex);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.CYAN_STAINED_GLASS_PANE);

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) return;
        FrameSound snd = frame.getSound();

        // Row 2: Enable, Browse Sounds GUI, Custom Chat Input, Preview
        inventory.setItem(10, new ItemBuilder(snd.isEnabled() ? Material.JUKEBOX : Material.NOTE_BLOCK)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("frame sound") + ": " + (snd.isEnabled() ? "&aON" : "&cOFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("plays automatically when frame #" + (frameIndex + 1) + " renders."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(snd.isEnabled())
                .build());

        inventory.setItem(12, new ItemBuilder(Material.MUSIC_DISC_CAT)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("browse sounds gui"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("current") + ": &f" + snd.getSoundKey(),
                        "&7" + SmallCapsUtil.toSmallCaps("60 sounds with unique icons & category filter"),
                        "&7" + SmallCapsUtil.toSmallCaps("right-click any icon to preview live."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open sound picker")
                )
                .glow(true)
                .hideFlags()
                .build());

        inventory.setItem(14, new ItemBuilder(Material.OAK_SIGN)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("type custom sound in chat"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("enter any vanilla or resource-pack sound key."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to type in chat"))
                .build());

        inventory.setItem(16, new ItemBuilder(Material.BELL)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("preview sound"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("sound") + ": &f" + snd.getSoundKey(),
                        "&7" + SmallCapsUtil.toSmallCaps("volume") + ": &f" + snd.getVolume()
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("pitch") + ": &f" + snd.getPitch(),
                        "&7" + SmallCapsUtil.toSmallCaps("channel") + ": &b" + snd.getCategory().name(),
                        "",
                        "&a▸ " + SmallCapsUtil.toSmallCaps("click to listen now")
                )
                .build());

        // Row 3: Volume, Pitch, Pitch Variance, Distance, Category, Delay, Source (slots 19..25)
        inventory.setItem(19, new ItemBuilder(Material.REDSTONE)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("volume") + ": &f" + snd.getVolume())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("range: 0.05 - 10.0"),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.1 &8| &a" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f+0.5",
                        "&c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.1 &8| &c" + SmallCapsUtil.toSmallCaps("shift+right") + ": &f-0.5"
                )
                .build());

        inventory.setItem(20, new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("pitch") + ": &f" + snd.getPitch())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("range: 0.5 - 2.0 (1.0 = normal)"),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.1 &8| &a" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f+0.25",
                        "&c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.1 &8| &c" + SmallCapsUtil.toSmallCaps("shift+right") + ": &f-0.25"
                )
                .build());

        inventory.setItem(21, new ItemBuilder(Material.RABBIT_FOOT)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("random pitch") + ": &f±" + snd.getPitchVariance())
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("adds random pitch spread on each play"),
                        "&7" + SmallCapsUtil.toSmallCaps("so repeating sounds feel natural."),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f+0.05 &8| &c" + SmallCapsUtil.toSmallCaps("right") + ": &f-0.05"
                )
                .glow(snd.getPitchVariance() > 0.0f)
                .build());

        String distText = snd.getDistance() <= 0.0 ? "&aAll World" : ("&f" + (int) snd.getDistance() + "m");
        inventory.setItem(22, new ItemBuilder(Material.SPYGLASS)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("hearing distance") + ": " + distText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("players within range hear this sound."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to open distance picker"))
                .build());

        inventory.setItem(23, new ItemBuilder(iconForCategory(snd.getCategory()))
                .name("&e&l" + SmallCapsUtil.toSmallCaps("sound channel") + ": &f" + snd.getCategory().name())
                .lore("&7" + SmallCapsUtil.toSmallCaps("controls which minecraft volume slider applies."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick channel"))
                .build());

        inventory.setItem(24, new ItemBuilder(Material.CLOCK)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("sound delay") + ": &f" + snd.getDelayTicks() + "t")
                .lore("&7" + SmallCapsUtil.toSmallCaps("delays sound after frame renders (0 = instant)."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick delay"))
                .glow(snd.getDelayTicks() > 0)
                .build());

        inventory.setItem(25, new ItemBuilder(snd.isPlayAtPlayer() ? Material.PLAYER_HEAD : Material.COMPASS)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("audio source") + ": " + (snd.isPlayAtPlayer() ? "&bAt Player" : "&aRegion 3D"))
                .lore(
                        snd.isPlayAtPlayer()
                                ? "&7" + SmallCapsUtil.toSmallCaps("plays directly at each player (no 3d fade).")
                                : "&7" + SmallCapsUtil.toSmallCaps("plays in 3d space from the region center."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle source")
                )
                .glow(snd.isPlayAtPlayer())
                .build());

        // Back button
        inventory.setItem(36, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to frame #" + (frameIndex + 1)))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 36) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            SingleFrameEditGui.open(plugin, viewer, animation, frameIndex);
            return;
        }
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            FrameListGui.open(plugin, viewer, animation, 0);
            return;
        }
        FrameSound snd = frame.getSound();

        switch (slot) {
            case 10 -> {
                snd.setEnabled(!snd.isEnabled());
                saveAndClick();
            }
            case 12 -> {
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                SoundPickerGui.open(plugin, viewer, animation, frameIndex, 0, "ALL");
            }
            case 14 -> {
                viewer.closeInventory();
                plugin.getMessageManager().send(viewer, "chat-input.prompt-text",
                        "%label%", "Sound Key (e.g. minecraft:block.anvil.land)");
                plugin.getChatInputManager().requestInput(viewer, input -> {
                    if (!input.equalsIgnoreCase("clear")) {
                        snd.setSoundKey(input);
                        snd.setEnabled(true);
                        plugin.getAnimationManager().save(animation);
                    }
                    open(plugin, viewer, animation, frameIndex);
                }, () -> open(plugin, viewer, animation, frameIndex));
            }
            case 16 -> snd.playPreview(viewer);
            case 19 -> {
                float delta = event.isShiftClick() ? 0.5f : 0.1f;
                snd.setVolume(snd.getVolume() + (event.isLeftClick() ? delta : -delta));
                saveAndClick();
            }
            case 20 -> {
                float delta = event.isShiftClick() ? 0.25f : 0.1f;
                snd.setPitch(snd.getPitch() + (event.isLeftClick() ? delta : -delta));
                saveAndClick();
            }
            case 21 -> {
                snd.setPitchVariance(snd.getPitchVariance() + (event.isLeftClick() ? 0.05f : -0.05f));
                saveAndClick();
            }
            case 22 -> openDistancePicker(snd);
            case 23 -> openCategoryPicker(snd);
            case 24 -> openDelayPicker(snd);
            case 25 -> {
                snd.setPlayAtPlayer(!snd.isPlayAtPlayer());
                saveAndClick();
            }
            default -> {
            }
        }
    }

    private void openDistancePicker(FrameSound snd) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "All World (0)", Material.ENDER_EYE),
                new NumberPickerGui.Preset(8, "8 Blocks", Material.LEATHER_BOOTS),
                new NumberPickerGui.Preset(16, "16 Blocks", Material.IRON_BOOTS),
                new NumberPickerGui.Preset(24, "24 Blocks", Material.GOLDEN_BOOTS),
                new NumberPickerGui.Preset(32, "32 Blocks", Material.DIAMOND_BOOTS),
                new NumberPickerGui.Preset(48, "48 Blocks", Material.SPYGLASS),
                new NumberPickerGui.Preset(64, "64 Blocks", Material.BEACON)
        );
        NumberPickerGui.open(plugin, viewer, "Hearing Distance", "blocks",
                0, 256, 2, 16, presets,
                () -> (int) Math.round(snd.getDistance()),
                val -> {
                    snd.setDistance(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation, frameIndex));
    }

    private void openCategoryPicker(FrameSound snd) {
        List<OptionPickerGui.OptionEntry> options = List.of(
                catOpt(SoundCategory.BLOCKS, "Blocks (Default)", "Block volume slider.", snd),
                catOpt(SoundCategory.MASTER, "Master", "Master volume slider.", snd),
                catOpt(SoundCategory.AMBIENT, "Ambient", "Ambient / environment slider.", snd),
                catOpt(SoundCategory.PLAYERS, "Players", "Players volume slider.", snd),
                catOpt(SoundCategory.HOSTILE, "Hostile", "Hostile creatures slider.", snd),
                catOpt(SoundCategory.NEUTRAL, "Neutral", "Friendly creatures slider.", snd),
                catOpt(SoundCategory.RECORDS, "Records / Note", "Jukebox & Note Blocks slider.", snd),
                catOpt(SoundCategory.WEATHER, "Weather", "Weather volume slider.", snd),
                catOpt(SoundCategory.VOICE, "Voice / Speech", "Voice volume slider.", snd)
        );
        OptionPickerGui.open(viewer, "Select Sound Channel", options, () -> open(plugin, viewer, animation, frameIndex));
    }

    private OptionPickerGui.OptionEntry catOpt(SoundCategory cat, String title, String desc, FrameSound snd) {
        return new OptionPickerGui.OptionEntry(iconForCategory(cat), title, List.of("&7" + desc),
                snd.getCategory() == cat, () -> {
            snd.setCategory(cat);
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation, frameIndex);
        });
    }

    private void openDelayPicker(FrameSound snd) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Instant (0t)", Material.LIME_DYE),
                new NumberPickerGui.Preset(2, "2 Ticks", Material.FEATHER),
                new NumberPickerGui.Preset(5, "5 Ticks (0.25s)", Material.CLOCK),
                new NumberPickerGui.Preset(10, "10 Ticks (0.5s)", Material.CLOCK),
                new NumberPickerGui.Preset(20, "20 Ticks (1s)", Material.BELL),
                new NumberPickerGui.Preset(40, "40 Ticks (2s)", Material.OBSIDIAN)
        );
        NumberPickerGui.open(plugin, viewer, "Sound Delay Offset", "ticks",
                0, 200, 1, 5, presets,
                snd::getDelayTicks,
                val -> {
                    snd.setDelayTicks(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation, frameIndex));
    }

    private Material iconForCategory(SoundCategory cat) {
        return switch (cat) {
            case MASTER -> Material.NETHER_STAR;
            case BLOCKS -> Material.GRASS_BLOCK;
            case AMBIENT -> Material.SCULK_SENSOR;
            case PLAYERS -> Material.PLAYER_HEAD;
            case HOSTILE -> Material.ZOMBIE_HEAD;
            case NEUTRAL -> Material.WHITE_WOOL;
            case RECORDS -> Material.JUKEBOX;
            case WEATHER -> Material.LIGHTNING_ROD;
            case VOICE -> Material.GOAT_HORN;
            default -> Material.NOTE_BLOCK;
        };
    }

    private void saveAndClick() {
        plugin.getAnimationManager().save(animation);
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        render();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
