package com.kingleo.ultimateblockanimation.gui;

import com.kingleo.ultimateblockanimation.UltimateBlockAnimation;
import com.kingleo.ultimateblockanimation.manager.EditorManager;
import com.kingleo.ultimateblockanimation.model.AnimationFrame;
import com.kingleo.ultimateblockanimation.model.BlockAnimation;
import com.kingleo.ultimateblockanimation.util.ColorUtil;
import com.kingleo.ultimateblockanimation.util.GuiStyle;
import com.kingleo.ultimateblockanimation.util.ItemBuilder;
import com.kingleo.ultimateblockanimation.util.SmallCapsUtil;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Full in-world Entity Property Editor GUI opened by right-clicking any entity inside an active Editor Mode region.
 * Supports Rotation & Position, Custom Name, Smart Variant/Profession pickers, Equipment, Scale & Attributes,
 * AI, Silent, Gravity, Invulnerable, Glowing, Invisible, Collidable, Visual Fire, Baby/Adult, and 1-click Save to Frame.
 */
public final class EntityEditorGui implements MenuHolder {

    private final UltimateBlockAnimation plugin;
    private final Player viewer;
    private final BlockAnimation animation;
    private final Entity target;
    private final Inventory inventory;

    public EntityEditorGui(UltimateBlockAnimation plugin, Player viewer, BlockAnimation animation, Entity target) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.animation = animation;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, 54,
                ColorUtil.colorize("&#9B5DE5&l" + SmallCapsUtil.toSmallCaps("entity editor") + ": &f" + formatTypeName(target.getType().name())));
        render();
    }

    public static void open(UltimateBlockAnimation plugin, Player player, BlockAnimation animation, Entity target) {
        if (target == null || !target.isValid()) {
            player.closeInventory();
            return;
        }
        EntityEditorGui gui = new EntityEditorGui(plugin, player, animation, target);
        player.openInventory(gui.getInventory());
    }

    private void render() {
        GuiStyle.fillFramed(inventory, Material.ORANGE_STAINED_GLASS_PANE);

        Location loc = target.getLocation();
        LivingEntity living = target instanceof LivingEntity le ? le : null;
        double scaleVal = 1.0;
        if (living != null) {
            AttributeInstance s = living.getAttribute(Attribute.SCALE);
            if (s != null) scaleVal = s.getBaseValue();
        }

        // Slot 4: Header Info
        inventory.setItem(4, new ItemBuilder(Material.ARMOR_STAND)
                .name("&#9B5DE5&l" + formatTypeName(target.getType().name()))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("animation") + ": &f" + animation.getName(),
                        "&7" + SmallCapsUtil.toSmallCaps("pos") + ": &f" + String.format("%.2f, %.2f, %.2f", loc.getX(), loc.getY(), loc.getZ()),
                        "&7" + SmallCapsUtil.toSmallCaps("yaw / pitch") + ": &e" + String.format("%.1f° / %.1f°", loc.getYaw(), loc.getPitch()),
                        "&7" + SmallCapsUtil.toSmallCaps("scale") + ": &b" + String.format("%.2fx", scaleVal),
                        "&8" + SmallCapsUtil.toSmallCaps("edits apply live! click save frame below to store.")
                )
                .glow(true)
                .build());

        // Row 2: Rotation, Name, Variant/Profession, Equipment, Scale & Attributes, Baby/Adult
        inventory.setItem(10, new ItemBuilder(Material.COMPASS)
                .name("&e&l" + SmallCapsUtil.toSmallCaps("rotation & position"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("yaw") + ": &f" + String.format("%.1f°", loc.getYaw())
                                + " &8| &7" + SmallCapsUtil.toSmallCaps("pitch") + ": &f" + String.format("%.1f°", loc.getPitch()),
                        "&7" + SmallCapsUtil.toSmallCaps("face me, match direction, & fine nudge."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to open rotation gui")
                )
                .build());

        String curName = target.customName() != null
                ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(target.customName())
                : "None";
        inventory.setItem(11, new ItemBuilder(Material.NAME_TAG)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("custom name") + ": &f" + curName)
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("always visible") + ": " + (target.isCustomNameVisible() ? "&aON" : "&cOFF"),
                        "",
                        "&a" + SmallCapsUtil.toSmallCaps("left-click") + ": &f" + SmallCapsUtil.toSmallCaps("type name (& hex supported)"),
                        "&e" + SmallCapsUtil.toSmallCaps("shift+left") + ": &f" + SmallCapsUtil.toSmallCaps("toggle always visible"),
                        "&c" + SmallCapsUtil.toSmallCaps("right-click") + ": &f" + SmallCapsUtil.toSmallCaps("clear name")
                )
                .glow(target.customName() != null)
                .build());

        boolean hasVariant = supportsVariantEditor(target);
        inventory.setItem(12, new ItemBuilder(hasVariant ? variantIconFor(target) : Material.GRAY_DYE)
                .name((hasVariant ? "&d&l" : "&7&l") + SmallCapsUtil.toSmallCaps("variant / profession"))
                .lore(hasVariant
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("current") + ": &f" + describeVariant(target),
                                "",
                                "&e▸ " + SmallCapsUtil.toSmallCaps("click to open variant picker")
                        }
                        : new String[]{"&8" + SmallCapsUtil.toSmallCaps("no variants for this entity type.")})
                .glow(hasVariant)
                .hideFlags()
                .build());

        boolean hasEquip = living != null && living.getEquipment() != null;
        inventory.setItem(13, new ItemBuilder(hasEquip ? Material.DIAMOND_CHESTPLATE : Material.GRAY_DYE)
                .name((hasEquip ? "&6&l" : "&7&l") + SmallCapsUtil.toSmallCaps("equipment & armor"))
                .lore(hasEquip
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("helmet, chestplate, leggings, boots,"),
                                "&7" + SmallCapsUtil.toSmallCaps("main hand & off-hand from your inventory."),
                                "",
                                "&e▸ " + SmallCapsUtil.toSmallCaps("click to open equipment gui")
                        }
                        : new String[]{"&8" + SmallCapsUtil.toSmallCaps("not supported by this entity.")})
                .hideFlags()
                .build());

        inventory.setItem(14, new ItemBuilder(living != null ? Material.GOLDEN_APPLE : Material.GRAY_DYE)
                .name((living != null ? "&a&l" : "&7&l") + SmallCapsUtil.toSmallCaps("scale & attributes"))
                .lore(living != null
                        ? new String[]{
                                "&7" + SmallCapsUtil.toSmallCaps("scale") + ": &f" + String.format("%.2fx", scaleVal),
                                "&7" + SmallCapsUtil.toSmallCaps("max health, speed, gravity, jump, & more."),
                                "",
                                "&e▸ " + SmallCapsUtil.toSmallCaps("click to open attributes gui")
                        }
                        : new String[]{"&8" + SmallCapsUtil.toSmallCaps("living entities only.")})
                .build());

        if (target instanceof Ageable ageable) {
            boolean baby = !ageable.isAdult();
            inventory.setItem(16, new ItemBuilder(Material.EGG)
                    .name("&e&l" + SmallCapsUtil.toSmallCaps("age") + ": " + (baby ? "&dBaby" : "&aAdult"))
                    .lore("&7" + SmallCapsUtil.toSmallCaps("toggles baby / adult form."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                    .glow(baby)
                    .build());
        } else if (target instanceof ArmorStand as) {
            inventory.setItem(16, new ItemBuilder(Material.ARMOR_STAND)
                    .name("&e&l" + SmallCapsUtil.toSmallCaps("armor stand size") + ": " + (as.isSmall() ? "&dSmall" : "&aNormal"))
                    .lore("&7" + SmallCapsUtil.toSmallCaps("toggles small / normal armor stand."), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                    .glow(as.isSmall())
                    .build());
        } else {
            inventory.setItem(16, new ItemBuilder(Material.GRAY_DYE)
                    .name("&7&l" + SmallCapsUtil.toSmallCaps("baby / adult") + ": &8N/A")
                    .build());
        }

        // Row 3: Core Modifier Toggles (AI, Silent, Gravity, Invulnerable, Glowing, Invisible, Collidable)
        if (living != null) {
            setToggle(19, "entity ai", "enables or disables mob brain/movement.", Material.COMMAND_BLOCK, living.hasAI());
        } else {
            inventory.setItem(19, new ItemBuilder(Material.GRAY_DYE).name("&7&l" + SmallCapsUtil.toSmallCaps("entity ai") + ": &8N/A").build());
        }

        setToggle(20, "silent (mute)", "mutes all sounds from this entity.", Material.JUKEBOX, target.isSilent());
        setToggle(21, "gravity", "turn off to float entity in mid-air.", Material.FEATHER, target.hasGravity());
        setToggle(22, "invulnerable", "prevents damage from players & world.", Material.TOTEM_OF_UNDYING, target.isInvulnerable());
        setToggle(23, "glowing", "adds spectral outline around entity.", Material.SPECTRAL_ARROW, target.isGlowing());
        setToggle(24, "invisible", "hides entity body (keeps armor/held items).", Material.GLASS, target.isInvisible());

        if (living != null) {
            setToggle(25, "collidable", "turn off so players can walk through.", Material.SLIME_BALL, plugin.getAnimationManager().isEntityCollidable(target));
        } else {
            inventory.setItem(25, new ItemBuilder(Material.GRAY_DYE).name("&7&l" + SmallCapsUtil.toSmallCaps("collidable") + ": &8N/A").build());
        }

        // Row 4: Visual Fire & 1-Click Presets
        setToggle(15, "visual fire", "shows burning flame effect without damage.", Material.CAMPFIRE, target.isVisualFire());

        inventory.setItem(30, new ItemBuilder(Material.PACKED_ICE)
                .name("&b&l" + SmallCapsUtil.toSmallCaps("freeze statue preset"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("1-click sets: ai=off, gravity=off,"),
                        "&7" + SmallCapsUtil.toSmallCaps("silent=on, invulnerable=on, collidable=off."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to apply preset")
                )
                .build());

        inventory.setItem(32, new ItemBuilder(Material.LAVA_BUCKET)
                .name("&6&l" + SmallCapsUtil.toSmallCaps("unfreeze preset"))
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("restores ai=on, gravity=on, silent=off,"),
                        "&7" + SmallCapsUtil.toSmallCaps("invulnerable=off, collidable=on."),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to apply preset")
                )
                .build());

        // Bottom Row: Close, Save to Active Frame, Remove Entity
        inventory.setItem(45, new ItemBuilder(Material.ARROW)
                .name("&e« " + SmallCapsUtil.toSmallCaps("close"))
                .build());

        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
        int frameNum = (session != null && animation.getFrameCount() > 0)
                ? (Math.min(session.currentFrameIndex, animation.getFrameCount() - 1) + 1)
                : (animation.getFrameCount() + 1);
        inventory.setItem(49, new ItemBuilder(Material.NETHER_STAR)
                .name("&a&l" + SmallCapsUtil.toSmallCaps("save to active frame") + " &7(#" + frameNum + ")")
                .lore(
                        "&7" + SmallCapsUtil.toSmallCaps("saves all your entity & block edits"),
                        "&7" + SmallCapsUtil.toSmallCaps("into frame #" + frameNum + " right now!"),
                        "",
                        "&e▸ " + SmallCapsUtil.toSmallCaps("click to save frame")
                )
                .glow(true)
                .build());

        inventory.setItem(53, new ItemBuilder(Material.BARRIER)
                .name("&c&l" + SmallCapsUtil.toSmallCaps("remove entity"))
                .lore("&4" + SmallCapsUtil.toSmallCaps("shift + left-click to delete this entity"))
                .build());
    }

    private void setToggle(int slot, String title, String desc, Material icon, boolean state) {
        inventory.setItem(slot, new ItemBuilder(icon)
                .name((state ? "&a&l" : "&c&l") + SmallCapsUtil.toSmallCaps(title) + ": " + (state ? "&aON" : "&cOFF"))
                .lore("&7" + SmallCapsUtil.toSmallCaps(desc), "", "&e▸ " + SmallCapsUtil.toSmallCaps("click to toggle"))
                .glow(state)
                .hideFlags()
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!target.isValid()) {
            viewer.closeInventory();
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        LivingEntity living = target instanceof LivingEntity le ? le : null;

        switch (slot) {
            case 10 -> EntityRotationGui.open(plugin, viewer, animation, target);
            case 11 -> {
                if (event.isRightClick()) {
                    target.customName(null);
                    target.setCustomNameVisible(false);
                    clickSound();
                    render();
                } else if (event.isShiftClick()) {
                    target.setCustomNameVisible(!target.isCustomNameVisible());
                    clickSound();
                    render();
                } else {
                    viewer.closeInventory();
                    plugin.getMessageManager().send(viewer, "chat-input.prompt-text", "%label%", "Entity Custom Name");
                    plugin.getChatInputManager().requestInput(viewer, input -> {
                        if (target.isValid()) {
                            if (input.equalsIgnoreCase("clear") || input.equalsIgnoreCase("none")) {
                                target.customName(null);
                                target.setCustomNameVisible(false);
                            } else {
                                target.customName(ColorUtil.colorize(input));
                                target.setCustomNameVisible(true);
                            }
                        }
                        open(plugin, viewer, animation, target);
                    }, () -> open(plugin, viewer, animation, target));
                }
            }
            case 12 -> {
                if (supportsVariantEditor(target)) {
                    openVariantPicker();
                }
            }
            case 13 -> {
                if (living != null && living.getEquipment() != null) {
                    EntityEquipmentGui.open(plugin, viewer, animation, living);
                }
            }
            case 14 -> {
                if (living != null) {
                    EntityAttributesGui.open(plugin, viewer, animation, living);
                }
            }
            case 16 -> {
                if (target instanceof Ageable ageable) {
                    if (ageable.isAdult()) ageable.setBaby();
                    else ageable.setAdult();
                    clickSound();
                    render();
                } else if (target instanceof ArmorStand as) {
                    as.setSmall(!as.isSmall());
                    clickSound();
                    render();
                }
            }
            case 19 -> {
                if (living != null) {
                    living.setAI(!living.hasAI());
                    clickSound();
                    render();
                }
            }
            case 20 -> {
                target.setSilent(!target.isSilent());
                clickSound();
                render();
            }
            case 21 -> {
                target.setGravity(!target.hasGravity());
                clickSound();
                render();
            }
            case 22 -> {
                target.setInvulnerable(!target.isInvulnerable());
                clickSound();
                render();
            }
            case 23 -> {
                target.setGlowing(!target.isGlowing());
                clickSound();
                render();
            }
            case 24 -> {
                target.setInvisible(!target.isInvisible());
                clickSound();
                render();
            }
            case 25 -> {
                if (living != null) {
                    boolean next = !plugin.getAnimationManager().isEntityCollidable(target);
                    plugin.getAnimationManager().setEntityCollidable(target, next);
                    clickSound();
                    render();
                }
            }
            case 15 -> {
                target.setVisualFire(!target.isVisualFire());
                clickSound();
                render();
            }
            case 30 -> {
                if (living != null) {
                    living.setAI(false);
                }
                plugin.getAnimationManager().setEntityCollidable(target, false);
                target.setGravity(false);
                target.setSilent(true);
                target.setInvulnerable(true);
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_GLASS_PLACE, 0.7f, 1.3f);
                render();
            }
            case 32 -> {
                if (living != null) {
                    living.setAI(true);
                }
                plugin.getAnimationManager().setEntityCollidable(target, true);
                target.setGravity(true);
                target.setSilent(false);
                target.setInvulnerable(false);
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.1f);
                render();
            }
            case 45 -> viewer.closeInventory();
            case 49 -> saveActiveFrameNow();
            case 53 -> {
                if (event.getClick() != ClickType.SHIFT_LEFT) return;
                target.getWorld().spawnParticle(Particle.CLOUD, target.getLocation().add(0, 0.5, 0), 8, 0.2, 0.2, 0.2, 0.02);
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.2f);
                plugin.getAnimationManager().untrackEntityCollision(target.getUniqueId());
                target.remove();
                viewer.closeInventory();
            }
            default -> {
            }
        }
    }

    private void saveActiveFrameNow() {
        EditorManager.EditorSession session = plugin.getEditorManager().getSession(viewer.getUniqueId());
        if (animation.getFrameCount() == 0) {
            AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, -1);
            if (captured != null) {
                animation.addFrame(captured);
                if (session != null) {
                    session.currentFrameIndex = 0;
                    plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
                }
                plugin.getAnimationManager().save(animation);
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                plugin.getMessageManager().send(viewer, "frame.added",
                        "%index%", "1",
                        "%name%", animation.getName(),
                        "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                        "%entities%", String.valueOf(captured.getEntities().size()));
            }
        } else {
            int idx = session != null ? Math.max(0, Math.min(session.currentFrameIndex, animation.getFrameCount() - 1)) : 0;
            AnimationFrame existing = animation.getFrame(idx);
            int delay = existing != null ? existing.getDelayTicks() : -1;
            AnimationFrame captured = plugin.getAnimationManager().captureFrame(animation, delay);
            if (captured != null) {
                if (existing != null) captured.copyMetaFrom(existing);
                animation.setFrame(idx, captured);
                plugin.getAnimationManager().save(animation);
                if (session != null) {
                    plugin.getEditorManager().refreshEditorItem(viewer, animation, session);
                }
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.6f);
                plugin.getMessageManager().send(viewer, "frame.saved",
                        "%index%", String.valueOf(idx + 1),
                        "%name%", animation.getName(),
                        "%blocks%", String.valueOf(captured.getDisplayBlockCount(animation.isIncludeAir())),
                        "%entities%", String.valueOf(captured.getEntities().size()));
            }
        }
        render();
    }

    // ==================== SMART VARIANT / PROFESSION PICKERS ====================

    private void openVariantPicker() {
        if (target instanceof Villager v) {
            List<OptionPickerGui.OptionEntry> menu = List.of(
                    new OptionPickerGui.OptionEntry(Material.EMERALD, "Villager Profession",
                            List.of("&7Current: &f" + formatKey(v.getProfession().getKey().getKey())), false,
                            () -> openVillagerProfessionPicker(v)),
                    new OptionPickerGui.OptionEntry(Material.GRASS_BLOCK, "Villager Biome Type",
                            List.of("&7Current: &f" + formatKey(v.getVillagerType().getKey().getKey())), false,
                            () -> openVillagerTypePicker(v)),
                    new OptionPickerGui.OptionEntry(Material.GOLD_INGOT, "Villager Badge Level (1-5)",
                            List.of("&7Current: &fLevel " + v.getVillagerLevel()), false,
                            () -> openVillagerLevelPicker(v))
            );
            OptionPickerGui.open(viewer, "Villager Appearance", menu, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Sheep s) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            opts.add(new OptionPickerGui.OptionEntry(Material.SHEARS, "Toggle Sheared (" + (s.isSheared() ? "ON" : "OFF") + ")",
                    List.of("&7Click to toggle sheep wool sheared state."), s.isSheared(), () -> {
                s.setSheared(!s.isSheared());
                open(plugin, viewer, animation, target);
            }));
            for (DyeColor dc : DyeColor.values()) {
                Material wool = Material.matchMaterial(dc.name() + "_WOOL");
                if (wool == null) wool = Material.WHITE_WOOL;
                opts.add(new OptionPickerGui.OptionEntry(wool, formatTypeName(dc.name()),
                        List.of("&7Set sheep wool color."), s.getColor() == dc, () -> {
                    s.setColor(dc);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Sheep Color & Wool", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Horse h) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Horse.Color c : Horse.Color.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.SADDLE, "Color: " + formatTypeName(c.name()),
                        List.of("&7Set horse coat color."), h.getColor() == c, () -> {
                    h.setColor(c);
                    open(plugin, viewer, animation, target);
                }));
            }
            for (Horse.Style st : Horse.Style.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.LEATHER_HORSE_ARMOR, "Style: " + formatTypeName(st.name()),
                        List.of("&7Set horse markings."), h.getStyle() == st, () -> {
                    h.setStyle(st);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Horse Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Cat cat) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Cat.Type ct : Registry.CAT_VARIANT) {
                opts.add(new OptionPickerGui.OptionEntry(Material.COD, formatKey(ct.getKey().getKey()),
                        List.of("&7Set cat coat variant."), cat.getCatType().equals(ct), () -> {
                    cat.setCatType(ct);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Cat Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Wolf wolf) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Wolf.Variant wv : Registry.WOLF_VARIANT) {
                opts.add(new OptionPickerGui.OptionEntry(Material.BONE, formatKey(wv.getKey().getKey()),
                        List.of("&7Set wolf variant."), wolf.getVariant().equals(wv), () -> {
                    wolf.setVariant(wv);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Wolf Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Frog frog) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Frog.Variant fv : Registry.FROG_VARIANT) {
                opts.add(new OptionPickerGui.OptionEntry(Material.SLIME_BALL, formatKey(fv.getKey().getKey()),
                        List.of("&7Set frog variant."), frog.getVariant().equals(fv), () -> {
                    frog.setVariant(fv);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Frog Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Axolotl ax) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Axolotl.Variant av : Axolotl.Variant.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.AXOLOTL_BUCKET, formatTypeName(av.name()),
                        List.of("&7Set axolotl variant."), ax.getVariant() == av, () -> {
                    ax.setVariant(av);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Axolotl Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Fox fox) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Fox.Type ft : Fox.Type.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.SWEET_BERRIES, formatTypeName(ft.name()),
                        List.of("&7Set fox coat type."), fox.getFoxType() == ft, () -> {
                    fox.setFoxType(ft);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Fox Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Parrot parrot) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Parrot.Variant pv : Parrot.Variant.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.FEATHER, formatTypeName(pv.name()),
                        List.of("&7Set parrot variant."), parrot.getVariant() == pv, () -> {
                    parrot.setVariant(pv);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Parrot Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Rabbit rabbit) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Rabbit.Type rt : Rabbit.Type.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.RABBIT_HIDE, formatTypeName(rt.name()),
                        List.of("&7Set rabbit variant."), rabbit.getRabbitType() == rt, () -> {
                    rabbit.setRabbitType(rt);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Rabbit Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Llama llama) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (Llama.Color lc : Llama.Color.values()) {
                opts.add(new OptionPickerGui.OptionEntry(Material.WHITE_CARPET, formatTypeName(lc.name()),
                        List.of("&7Set llama coat color."), llama.getColor() == lc, () -> {
                    llama.setColor(lc);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Llama Variant", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof Creeper creeper) {
            creeper.setPowered(!creeper.isPowered());
            clickSound();
            render();
        } else if (target instanceof Slime slime) {
            List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
            for (int sz : new int[]{1, 2, 3, 4, 6, 8, 10}) {
                opts.add(new OptionPickerGui.OptionEntry(Material.SLIME_BLOCK, "Size " + sz,
                        List.of("&7Set slime/magma cube size."), slime.getSize() == sz, () -> {
                    slime.setSize(sz);
                    open(plugin, viewer, animation, target);
                }));
            }
            OptionPickerGui.open(viewer, "Slime Size", opts, () -> open(plugin, viewer, animation, target));
        } else if (target instanceof ArmorStand as) {
            List<OptionPickerGui.OptionEntry> opts = List.of(
                    new OptionPickerGui.OptionEntry(Material.STICK, "Show Arms: " + (as.hasArms() ? "ON" : "OFF"),
                            List.of("&7Toggle armor stand arms."), as.hasArms(), () -> {
                        as.setArms(!as.hasArms());
                        open(plugin, viewer, animation, target);
                    }),
                    new OptionPickerGui.OptionEntry(Material.SMOOTH_STONE_SLAB, "Base Plate: " + (as.hasBasePlate() ? "ON" : "OFF"),
                            List.of("&7Toggle stone base plate."), as.hasBasePlate(), () -> {
                        as.setBasePlate(!as.hasBasePlate());
                        open(plugin, viewer, animation, target);
                    }),
                    new OptionPickerGui.OptionEntry(Material.ARMOR_STAND, "Small Size: " + (as.isSmall() ? "ON" : "OFF"),
                            List.of("&7Toggle mini armor stand."), as.isSmall(), () -> {
                        as.setSmall(!as.isSmall());
                        open(plugin, viewer, animation, target);
                    }),
                    new OptionPickerGui.OptionEntry(Material.BARRIER, "Marker (No Hitbox): " + (as.isMarker() ? "ON" : "OFF"),
                            List.of("&7No hitbox for players, still clickable in Editor Mode."), as.isMarker(), () -> {
                        as.setMarker(!as.isMarker());
                        open(plugin, viewer, animation, target);
                    })
            );
            OptionPickerGui.open(viewer, "Armor Stand Options", opts, () -> open(plugin, viewer, animation, target));
        }
    }

    private void openVillagerProfessionPicker(Villager v) {
        List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
        for (Villager.Profession prof : Registry.VILLAGER_PROFESSION) {
            String key = prof.getKey().getKey();
            opts.add(new OptionPickerGui.OptionEntry(professionIcon(key), formatKey(key),
                    List.of("&7Set villager profession."), v.getProfession().equals(prof), () -> {
                v.setProfession(prof);
                open(plugin, viewer, animation, target);
            }));
        }
        OptionPickerGui.open(viewer, "Villager Profession", opts, () -> open(plugin, viewer, animation, target));
    }

    private void openVillagerTypePicker(Villager v) {
        List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
        for (Villager.Type vt : Registry.VILLAGER_TYPE) {
            String key = vt.getKey().getKey();
            opts.add(new OptionPickerGui.OptionEntry(biomeIcon(key), formatKey(key),
                    List.of("&7Set villager biome outfit."), v.getVillagerType().equals(vt), () -> {
                v.setVillagerType(vt);
                open(plugin, viewer, animation, target);
            }));
        }
        OptionPickerGui.open(viewer, "Villager Biome Type", opts, () -> open(plugin, viewer, animation, target));
    }

    private void openVillagerLevelPicker(Villager v) {
        Material[] icons = {Material.STONE, Material.IRON_INGOT, Material.GOLD_INGOT, Material.EMERALD, Material.DIAMOND};
        String[] labels = {"Level 1 (Novice)", "Level 2 (Apprentice)", "Level 3 (Journeyman)", "Level 4 (Expert)", "Level 5 (Master)"};
        List<OptionPickerGui.OptionEntry> opts = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            int lvl = i + 1;
            opts.add(new OptionPickerGui.OptionEntry(icons[i], labels[i],
                    List.of("&7Set villager badge tier."), v.getVillagerLevel() == lvl, () -> {
                v.setVillagerLevel(lvl);
                open(plugin, viewer, animation, target);
            }));
        }
        OptionPickerGui.open(viewer, "Villager Badge Level", opts, () -> open(plugin, viewer, animation, target));
    }

    private static boolean supportsVariantEditor(Entity e) {
        return e instanceof Villager || e instanceof Sheep || e instanceof Horse || e instanceof Cat
                || e instanceof Wolf || e instanceof Frog || e instanceof Axolotl || e instanceof Fox
                || e instanceof Parrot || e instanceof Rabbit || e instanceof Llama
                || e instanceof Creeper || e instanceof Slime || e instanceof ArmorStand;
    }

    private static Material variantIconFor(Entity e) {
        if (e instanceof Villager) return Material.EMERALD;
        if (e instanceof Sheep) return Material.WHITE_WOOL;
        if (e instanceof Horse) return Material.SADDLE;
        if (e instanceof Cat) return Material.COD;
        if (e instanceof Wolf) return Material.BONE;
        if (e instanceof Frog) return Material.SLIME_BALL;
        if (e instanceof Axolotl) return Material.AXOLOTL_BUCKET;
        if (e instanceof Fox) return Material.SWEET_BERRIES;
        if (e instanceof Parrot) return Material.FEATHER;
        if (e instanceof Rabbit) return Material.RABBIT_HIDE;
        if (e instanceof Llama) return Material.WHITE_CARPET;
        if (e instanceof Creeper) return Material.CREEPER_HEAD;
        if (e instanceof Slime) return Material.SLIME_BLOCK;
        if (e instanceof ArmorStand) return Material.ARMOR_STAND;
        return Material.PAINTING;
    }

    private static String describeVariant(Entity e) {
        if (e instanceof Villager v) {
            return formatKey(v.getProfession().getKey().getKey()) + " (" + formatKey(v.getVillagerType().getKey().getKey()) + ", Lv" + v.getVillagerLevel() + ")";
        }
        if (e instanceof Sheep s) return (s.getColor() != null ? formatTypeName(s.getColor().name()) : "White") + (s.isSheared() ? " (Sheared)" : "");
        if (e instanceof Horse h) return formatTypeName(h.getColor().name()) + " / " + formatTypeName(h.getStyle().name());
        if (e instanceof Cat c) return formatKey(c.getCatType().getKey().getKey());
        if (e instanceof Wolf w) return formatKey(w.getVariant().getKey().getKey());
        if (e instanceof Frog f) return formatKey(f.getVariant().getKey().getKey());
        if (e instanceof Axolotl a) return formatTypeName(a.getVariant().name());
        if (e instanceof Fox f) return formatTypeName(f.getFoxType().name());
        if (e instanceof Parrot p) return formatTypeName(p.getVariant().name());
        if (e instanceof Rabbit r) return formatTypeName(r.getRabbitType().name());
        if (e instanceof Llama l) return formatTypeName(l.getColor().name());
        if (e instanceof Creeper c) return c.isPowered() ? "Powered (Charged)" : "Normal";
        if (e instanceof Slime s) return "Size " + s.getSize();
        if (e instanceof ArmorStand as) return (as.hasArms() ? "Arms" : "No Arms") + ", " + (as.hasBasePlate() ? "Base" : "No Base");
        return "Default";
    }

    private static Material professionIcon(String key) {
        return switch (key) {
            case "armorer" -> Material.BLAST_FURNACE;
            case "butcher" -> Material.SMOKER;
            case "cartographer" -> Material.CARTOGRAPHY_TABLE;
            case "cleric" -> Material.BREWING_STAND;
            case "farmer" -> Material.COMPOSTER;
            case "fisherman" -> Material.BARREL;
            case "fletcher" -> Material.FLETCHING_TABLE;
            case "leatherworker" -> Material.CAULDRON;
            case "librarian" -> Material.LECTERN;
            case "mason" -> Material.STONECUTTER;
            case "nitwit" -> Material.LIME_WOOL;
            case "shepherd" -> Material.LOOM;
            case "toolsmith" -> Material.SMITHING_TABLE;
            case "weaponsmith" -> Material.GRINDSTONE;
            default -> Material.EMERALD;
        };
    }

    private static Material biomeIcon(String key) {
        return switch (key) {
            case "desert" -> Material.SAND;
            case "jungle" -> Material.JUNGLE_LOG;
            case "savanna" -> Material.ACACIA_LOG;
            case "snow" -> Material.SNOW_BLOCK;
            case "swamp" -> Material.LILY_PAD;
            case "taiga" -> Material.SPRUCE_LOG;
            default -> Material.GRASS_BLOCK;
        };
    }

    private static String formatTypeName(String raw) {
        String[] parts = raw.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    private static String formatKey(String key) {
        return formatTypeName(key.replace("minecraft:", ""));
    }

    private void clickSound() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
