package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.model.PlayCondition;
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
 * Play Conditions hub GUI (18 conditions) opening dedicated visual picker sub-GUIs
 * for Time, Weather, Moon Phase, Distance, Min Players, GameMode, XP Level, Potion Effect,
 * Health Bar, and Hunger Bar.
 */
public final class ConditionsGui implements MenuHolder {

    private static final String[] MOON_NAMES = {
            "Full Moon (0)", "Waning Gibbous (1)", "Third Quarter (2)", "Waning Crescent (3)",
            "New Moon (4)", "Waxing Crescent (5)", "First Quarter (6)", "Waxing Gibbous (7)"
    };

    private static final Material[] MOON_ICONS = {
            Material.SNOW_BLOCK, Material.QUARTZ_BLOCK, Material.SMOOTH_QUARTZ_SLAB, Material.LIGHT_GRAY_CONCRETE,
            Material.BLACK_CONCRETE, Material.GRAY_CONCRETE, Material.WHITE_CONCRETE, Material.BONE_BLOCK
    };

    private record PotionPreset(String key, String label, Material icon) {
    }

    private static final List<PotionPreset> POTION_PRESETS = List.of(
            new PotionPreset("speed", "Speed", Material.SUGAR),
            new PotionPreset("night_vision", "Night Vision", Material.GOLDEN_CARROT),
            new PotionPreset("invisibility", "Invisibility", Material.GLASS),
            new PotionPreset("strength", "Strength", Material.BLAZE_POWDER),
            new PotionPreset("regeneration", "Regeneration", Material.GHAST_TEAR),
            new PotionPreset("fire_resistance", "Fire Resistance", Material.MAGMA_CREAM),
            new PotionPreset("haste", "Haste", Material.GOLDEN_PICKAXE),
            new PotionPreset("jump_boost", "Jump Boost", Material.RABBIT_FOOT),
            new PotionPreset("water_breathing", "Water Breathing", Material.PUFFERFISH),
            new PotionPreset("glowing", "Glowing", Material.SPECTRAL_ARROW),
            new PotionPreset("poison", "Poison", Material.SPIDER_EYE),
            new PotionPreset("hero_of_the_village", "Hero of the Village", Material.EMERALD)
    );

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Inventory inventory;

    public ConditionsGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("play conditions") + ": &f" + animation.getName()));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation) {
        ConditionsGui gui = new ConditionsGui(plugin, player, animation);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.LIME_STAINED_GLASS_PANE);

        PlayCondition cond = animation.getPlayCondition();

        // Row 2: World & Environment (10, 12, 14, 16)
        inventory.setItem(10, new ItemBuilder(iconForTime(cond.getTimeCondition()))
                .name("&9&l" + SmallCapsUtil.toSmallCaps("time of day") + ": &f" + cond.getTimeCondition().getDisplayName())
                .lore("&7" + SmallCapsUtil.toSmallCaps("any, day, night, sunset, or midnight."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to open time picker"))
                .glow(cond.getTimeCondition() != PlayCondition.TimeCondition.ANY)
                .build());

        inventory.setItem(12, new ItemBuilder(iconForWeather(cond.getWeatherCondition()))
                .name("&b&l" + SmallCapsUtil.toSmallCaps("weather") + ": &f" + cond.getWeatherCondition().getDisplayName())
                .lore("&7" + SmallCapsUtil.toSmallCaps("any, clear, rain, or thunderstorm."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to open weather picker"))
                .glow(cond.getWeatherCondition() != PlayCondition.WeatherCondition.ANY)
                .build());

        String moonText = cond.getMoonPhase() < 0 ? "&7Any Phase" : "&e" + MOON_NAMES[cond.getMoonPhase()];
        Material moonIcon = cond.getMoonPhase() < 0 ? Material.END_STONE : MOON_ICONS[cond.getMoonPhase()];
        inventory.setItem(14, new ItemBuilder(moonIcon)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("moon phase") + ": " + moonText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("pick any of the 8 moon phases."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to open moon picker"))
                .glow(cond.getMoonPhase() >= 0)
                .build());

        inventory.setItem(16, new ItemBuilder(cond.isRequireRedstone() ? Material.REDSTONE_BLOCK : Material.REDSTONE)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("redstone powered") + ": " + (cond.isRequireRedstone() ? "&aON" : "&7OFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("requires redstone power touching the region."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(cond.isRequireRedstone())
                .build());

        // Row 3: Player Proximity, Gear & Identity (19..25)
        String distText = cond.getPlayerDistance() <= 0.0 ? "&7Any" : "&a" + (int) cond.getPlayerDistance() + "m";
        inventory.setItem(19, new ItemBuilder(Material.SPYGLASS)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("player distance") + ": " + distText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("requires a player within this range."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to open distance picker"))
                .glow(cond.getPlayerDistance() > 0.0)
                .build());

        String minPText = cond.getMinPlayers() <= 0 ? "&7Any (1+)" : "&a" + cond.getMinPlayers() + "+";
        inventory.setItem(20, new ItemBuilder(Material.PLAYER_HEAD)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("min players") + ": " + minPText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("minimum qualifying players nearby."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick count"))
                .glow(cond.getMinPlayers() > 0)
                .build());

        String permText = cond.getRequiredPermission().isEmpty() ? "&7None" : "&a" + cond.getRequiredPermission();
        inventory.setItem(21, new ItemBuilder(Material.NAME_TAG)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("permission") + ": " + permText)
                .lore(
                        "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("type in chat"),
                        "&c" + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("clear")
                )
                .glow(!cond.getRequiredPermission().isEmpty())
                .build());

        int activeItemRules = cond.getActiveItemRuleCount();
        inventory.setItem(22, new ItemBuilder(Material.DIAMOND_CHESTPLATE)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("item & equipment slots") + ": "
                        + (activeItemRules > 0 ? "&a" + activeItemRules + " Active" : "&7None"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("main hand, off-hand, armor, hotbar,"),
                        "&7" + SmallCapsUtil.toSmallCaps("inventory, & held/worn (multi-slot)."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to configure all 6 slot checkers")
                )
                .glow(activeItemRules > 0)
                .hideFlags()
                .build());

        PlayCondition.ItemSlotRule invRule = cond.getInventoryRule();
        Material invIcon = Material.CHEST;
        if (!invRule.isEmpty()) {
            Material first = PlayCondition.ItemSlotRule.parseMaterial(invRule.getMaterials().get(0));
            if (first != null && !first.isAir()) invIcon = first;
        }
        String invText = invRule.isEmpty() ? "&7None" : "&a" + invRule.size() + " item" + (invRule.size() == 1 ? "" : "s");
        inventory.setItem(23, new ItemBuilder(invIcon)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("inventory items") + ": " + invText)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("quick multi-slot inventory checker."),
                        "&7" + SmallCapsUtil.toSmallCaps("items") + ": &f" + invRule.summarize(3),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("left-click: open 21-slot picker"),
                        "&c▸ " + SmallCapsUtil.toSmallCaps("right-click: clear")
                )
                .glow(!invRule.isEmpty())
                .hideFlags()
                .build());

        String gmText = cond.getRequiredGameMode().isEmpty() ? "&7Any" : "&a" + cond.getRequiredGameMode();
        inventory.setItem(24, new ItemBuilder(Material.COMMAND_BLOCK)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("gamemode") + ": " + gmText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("survival, creative, adventure, or spectator."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to choose gamemode"))
                .glow(!cond.getRequiredGameMode().isEmpty())
                .build());

        String xpText = cond.getMinXpLevel() <= 0 ? "&7Any" : "&aLvl " + cond.getMinXpLevel() + "+";
        inventory.setItem(25, new ItemBuilder(Material.EXPERIENCE_BOTTLE)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("min xp level") + ": " + xpText)
                .lore("&7" + SmallCapsUtil.toSmallCaps("requires player xp level >= value."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to pick level"))
                .glow(cond.getMinXpLevel() > 0)
                .build());

        // Row 4: Player Effects, Stat Bars & Actions (28..34)
        String potText = cond.getRequiredPotionEffect().isEmpty() ? "&7None" : "&a" + cond.getRequiredPotionEffect().toUpperCase();
        inventory.setItem(28, new ItemBuilder(Material.POTION)
                .name("&d&l" + SmallCapsUtil.toSmallCaps("potion effect") + ": " + potText)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("player must have this active effect."),
                        "&a" + SmallCapsUtil.toSmallCaps("left") + ": &f" + SmallCapsUtil.toSmallCaps("open effect picker gui"),
                        "&e" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f" + SmallCapsUtil.toSmallCaps("type any effect in chat"),
                        "&c" + SmallCapsUtil.toSmallCaps("right") + ": &f" + SmallCapsUtil.toSmallCaps("clear")
                )
                .glow(!cond.getRequiredPotionEffect().isEmpty())
                .hideFlags()
                .build());

        inventory.setItem(29, new ItemBuilder(Material.GLISTERING_MELON_SLICE)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("health bar") + ": &f" + cond.describeHealth())
                .lore("&7" + SmallCapsUtil.toSmallCaps("check player hp (>=, <=, or full health)."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to configure health"))
                .glow(cond.getHealthMode() != PlayCondition.StatComparison.ANY)
                .build());

        inventory.setItem(30, new ItemBuilder(Material.COOKED_BEEF)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("hunger bar") + ": &f" + cond.describeHunger())
                .lore("&7" + SmallCapsUtil.toSmallCaps("check player food level (0-20)."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to configure hunger"))
                .glow(cond.getHungerMode() != PlayCondition.StatComparison.ANY)
                .build());

        inventory.setItem(31, new ItemBuilder(cond.isRequireSneaking() ? Material.LEATHER_BOOTS : Material.CHAINMAIL_BOOTS)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("sneaking") + ": " + (cond.isRequireSneaking() ? "&aON" : "&7OFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("nearby player must be sneaking."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(cond.isRequireSneaking())
                .hideFlags()
                .build());

        inventory.setItem(32, new ItemBuilder(cond.isRequireLooking() ? Material.ENDER_EYE : Material.ENDER_PEARL)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("looking at region") + ": " + (cond.isRequireLooking() ? "&aON" : "&7OFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("player must look toward the region."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(cond.isRequireLooking())
                .build());

        inventory.setItem(33, new ItemBuilder(cond.isRequireSprinting() ? Material.FEATHER : Material.SUGAR)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("sprinting") + ": " + (cond.isRequireSprinting() ? "&aON" : "&7OFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("nearby player must be sprinting."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(cond.isRequireSprinting())
                .build());

        inventory.setItem(34, new ItemBuilder(cond.isInvert() ? Material.REDSTONE_TORCH : Material.LEVER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("invert logic") + ": " + (cond.isInvert() ? "&aON (NOT)" : "&7OFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps("flips the final condition result."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(cond.isInvert())
                .build());

        // Bottom Row
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("back to animation gui"))
                .build());

        inventory.setItem(49, new ItemBuilder(Material.PAPER)
                .name("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("active conditions") + ": &f" + cond.getActiveConditionCount())
                .lore("&7" + SmallCapsUtil.toSmallCaps("all enabled conditions must match"), "&7" + SmallCapsUtil.toSmallCaps("for the animation to play."))
                .build());

        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("clear all conditions"))
                .lore("&4" + SmallCapsUtil.toSmallCaps("shift + click to reset all 18 conditions"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 45) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            AnimationEditGui.open(plugin, viewer, animation);
            return;
        }
        if (!viewer.hasPermission("uba.edit") && !viewer.hasPermission("uba.admin")) {
            plugin.getMessageManager().send(viewer, "general.no-permission");
            return;
        }

        PlayCondition cond = animation.getPlayCondition();

        switch (slot) {
            case 10 -> openTimePicker(cond);
            case 12 -> openWeatherPicker(cond);
            case 14 -> openMoonPicker(cond);
            case 16 -> {
                cond.setRequireRedstone(!cond.isRequireRedstone());
                saveAndClick();
            }
            case 19 -> openDistancePicker(cond);
            case 20 -> openMinPlayersPicker(cond);
            case 21 -> handlePermissionClick(event, cond);
            case 22 -> ItemConditionsGui.open(plugin, viewer, animation);
            case 23 -> handleInventoryRuleClick(event, cond);
            case 24 -> openGameModePicker(cond);
            case 25 -> openXpLevelPicker(cond);
            case 28 -> handlePotionClick(event, cond);
            case 29 -> openHealthGui(cond);
            case 30 -> openHungerGui(cond);
            case 31 -> {
                cond.setRequireSneaking(!cond.isRequireSneaking());
                saveAndClick();
            }
            case 32 -> {
                cond.setRequireLooking(!cond.isRequireLooking());
                saveAndClick();
            }
            case 33 -> {
                cond.setRequireSprinting(!cond.isRequireSprinting());
                saveAndClick();
            }
            case 34 -> {
                cond.setInvert(!cond.isInvert());
                saveAndClick();
            }
            case 53 -> {
                if (!event.isShiftClick()) return;
                cond.clearAll();
                saveAndClick();
            }
            default -> {
            }
        }
    }

    private void handlePermissionClick(InventoryClickEvent event, PlayCondition cond) {
        if (event.isRightClick()) {
            cond.setRequiredPermission("");
            saveAndClick();
            return;
        }
        viewer.closeInventory();
        plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "Required Permission");
        plugin.getChatInputManager().requestInput(viewer, input -> {
            cond.setRequiredPermission(input.equalsIgnoreCase("clear") ? "" : input);
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation);
        }, () -> open(plugin, viewer, animation));
    }

    private void handleInventoryRuleClick(InventoryClickEvent event, PlayCondition cond) {
        PlayCondition.ItemSlotRule rule = cond.getInventoryRule();
        if (event.isRightClick()) {
            rule.clear();
            saveAndClick();
            return;
        }
        ItemPickerGui.open(plugin, viewer, "Inventory Items",
                rule::getMaterials,
                list -> {
                    rule.setMaterials(list);
                    plugin.getAnimationManager().save(animation);
                },
                true,
                rule::isMatchAll,
                all -> {
                    rule.setMatchAll(all);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void handlePotionClick(InventoryClickEvent event, PlayCondition cond) {
        if (event.isRightClick()) {
            cond.setRequiredPotionEffect("");
            saveAndClick();
            return;
        }
        if (event.isShiftClick()) {
            viewer.closeInventory();
            plugin.getMessageManager().send(viewer, "chat-input.prompt-text",
                    "%label%", "Potion Effect (e.g. speed, night_vision, invisibility)");
            plugin.getChatInputManager().requestInput(viewer, input -> {
                if (input.equalsIgnoreCase("clear") || input.equalsIgnoreCase("none")) {
                    cond.setRequiredPotionEffect("");
                    plugin.getAnimationManager().save(animation);
                } else if (PlayCondition.resolvePotionEffect(input) == null) {
                    plugin.getMessageManager().sendRaw(viewer, "&cUnknown potion effect: &e" + input);
                } else {
                    cond.setRequiredPotionEffect(input);
                    plugin.getAnimationManager().save(animation);
                }
                open(plugin, viewer, animation);
            }, () -> open(plugin, viewer, animation));
            return;
        }

        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        options.add(new OptionPickerGui.OptionEntry(
                Material.BARRIER, "None (Disabled)",
                List.of("&7Do not require any potion effect."),
                cond.getRequiredPotionEffect().isEmpty(),
                () -> {
                    cond.setRequiredPotionEffect("");
                    plugin.getAnimationManager().save(animation);
                    open(plugin, viewer, animation);
                }
        ));
        for (PotionPreset p : POTION_PRESETS) {
            options.add(new OptionPickerGui.OptionEntry(
                    p.icon(), p.label(),
                    List.of("&7Requires active &f" + p.label() + " &7effect.", "&8Key: " + p.key()),
                    cond.getRequiredPotionEffect().equalsIgnoreCase(p.key()),
                    () -> {
                        cond.setRequiredPotionEffect(p.key());
                        plugin.getAnimationManager().save(animation);
                        open(plugin, viewer, animation);
                    }
            ));
        }
        OptionPickerGui.open(viewer, "Select Potion Effect", options, () -> open(plugin, viewer, animation));
    }

    private void openHealthGui(PlayCondition cond) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(4, "4 HP (2 Hearts)", Material.RED_DYE),
                new NumberPickerGui.Preset(6, "6 HP (3 Hearts)", Material.RED_DYE),
                new NumberPickerGui.Preset(10, "10 HP (5 Hearts)", Material.GLISTERING_MELON_SLICE),
                new NumberPickerGui.Preset(16, "16 HP (8 Hearts)", Material.APPLE),
                new NumberPickerGui.Preset(20, "20 HP (10 Hearts)", Material.GOLDEN_APPLE),
                new NumberPickerGui.Preset(40, "40 HP (20 Hearts)", Material.ENCHANTED_GOLDEN_APPLE)
        );
        StatConditionGui.open(plugin, viewer, "Health Bar Condition", "HP",
                Material.GLISTERING_MELON_SLICE, 1, 100, presets,
                cond::getHealthMode,
                mode -> {
                    cond.setHealthMode(mode);
                    plugin.getAnimationManager().save(animation);
                },
                () -> (int) Math.round(cond.getHealthValue()),
                val -> {
                    cond.setHealthValue(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openHungerGui(PlayCondition cond) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(4, "4/20 (Starving)", Material.ROTTEN_FLESH),
                new NumberPickerGui.Preset(6, "6/20 (No Sprint)", Material.BREAD),
                new NumberPickerGui.Preset(10, "10/20 (Half)", Material.COOKED_CHICKEN),
                new NumberPickerGui.Preset(14, "14/20", Material.COOKED_PORKCHOP),
                new NumberPickerGui.Preset(18, "18/20 (Regen)", Material.COOKED_BEEF),
                new NumberPickerGui.Preset(20, "20/20 (Full)", Material.GOLDEN_CARROT)
        );
        StatConditionGui.open(plugin, viewer, "Hunger Bar Condition", "food",
                Material.COOKED_BEEF, 0, 20, presets,
                cond::getHungerMode,
                mode -> {
                    cond.setHungerMode(mode);
                    plugin.getAnimationManager().save(animation);
                },
                cond::getHungerValue,
                val -> {
                    cond.setHungerValue(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openGameModePicker(PlayCondition cond) {
        List<OptionPickerGui.OptionEntry> options = List.of(
                gmOption(Material.BARRIER, "Any GameMode", "", cond),
                gmOption(Material.IRON_SWORD, "Survival", "SURVIVAL", cond),
                gmOption(Material.GRASS_BLOCK, "Creative", "CREATIVE", cond),
                gmOption(Material.MAP, "Adventure", "ADVENTURE", cond),
                gmOption(Material.ENDER_EYE, "Spectator", "SPECTATOR", cond)
        );
        OptionPickerGui.open(viewer, "Select GameMode", options, () -> open(plugin, viewer, animation));
    }

    private OptionPickerGui.OptionEntry gmOption(Material icon, String label, String value, PlayCondition cond) {
        boolean sel = value.isEmpty() ? cond.getRequiredGameMode().isEmpty() : cond.getRequiredGameMode().equalsIgnoreCase(value);
        return new OptionPickerGui.OptionEntry(icon, label,
                List.of(value.isEmpty() ? "&7Allow players in any gamemode." : "&7Requires player to be in " + label + " mode."),
                sel, () -> {
            cond.setRequiredGameMode(value);
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation);
        });
    }

    private void openXpLevelPicker(PlayCondition cond) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Disabled (Any)", Material.BARRIER),
                new NumberPickerGui.Preset(5, "Level 5+", Material.EXPERIENCE_BOTTLE),
                new NumberPickerGui.Preset(10, "Level 10+", Material.EXPERIENCE_BOTTLE),
                new NumberPickerGui.Preset(20, "Level 20+", Material.EXPERIENCE_BOTTLE),
                new NumberPickerGui.Preset(30, "Level 30+", Material.ENCHANTING_TABLE),
                new NumberPickerGui.Preset(50, "Level 50+", Material.NETHER_STAR)
        );
        NumberPickerGui.open(plugin, viewer, "Min XP Level", "levels",
                0, 1000, 1, 5, presets,
                cond::getMinXpLevel,
                val -> {
                    cond.setMinXpLevel(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openTimePicker(PlayCondition cond) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (PlayCondition.TimeCondition tc : PlayCondition.TimeCondition.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    iconForTime(tc), tc.getDisplayName(), List.of("&7" + describeTime(tc)),
                    cond.getTimeCondition() == tc, () -> {
                cond.setTimeCondition(tc);
                plugin.getAnimationManager().save(animation);
                open(plugin, viewer, animation);
            }));
        }
        OptionPickerGui.open(viewer, "Select Time of Day", options, () -> open(plugin, viewer, animation));
    }

    private void openWeatherPicker(PlayCondition cond) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        for (PlayCondition.WeatherCondition wc : PlayCondition.WeatherCondition.values()) {
            options.add(new OptionPickerGui.OptionEntry(
                    iconForWeather(wc), wc.getDisplayName(), List.of("&7" + describeWeather(wc)),
                    cond.getWeatherCondition() == wc, () -> {
                cond.setWeatherCondition(wc);
                plugin.getAnimationManager().save(animation);
                open(plugin, viewer, animation);
            }));
        }
        OptionPickerGui.open(viewer, "Select Weather", options, () -> open(plugin, viewer, animation));
    }

    private void openMoonPicker(PlayCondition cond) {
        List<OptionPickerGui.OptionEntry> options = new ArrayList<>();
        options.add(new OptionPickerGui.OptionEntry(
                Material.GLASS, "Any Moon Phase",
                List.of("&7Plays regardless of the current moon phase."),
                cond.getMoonPhase() < 0, () -> {
            cond.setMoonPhase(-1);
            plugin.getAnimationManager().save(animation);
            open(plugin, viewer, animation);
        }));
        for (int i = 0; i < MOON_NAMES.length; i++) {
            final int phase = i;
            options.add(new OptionPickerGui.OptionEntry(
                    MOON_ICONS[i], MOON_NAMES[i],
                    List.of("&7Plays only during Moon Phase " + i + "."),
                    cond.getMoonPhase() == i, () -> {
                cond.setMoonPhase(phase);
                plugin.getAnimationManager().save(animation);
                open(plugin, viewer, animation);
            }));
        }
        OptionPickerGui.open(viewer, "Select Moon Phase", options, () -> open(plugin, viewer, animation));
    }

    private void openDistancePicker(PlayCondition cond) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Disabled (Any)", Material.BARRIER),
                new NumberPickerGui.Preset(8, "8 Blocks", Material.LEATHER_BOOTS),
                new NumberPickerGui.Preset(16, "16 Blocks", Material.IRON_BOOTS),
                new NumberPickerGui.Preset(32, "32 Blocks", Material.GOLDEN_BOOTS),
                new NumberPickerGui.Preset(48, "48 Blocks", Material.DIAMOND_BOOTS),
                new NumberPickerGui.Preset(64, "64 Blocks", Material.SPYGLASS),
                new NumberPickerGui.Preset(96, "96 Blocks", Material.ENDER_EYE)
        );
        NumberPickerGui.open(plugin, viewer, "Player Distance", "blocks",
                0, 512, 2, 16, presets,
                () -> (int) Math.round(cond.getPlayerDistance()),
                val -> {
                    cond.setPlayerDistance(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private void openMinPlayersPicker(PlayCondition cond) {
        List<NumberPickerGui.Preset> presets = List.of(
                new NumberPickerGui.Preset(0, "Disabled (1+)", Material.BARRIER),
                new NumberPickerGui.Preset(1, "1+ Player", Material.PLAYER_HEAD),
                new NumberPickerGui.Preset(2, "2+ Players", Material.PLAYER_HEAD),
                new NumberPickerGui.Preset(3, "3+ Players", Material.PLAYER_HEAD),
                new NumberPickerGui.Preset(5, "5+ Players", Material.PLAYER_HEAD),
                new NumberPickerGui.Preset(10, "10+ Players", Material.PLAYER_HEAD)
        );
        NumberPickerGui.open(plugin, viewer, "Min Players Nearby", "players",
                0, 100, 1, 5, presets,
                cond::getMinPlayers,
                val -> {
                    cond.setMinPlayers(val);
                    plugin.getAnimationManager().save(animation);
                },
                () -> open(plugin, viewer, animation));
    }

    private Material iconForTime(PlayCondition.TimeCondition tc) {
        return switch (tc) {
            case ANY -> Material.CLOCK;
            case DAY -> Material.SUNFLOWER;
            case NIGHT -> Material.BLACK_BED;
            case SUNSET -> Material.ORANGE_GLAZED_TERRACOTTA;
            case MIDNIGHT -> Material.CRYING_OBSIDIAN;
        };
    }

    private String describeTime(PlayCondition.TimeCondition tc) {
        return switch (tc) {
            case ANY -> "Plays at any time of day.";
            case DAY -> "Plays during daytime ticks (0 - 12999).";
            case NIGHT -> "Plays during nighttime ticks (13000 - 22999).";
            case SUNSET -> "Plays during sunset / dusk (12000 - 13500).";
            case MIDNIGHT -> "Plays around midnight (17000 - 19000).";
        };
    }

    private Material iconForWeather(PlayCondition.WeatherCondition wc) {
        return switch (wc) {
            case ANY -> Material.COMPASS;
            case CLEAR -> Material.SUNFLOWER;
            case RAIN -> Material.WATER_BUCKET;
            case THUNDER -> Material.LIGHTNING_ROD;
        };
    }

    private String describeWeather(PlayCondition.WeatherCondition wc) {
        return switch (wc) {
            case ANY -> "Plays in any weather.";
            case CLEAR -> "Plays only when the sky is clear.";
            case RAIN -> "Plays only while raining or storming.";
            case THUNDER -> "Plays only during a thunderstorm.";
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
