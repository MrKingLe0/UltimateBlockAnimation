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
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Paginated, category-filterable visual Sound Picker GUI with 60 distinct Minecraft sounds,
 * each paired with a unique intuitive icon. Left-Click selects; Right-Click previews live.
 */
public final class SoundPickerGui implements MenuHolder {

    public record SoundEntry(String key, String label, String category, Material icon) {
    }

    public static final List<SoundEntry> CATALOG = List.of(
            // Doors, Gates & Containers (10)
            new SoundEntry("minecraft:block.iron_door.open", "Iron Door Open", "Doors & Gates", Material.IRON_DOOR),
            new SoundEntry("minecraft:block.wooden_door.open", "Wooden Door Open", "Doors & Gates", Material.OAK_DOOR),
            new SoundEntry("minecraft:block.copper_door.open", "Copper Door Open", "Doors & Gates", Material.COPPER_DOOR),
            new SoundEntry("minecraft:block.bamboo_wood_door.open", "Bamboo Door Open", "Doors & Gates", Material.BAMBOO_DOOR),
            new SoundEntry("minecraft:block.iron_trapdoor.open", "Iron Trapdoor", "Doors & Gates", Material.IRON_TRAPDOOR),
            new SoundEntry("minecraft:block.fence_gate.open", "Fence Gate Open", "Doors & Gates", Material.OAK_FENCE_GATE),
            new SoundEntry("minecraft:block.chest.open", "Chest Open", "Doors & Gates", Material.CHEST),
            new SoundEntry("minecraft:block.ender_chest.open", "Ender Chest Open", "Doors & Gates", Material.ENDER_CHEST),
            new SoundEntry("minecraft:block.barrel.open", "Barrel Open", "Doors & Gates", Material.BARREL),
            new SoundEntry("minecraft:block.shulker_box.open", "Shulker Box Open", "Doors & Gates", Material.SHULKER_BOX),

            // Redstone & Mechanisms (10)
            new SoundEntry("minecraft:block.piston.extend", "Piston Extend", "Mechanisms", Material.PISTON),
            new SoundEntry("minecraft:block.piston.contract", "Piston Contract", "Mechanisms", Material.STICKY_PISTON),
            new SoundEntry("minecraft:block.lever.click", "Lever Click", "Mechanisms", Material.LEVER),
            new SoundEntry("minecraft:block.stone_button.click_on", "Stone Button Click", "Mechanisms", Material.STONE_BUTTON),
            new SoundEntry("minecraft:block.dispenser.launch", "Dispenser Launch", "Mechanisms", Material.DISPENSER),
            new SoundEntry("minecraft:block.tripwire.click_on", "Tripwire Click", "Mechanisms", Material.TRIPWIRE_HOOK),
            new SoundEntry("minecraft:block.comparator.click", "Comparator Click", "Mechanisms", Material.COMPARATOR),
            new SoundEntry("minecraft:block.anvil.land", "Anvil Heavy Land", "Mechanisms", Material.ANVIL),
            new SoundEntry("minecraft:block.grindstone.use", "Grindstone Scrape", "Mechanisms", Material.GRINDSTONE),
            new SoundEntry("minecraft:block.chain.place", "Metal Chain Clank", "Mechanisms", Material.IRON_CHAIN),

            // Bells, Chimes & Musical Notes (10)
            new SoundEntry("minecraft:block.bell.use", "Village Bell Ring", "Bells & Notes", Material.BELL),
            new SoundEntry("minecraft:block.amethyst_block.chime", "Amethyst Chime", "Bells & Notes", Material.AMETHYST_SHARD),
            new SoundEntry("minecraft:block.note_block.pling", "Note Block Pling", "Bells & Notes", Material.NOTE_BLOCK),
            new SoundEntry("minecraft:block.note_block.harp", "Note Block Harp", "Bells & Notes", Material.JUKEBOX),
            new SoundEntry("minecraft:block.note_block.chime", "Note Block Chime", "Bells & Notes", Material.GOLD_INGOT),
            new SoundEntry("minecraft:block.note_block.bell", "Note Block Bell", "Bells & Notes", Material.GLOWSTONE_DUST),
            new SoundEntry("minecraft:block.note_block.bit", "Note Block Retro Bit", "Bells & Notes", Material.DIAMOND),
            new SoundEntry("minecraft:entity.experience_orb.pickup", "XP Orb Ping", "Bells & Notes", Material.EXPERIENCE_BOTTLE),
            new SoundEntry("minecraft:entity.player.levelup", "Level Up Fanfare", "Bells & Notes", Material.EMERALD),
            new SoundEntry("minecraft:event.raid.horn", "Raid War Horn", "Bells & Notes", Material.GOAT_HORN),

            // Magic, Portals & Beacons (10)
            new SoundEntry("minecraft:entity.enderman.teleport", "Enderman Teleport", "Magic & Portals", Material.ENDER_PEARL),
            new SoundEntry("minecraft:block.end_portal.spawn", "End Portal Spawn", "Magic & Portals", Material.END_PORTAL_FRAME),
            new SoundEntry("minecraft:block.portal.travel", "Nether Portal Whoosh", "Magic & Portals", Material.OBSIDIAN),
            new SoundEntry("minecraft:block.beacon.activate", "Beacon Activate", "Magic & Portals", Material.BEACON),
            new SoundEntry("minecraft:block.enchantment_table.use", "Enchantment Sparkle", "Magic & Portals", Material.ENCHANTING_TABLE),
            new SoundEntry("minecraft:item.totem.use", "Totem Revival", "Magic & Portals", Material.TOTEM_OF_UNDYING),
            new SoundEntry("minecraft:block.conduit.activate", "Conduit Pulse", "Magic & Portals", Material.CONDUIT),
            new SoundEntry("minecraft:block.brewing_stand.brew", "Potion Brew Bubble", "Magic & Portals", Material.BREWING_STAND),
            new SoundEntry("minecraft:block.respawn_anchor.charge", "Anchor Charge", "Magic & Portals", Material.RESPAWN_ANCHOR),
            new SoundEntry("minecraft:ui.toast.challenge_complete", "Challenge Fanfare", "Magic & Portals", Material.NETHER_STAR),

            // Elements & Action (10)
            new SoundEntry("minecraft:entity.generic.explode", "TNT Explosion", "Elements & Action", Material.TNT),
            new SoundEntry("minecraft:entity.firework_rocket.launch", "Firework Launch", "Elements & Action", Material.FIREWORK_ROCKET),
            new SoundEntry("minecraft:entity.lightning_bolt.thunder", "Lightning Thunder", "Elements & Action", Material.LIGHTNING_ROD),
            new SoundEntry("minecraft:entity.breeze.wind_burst", "Wind Charge Burst", "Elements & Action", Material.WIND_CHARGE),
            new SoundEntry("minecraft:item.flintandsteel.use", "Fire Ignite Spark", "Elements & Action", Material.FLINT_AND_STEEL),
            new SoundEntry("minecraft:entity.generic.splash", "Water Splash", "Elements & Action", Material.WATER_BUCKET),
            new SoundEntry("minecraft:block.lava.pop", "Lava Bubble Pop", "Elements & Action", Material.LAVA_BUCKET),
            new SoundEntry("minecraft:block.glass.break", "Glass Shatter", "Elements & Action", Material.GLASS),
            new SoundEntry("minecraft:block.sculk_shrieker.shriek", "Sculk Deep Shriek", "Elements & Action", Material.SCULK_SHRIEKER),
            new SoundEntry("minecraft:block.pointed_dripstone.drip_water", "Cave Water Drip", "Elements & Action", Material.POINTED_DRIPSTONE),

            // Mobs & Creatures (10)
            new SoundEntry("minecraft:entity.ender_dragon.growl", "Dragon Growl", "Mobs & Creatures", Material.DRAGON_HEAD),
            new SoundEntry("minecraft:entity.wither.spawn", "Wither Boss Spawn", "Mobs & Creatures", Material.WITHER_SKELETON_SKULL),
            new SoundEntry("minecraft:entity.iron_golem.step", "Iron Golem Heavy Step", "Mobs & Creatures", Material.IRON_BLOCK),
            new SoundEntry("minecraft:entity.skeleton.ambient", "Skeleton Rattle", "Mobs & Creatures", Material.BONE),
            new SoundEntry("minecraft:entity.zombie.ambient", "Zombie Groan", "Mobs & Creatures", Material.ROTTEN_FLESH),
            new SoundEntry("minecraft:entity.creeper.primed", "Creeper Fuse Hiss", "Mobs & Creatures", Material.GUNPOWDER),
            new SoundEntry("minecraft:entity.blaze.shoot", "Blaze Fireball", "Mobs & Creatures", Material.BLAZE_ROD),
            new SoundEntry("minecraft:entity.ghast.scream", "Ghast Scream", "Mobs & Creatures", Material.GHAST_TEAR),
            new SoundEntry("minecraft:entity.warden.heartbeat", "Warden Heartbeat", "Mobs & Creatures", Material.WARDEN_SPAWN_EGG),
            new SoundEntry("minecraft:entity.villager.yes", "Villager Agree", "Mobs & Creatures", Material.VILLAGER_SPAWN_EGG)
    );

    private static final List<String> CATEGORIES = List.of(
            "ALL", "Doors & Gates", "Mechanisms", "Bells & Notes",
            "Magic & Portals", "Elements & Action", "Mobs & Creatures"
    );

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int PAGE_SIZE = GRID_SLOTS.length;

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final int frameIndex;
    private final String categoryFilter;
    private final List<SoundEntry> filteredEntries;
    private final int page;
    private final Inventory inventory;

    public SoundPickerGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation,
                          int frameIndex, int page, String categoryFilter) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.frameIndex = frameIndex;
        this.categoryFilter = (categoryFilter == null || categoryFilter.isBlank()) ? "ALL" : categoryFilter;
        this.filteredEntries = filterCatalog(this.categoryFilter);
        int totalPages = Math.max(1, (int) Math.ceil(filteredEntries.size() / (double) PAGE_SIZE));
        this.page = Math.max(0, Math.min(page, totalPages - 1));
        String titleCat = "ALL".equalsIgnoreCase(this.categoryFilter) ? "sound picker" : this.categoryFilter;
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps(titleCat)
                        + " &8(" + (this.page + 1) + "/" + totalPages + ")"));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, int frameIndex, int page) {
        open(plugin, player, animation, frameIndex, page, "ALL");
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation,
                            int frameIndex, int page, String categoryFilter) {
        if (frameIndex < 0 || frameIndex >= animation.getFrameCount()) {
            FrameListGui.open(plugin, player, animation, 0);
            return;
        }
        SoundPickerGui gui = new SoundPickerGui(plugin, player, animation, frameIndex, page, categoryFilter);
        player.openInventory(gui.getInventory());
    }

    private List<SoundEntry> filterCatalog(String cat) {
        if ("ALL".equalsIgnoreCase(cat)) {
            return CATALOG;
        }
        List<SoundEntry> list = new ArrayList<>();
        for (SoundEntry entry : CATALOG) {
            if (entry.category().equalsIgnoreCase(cat)) {
                list.add(entry);
            }
        }
        return list;
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.CYAN_STAINED_GLASS_PANE);

        inventory.setItem(4, new ItemBuilder(Material.NOTE_BLOCK)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("sound library") + " &7(" + filteredEntries.size() + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("category") + ": &b" + categoryFilter,
                        "&7" + SmallCapsUtil.toSmallCaps("left-click: select | right-click: preview")
                )
                .glow(true)
                .build());

        AnimationFrame frame = animation.getFrame(frameIndex);
        String activeKey = (frame != null && frame.getSound() != null) ? frame.getSound().getSoundKey() : "";

        int start = page * PAGE_SIZE;
        for (int slotIdx = 0; slotIdx < PAGE_SIZE; slotIdx++) {
            int i = start + slotIdx;
            int guiSlot = GRID_SLOTS[slotIdx];
            if (i >= filteredEntries.size()) {
                inventory.setItem(guiSlot, GuiStyle.emptySlotPane(" "));
                continue;
            }
            SoundEntry entry = filteredEntries.get(i);
            boolean selected = entry.key().equalsIgnoreCase(activeKey);
            inventory.setItem(guiSlot, new ItemBuilder(entry.icon())
                    .name((selected ? "&a&l" : "&f&l") + entry.label())
                    .lore(
                            "&7" + SmallCapsUtil.toSmallCaps("category") + ": &b" + entry.category(),
                            "&8" + entry.key(),
                            "",
                            selected
                                    ? "&a✔ " + SmallCapsUtil.toSmallCaps("currently selected")
                                    : "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("select sound"),
                            "&e" + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("preview sound")
                    )
                    .glow(selected)
                    .hideFlags()
                    .build());
        }

        int totalPages = Math.max(1, (int) Math.ceil(filteredEntries.size() / (double) PAGE_SIZE));

        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to frame sound"))
                .build());

        if (page > 0) {
            inventory.setItem(47, new ItemBuilder(Material.SPECTRAL_ARROW)
                    .name("&e« " + SmallCapsUtil.toSmallCaps("previous page"))
                    .build());
        }

        inventory.setItem(48, new ItemBuilder(Material.HOPPER)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("filter category") + ": &f" + categoryFilter)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("browse by doors, mechanisms, bells,"),
                        "&7" + SmallCapsUtil.toSmallCaps("magic, elements, or mobs."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose category")
                )
                .glow(!"ALL".equalsIgnoreCase(categoryFilter))
                .build());

        inventory.setItem(50, new ItemBuilder(Material.OAK_SIGN)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("type custom sound in chat"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("use any vanilla or resource-pack key"),
                        "&8e.g. minecraft:block.anvil.land"
                )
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
        if (slot < 0 || slot >= 54) {
            return;
        }

        AnimationFrame frame = animation.getFrame(frameIndex);
        if (frame == null) {
            FrameListGui.open(plugin, viewer, animation, 0);
            return;
        }
        FrameSound snd = frame.getSound();

        if (slot == 45) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            FrameSoundGui.open(plugin, viewer, animation, frameIndex);
            return;
        }
        if (slot == 47 && page > 0) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.1f);
            open(plugin, viewer, animation, frameIndex, page - 1, categoryFilter);
            return;
        }
        if (slot == 48) {
            openCategoryFilterPicker();
            return;
        }
        if (slot == 50) {
            viewer.closeInventory();
            plugin.getMessageManager().send(viewer, "chat-input.prompt-text",
                    "%label%", "Sound Key (e.g. minecraft:block.anvil.land)");
            plugin.getChatInputManager().requestInput(viewer, input -> {
                if (!input.equalsIgnoreCase("clear")) {
                    snd.setSoundKey(input);
                    snd.setEnabled(true);
                    plugin.getAnimationManager().save(animation);
                }
                FrameSoundGui.open(plugin, viewer, animation, frameIndex);
            }, () -> open(plugin, viewer, animation, frameIndex, page, categoryFilter));
            return;
        }
        if (slot == 51) {
            int totalPages = Math.max(1, (int) Math.ceil(filteredEntries.size() / (double) PAGE_SIZE));
            if (page + 1 < totalPages) {
                viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.1f);
                open(plugin, viewer, animation, frameIndex, page + 1, categoryFilter);
            }
            return;
        }

        for (int slotIdx = 0; slotIdx < GRID_SLOTS.length; slotIdx++) {
            if (GRID_SLOTS[slotIdx] == slot) {
                int idx = page * PAGE_SIZE + slotIdx;
                if (idx >= filteredEntries.size()) {
                    return;
                }
                SoundEntry entry = filteredEntries.get(idx);
                if (event.isRightClick()) {
                    viewer.playSound(viewer.getLocation(), entry.key(), snd.getCategory(),
                            snd.getVolume(), snd.getPitch());
                    return;
                }
                snd.setSoundKey(entry.key());
                snd.setEnabled(true);
                plugin.getAnimationManager().save(animation);
                snd.playPreview(viewer);
                FrameSoundGui.open(plugin, viewer, animation, frameIndex);
                return;
            }
        }
    }

    private void openCategoryFilterPicker() {
        List<OptionPickerGui.OptionEntry> options = List.of(
                catFilterOpt("ALL", "All Sounds (60)", Material.NETHER_STAR),
                catFilterOpt("Doors & Gates", "Doors & Gates (10)", Material.IRON_DOOR),
                catFilterOpt("Mechanisms", "Mechanisms (10)", Material.PISTON),
                catFilterOpt("Bells & Notes", "Bells & Notes (10)", Material.BELL),
                catFilterOpt("Magic & Portals", "Magic & Portals (10)", Material.ENDER_PEARL),
                catFilterOpt("Elements & Action", "Elements & Action (10)", Material.TNT),
                catFilterOpt("Mobs & Creatures", "Mobs & Creatures (10)", Material.DRAGON_HEAD)
        );
        OptionPickerGui.open(viewer, "Filter Sound Category", options,
                () -> open(plugin, viewer, animation, frameIndex, page, categoryFilter));
    }

    private OptionPickerGui.OptionEntry catFilterOpt(String cat, String title, Material icon) {
        return new OptionPickerGui.OptionEntry(icon, title,
                List.of("&7Show sounds in &f" + cat + "&7."),
                categoryFilter.equalsIgnoreCase(cat),
                () -> open(plugin, viewer, animation, frameIndex, 0, cat));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
