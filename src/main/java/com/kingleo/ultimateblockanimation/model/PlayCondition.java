package com.kingleo.ultimateblockanimation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Rich 18-option play conditions controlling when an animation runs:
 * Time, Weather, Moon Phase, Redstone, Player Distance, Min Players, Permission,
 * Held/Worn Item, Inventory Item, GameMode, Min XP Level, Potion Effect,
 * Health Bar, Hunger Bar, Sneaking, Looking At Region, Sprinting, and Invert Logic.
 */
public final class PlayCondition {

    public enum TimeCondition {
        ANY("Any Time"),
        DAY("Daytime (0-12999)"),
        NIGHT("Nighttime (13000-22999)"),
        SUNSET("Sunset (12000-13500)"),
        MIDNIGHT("Midnight (17000-19000)");

        private final String displayName;

        TimeCondition(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public TimeCondition next() {
            TimeCondition[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static TimeCondition fromString(String raw) {
            if (raw == null) return ANY;
            for (TimeCondition tc : values()) {
                if (tc.name().equalsIgnoreCase(raw)) return tc;
            }
            return ANY;
        }
    }

    public enum WeatherCondition {
        ANY("Any Weather"),
        CLEAR("Clear Sky"),
        RAIN("Raining / Storm"),
        THUNDER("Thunderstorm Only");

        private final String displayName;

        WeatherCondition(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public WeatherCondition next() {
            WeatherCondition[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static WeatherCondition fromString(String raw) {
            if (raw == null) return ANY;
            for (WeatherCondition wc : values()) {
                if (wc.name().equalsIgnoreCase(raw)) return wc;
            }
            return ANY;
        }
    }

    public enum StatComparison {
        ANY("Any (Disabled)"),
        AT_LEAST("At Least (>=)"),
        AT_MOST("At Most (<=)"),
        FULL("Full Bar");

        private final String displayName;

        StatComparison(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static StatComparison fromString(String raw) {
            if (raw == null) return ANY;
            for (StatComparison sc : values()) {
                if (sc.name().equalsIgnoreCase(raw)) return sc;
            }
            return ANY;
        }
    }

    private TimeCondition timeCondition = TimeCondition.ANY;
    private WeatherCondition weatherCondition = WeatherCondition.ANY;
    private int moonPhase = -1; // -1 = any, 0..7
    private double playerDistance = 0.0; // 0 = disabled
    private int minPlayers = 0; // 0 = disabled
    private String requiredPermission = "";
    /**
     * Multi-item condition rule supporting up to 21 materials with ANY (OR) or ALL (AND) matching.
     */
    public static final class ItemSlotRule {
        private final List<String> materials = new ArrayList<>();
        private boolean matchAll = false;

        public static String parseMaterialName(String entry) {
            if (entry == null) return "";
            String trimmed = entry.trim().toUpperCase();
            int idx = trimmed.indexOf(':');
            return idx >= 0 ? trimmed.substring(0, idx).trim() : trimmed;
        }

        public static Material parseMaterial(String entry) {
            String name = parseMaterialName(entry);
            return name.isEmpty() ? null : Material.matchMaterial(name);
        }

        public static int parseAmount(String entry) {
            if (entry == null) return 1;
            int idx = entry.indexOf(':');
            if (idx < 0 || idx + 1 >= entry.length()) return 1;
            try {
                return Math.max(1, Math.min(2304, Integer.parseInt(entry.substring(idx + 1).trim())));
            } catch (NumberFormatException ex) {
                return 1;
            }
        }

        public static String formatEntry(String matName, int amount) {
            String norm = matName == null ? "" : matName.trim().toUpperCase();
            int clamped = Math.max(1, Math.min(2304, amount));
            return clamped <= 1 ? norm : (norm + ":" + clamped);
        }

        public static String formatDisplay(String entry) {
            String mat = parseMaterialName(entry);
            int amt = parseAmount(entry);
            return amt > 1 ? (amt + "x " + mat) : mat;
        }

        public List<String> getMaterials() {
            return Collections.unmodifiableList(materials);
        }

        public void setMaterials(List<String> list) {
            materials.clear();
            if (list == null) return;
            for (String s : list) {
                if (s == null || s.isBlank()) continue;
                String matName = parseMaterialName(s);
                if (matName.isEmpty()) continue;
                int amt = parseAmount(s);
                String formatted = formatEntry(matName, amt);
                boolean replaced = false;
                for (int i = 0; i < materials.size(); i++) {
                    if (parseMaterialName(materials.get(i)).equalsIgnoreCase(matName)) {
                        materials.set(i, formatted);
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) {
                    materials.add(formatted);
                }
            }
        }

        public void setSingle(String raw) {
            materials.clear();
            if (raw == null || raw.isBlank()) return;
            List<String> parsed = new ArrayList<>();
            for (String part : raw.split(",")) {
                if (!part.trim().isEmpty()) parsed.add(part.trim());
            }
            setMaterials(parsed);
        }

        public String toSingleString() {
            return String.join(",", materials);
        }

        public void clear() {
            materials.clear();
            matchAll = false;
        }

        public boolean isEmpty() {
            return materials.isEmpty();
        }

        public int size() {
            return materials.size();
        }

        public boolean isMatchAll() {
            return matchAll;
        }

        public void setMatchAll(boolean matchAll) {
            this.matchAll = matchAll;
        }

        public String summarize(int maxShown) {
            if (materials.isEmpty()) return "None";
            List<String> pretty = new ArrayList<>();
            int limit = Math.min(materials.size(), maxShown);
            for (int i = 0; i < limit; i++) {
                pretty.add(formatDisplay(materials.get(i)));
            }
            if (materials.size() <= maxShown) return String.join(", ", pretty);
            return String.join(", ", pretty) + " +" + (materials.size() - maxShown);
        }
    }

    private final ItemSlotRule heldOrWornRule = new ItemSlotRule();
    private final ItemSlotRule inventoryRule = new ItemSlotRule();
    private final ItemSlotRule hotbarRule = new ItemSlotRule();
    private final ItemSlotRule mainHandRule = new ItemSlotRule();
    private final ItemSlotRule offHandRule = new ItemSlotRule();
    private final ItemSlotRule armorRule = new ItemSlotRule();
    private String requiredGameMode = ""; // "" = any, or SURVIVAL/CREATIVE/ADVENTURE/SPECTATOR
    private int minXpLevel = 0; // 0 = disabled
    private String requiredPotionEffect = ""; // e.g. speed, night_vision, invisibility
    private StatComparison healthMode = StatComparison.ANY;
    private double healthValue = 10.0; // HP (2 HP = 1 heart)
    private StatComparison hungerMode = StatComparison.ANY;
    private int hungerValue = 10; // 0..20 food points
    private boolean requireSneaking = false;
    private boolean requireLooking = false;
    private boolean requireSprinting = false;
    private boolean requireRedstone = false;
    private boolean invert = false;

    public TimeCondition getTimeCondition() {
        return timeCondition;
    }

    public void setTimeCondition(TimeCondition timeCondition) {
        this.timeCondition = timeCondition == null ? TimeCondition.ANY : timeCondition;
    }

    public boolean isOnlyAtNight() {
        return timeCondition == TimeCondition.NIGHT;
    }

    public void setOnlyAtNight(boolean onlyAtNight) {
        this.timeCondition = onlyAtNight ? TimeCondition.NIGHT : TimeCondition.ANY;
    }

    public WeatherCondition getWeatherCondition() {
        return weatherCondition;
    }

    public void setWeatherCondition(WeatherCondition weatherCondition) {
        this.weatherCondition = weatherCondition == null ? WeatherCondition.ANY : weatherCondition;
    }

    public int getMoonPhase() {
        return moonPhase;
    }

    public void setMoonPhase(int moonPhase) {
        this.moonPhase = (moonPhase < 0 || moonPhase > 7) ? -1 : moonPhase;
    }

    public double getPlayerDistance() {
        return playerDistance;
    }

    public void setPlayerDistance(double playerDistance) {
        this.playerDistance = Math.max(0.0, Math.min(512.0, playerDistance));
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public void setMinPlayers(int minPlayers) {
        this.minPlayers = Math.max(0, Math.min(100, minPlayers));
    }

    public String getRequiredPermission() {
        return requiredPermission;
    }

    public void setRequiredPermission(String requiredPermission) {
        this.requiredPermission = requiredPermission == null ? "" : requiredPermission.trim();
    }

    public ItemSlotRule getHeldOrWornRule() { return heldOrWornRule; }
    public ItemSlotRule getInventoryRule() { return inventoryRule; }
    public ItemSlotRule getHotbarRule() { return hotbarRule; }
    public ItemSlotRule getMainHandRule() { return mainHandRule; }
    public ItemSlotRule getOffHandRule() { return offHandRule; }
    public ItemSlotRule getArmorRule() { return armorRule; }

    public int getActiveItemRuleCount() {
        int c = 0;
        if (!heldOrWornRule.isEmpty()) c++;
        if (!inventoryRule.isEmpty()) c++;
        if (!hotbarRule.isEmpty()) c++;
        if (!mainHandRule.isEmpty()) c++;
        if (!offHandRule.isEmpty()) c++;
        if (!armorRule.isEmpty()) c++;
        return c;
    }

    public void clearItemRules() {
        heldOrWornRule.clear();
        inventoryRule.clear();
        hotbarRule.clear();
        mainHandRule.clear();
        offHandRule.clear();
        armorRule.clear();
    }

    public String getRequiredItemMaterial() {
        return heldOrWornRule.toSingleString();
    }

    public void setRequiredItemMaterial(String requiredItemMaterial) {
        heldOrWornRule.setSingle(requiredItemMaterial);
    }

    public String getInventoryItemMaterial() {
        return inventoryRule.toSingleString();
    }

    public void setInventoryItemMaterial(String inventoryItemMaterial) {
        inventoryRule.setSingle(inventoryItemMaterial);
    }

    public String getRequiredGameMode() {
        return requiredGameMode;
    }

    public void setRequiredGameMode(String requiredGameMode) {
        if (requiredGameMode == null || requiredGameMode.isBlank() || requiredGameMode.equalsIgnoreCase("any") || requiredGameMode.equalsIgnoreCase("clear")) {
            this.requiredGameMode = "";
        } else {
            try {
                this.requiredGameMode = GameMode.valueOf(requiredGameMode.trim().toUpperCase()).name();
            } catch (IllegalArgumentException ex) {
                this.requiredGameMode = "";
            }
        }
    }

    public int getMinXpLevel() {
        return minXpLevel;
    }

    public void setMinXpLevel(int minXpLevel) {
        this.minXpLevel = Math.max(0, Math.min(1000, minXpLevel));
    }

    public String getRequiredPotionEffect() {
        return requiredPotionEffect;
    }

    public void setRequiredPotionEffect(String requiredPotionEffect) {
        if (requiredPotionEffect == null || requiredPotionEffect.isBlank()
                || requiredPotionEffect.equalsIgnoreCase("none")
                || requiredPotionEffect.equalsIgnoreCase("clear")) {
            this.requiredPotionEffect = "";
        } else {
            this.requiredPotionEffect = requiredPotionEffect.trim().toLowerCase().replace("minecraft:", "");
        }
    }

    public StatComparison getHealthMode() {
        return healthMode;
    }

    public void setHealthMode(StatComparison healthMode) {
        this.healthMode = healthMode == null ? StatComparison.ANY : healthMode;
    }

    public double getHealthValue() {
        return healthValue;
    }

    public void setHealthValue(double healthValue) {
        this.healthValue = Math.max(1.0, Math.min(100.0, healthValue));
    }

    public StatComparison getHungerMode() {
        return hungerMode;
    }

    public void setHungerMode(StatComparison hungerMode) {
        this.hungerMode = hungerMode == null ? StatComparison.ANY : hungerMode;
    }

    public int getHungerValue() {
        return hungerValue;
    }

    public void setHungerValue(int hungerValue) {
        this.hungerValue = Math.max(0, Math.min(20, hungerValue));
    }

    public boolean isRequireSneaking() {
        return requireSneaking;
    }

    public void setRequireSneaking(boolean requireSneaking) {
        this.requireSneaking = requireSneaking;
    }

    public boolean isRequireLooking() {
        return requireLooking;
    }

    public void setRequireLooking(boolean requireLooking) {
        this.requireLooking = requireLooking;
    }

    public boolean isRequireSprinting() {
        return requireSprinting;
    }

    public void setRequireSprinting(boolean requireSprinting) {
        this.requireSprinting = requireSprinting;
    }

    public boolean isRequireRedstone() {
        return requireRedstone;
    }

    public void setRequireRedstone(boolean requireRedstone) {
        this.requireRedstone = requireRedstone;
    }

    public boolean isInvert() {
        return invert;
    }

    public void setInvert(boolean invert) {
        this.invert = invert;
    }

    public boolean hasAnyCondition() {
        return getActiveConditionCount() > 0 || invert;
    }

    public int getActiveConditionCount() {
        int c = 0;
        if (timeCondition != TimeCondition.ANY) c++;
        if (weatherCondition != WeatherCondition.ANY) c++;
        if (moonPhase >= 0) c++;
        if (playerDistance > 0.0) c++;
        if (minPlayers > 0) c++;
        if (!requiredPermission.isEmpty()) c++;
        c += getActiveItemRuleCount();
        if (!requiredGameMode.isEmpty()) c++;
        if (minXpLevel > 0) c++;
        if (!requiredPotionEffect.isEmpty()) c++;
        if (healthMode != StatComparison.ANY) c++;
        if (hungerMode != StatComparison.ANY) c++;
        if (requireSneaking) c++;
        if (requireLooking) c++;
        if (requireSprinting) c++;
        if (requireRedstone) c++;
        return c;
    }

    public void clearAll() {
        timeCondition = TimeCondition.ANY;
        weatherCondition = WeatherCondition.ANY;
        moonPhase = -1;
        playerDistance = 0.0;
        minPlayers = 0;
        requiredPermission = "";
        clearItemRules();
        requiredGameMode = "";
        minXpLevel = 0;
        requiredPotionEffect = "";
        healthMode = StatComparison.ANY;
        healthValue = 10.0;
        hungerMode = StatComparison.ANY;
        hungerValue = 10;
        requireSneaking = false;
        requireLooking = false;
        requireSprinting = false;
        requireRedstone = false;
        invert = false;
    }

    public String describeHealth() {
        return switch (healthMode) {
            case ANY -> "Any";
            case AT_LEAST -> ">= " + (int) healthValue + " HP";
            case AT_MOST -> "<= " + (int) healthValue + " HP";
            case FULL -> "Full Health";
        };
    }

    public String describeHunger() {
        return switch (hungerMode) {
            case ANY -> "Any";
            case AT_LEAST -> ">= " + hungerValue + "/20";
            case AT_MOST -> "<= " + hungerValue + "/20";
            case FULL -> "Full (20/20)";
        };
    }

    public boolean isMet(BlockAnimation animation) {
        boolean rawResult = evaluateRaw(animation);
        return invert ? !rawResult : rawResult;
    }

    private boolean evaluateRaw(BlockAnimation animation) {
        BlockRegion region = animation.getRegion();
        World world = region.getWorld();
        if (world == null) {
            return false;
        }

        if (!matchesTime(world, timeCondition)) return false;
        if (!matchesWeather(world, weatherCondition)) return false;

        if (moonPhase >= 0) {
            int currentPhase = (int) ((world.getFullTime() / 24000L) % 8L);
            if (currentPhase != moonPhase) return false;
        }

        if (requireRedstone && !isRegionRedstonePowered(region, world)) return false;

        boolean needsPlayerCheck = playerDistance > 0.0
                || minPlayers > 0
                || !requiredPermission.isEmpty()
                || getActiveItemRuleCount() > 0
                || !requiredGameMode.isEmpty()
                || minXpLevel > 0
                || !requiredPotionEffect.isEmpty()
                || healthMode != StatComparison.ANY
                || hungerMode != StatComparison.ANY
                || requireSneaking
                || requireLooking
                || requireSprinting;

        if (!needsPlayerCheck) {
            return true;
        }

        Location center = region.getCenter();
        if (center == null) {
            return false;
        }

        double maxDist = playerDistance > 0.0 ? playerDistance : Math.max(animation.getViewDistance(), 64.0);
        double maxDistSq = maxDist * maxDist;
        int needed = Math.max(1, minPlayers);
        int matched = 0;

        for (Player player : world.getPlayers()) {
            if (region.distanceSquaredTo(player.getLocation()) > maxDistSq) {
                continue;
            }
            if (matchesPlayer(player, center)) {
                matched++;
                if (matched >= needed) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean matchesPlayer(Player player) {
        return matchesPlayer(player, null);
    }

    public boolean matchesPlayer(Player player, Location regionCenter) {
        if (!requiredPermission.isEmpty() && !player.hasPermission(requiredPermission)) {
            return false;
        }
        if (!matchesAllItemSlotRules(player)) {
            return false;
        }
        if (!requiredGameMode.isEmpty() && !player.getGameMode().name().equalsIgnoreCase(requiredGameMode)) {
            return false;
        }
        if (minXpLevel > 0 && player.getLevel() < minXpLevel) {
            return false;
        }
        if (!requiredPotionEffect.isEmpty()) {
            PotionEffectType effectType = resolvePotionEffect(requiredPotionEffect);
            if (effectType == null || !player.hasPotionEffect(effectType)) {
                return false;
            }
        }
        if (healthMode != StatComparison.ANY) {
            double hp = player.getHealth();
            AttributeInstance maxAttr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxAttr != null ? maxAttr.getValue() : 20.0;
            boolean ok = switch (healthMode) {
                case AT_LEAST -> hp >= healthValue;
                case AT_MOST -> hp <= healthValue;
                case FULL -> hp >= maxHp - 0.01;
                default -> true;
            };
            if (!ok) return false;
        }
        if (hungerMode != StatComparison.ANY) {
            int food = player.getFoodLevel();
            boolean ok = switch (hungerMode) {
                case AT_LEAST -> food >= hungerValue;
                case AT_MOST -> food <= hungerValue;
                case FULL -> food >= 20;
                default -> true;
            };
            if (!ok) return false;
        }
        if (requireSneaking && !player.isSneaking()) {
            return false;
        }
        if (requireSprinting && !player.isSprinting()) {
            return false;
        }
        if (requireLooking && regionCenter != null) {
            Vector toRegion = regionCenter.toVector().subtract(player.getEyeLocation().toVector());
            if (toRegion.lengthSquared() > 0.001) {
                Vector dir = player.getEyeLocation().getDirection().normalize();
                if (dir.dot(toRegion.normalize()) < 0.66) {
                    return false;
                }
            }
        }
        return true;
    }

    public static PotionEffectType resolvePotionEffect(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String keyStr = raw.trim().toLowerCase().replace("minecraft:", "");
        NamespacedKey key = NamespacedKey.minecraft(keyStr);
        return Registry.POTION_EFFECT_TYPE.get(key);
    }

    private boolean isRegionRedstonePowered(BlockRegion r, World world) {
        int minX = r.getMinX(), maxX = r.getMaxX();
        int minY = r.getMinY(), maxY = r.getMaxY();
        int minZ = r.getMinZ(), maxZ = r.getMaxZ();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (world.getBlockAt(x, minY - 1, z).isBlockIndirectlyPowered()
                        || world.getBlockAt(x, maxY + 1, z).isBlockIndirectlyPowered()) {
                    return true;
                }
            }
        }
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                if (world.getBlockAt(x, y, minZ - 1).isBlockIndirectlyPowered()
                        || world.getBlockAt(x, y, maxZ + 1).isBlockIndirectlyPowered()) {
                    return true;
                }
            }
            for (int z = minZ; z <= maxZ; z++) {
                if (world.getBlockAt(minX - 1, y, z).isBlockIndirectlyPowered()
                        || world.getBlockAt(maxX + 1, y, z).isBlockIndirectlyPowered()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean matchesTime(World world, TimeCondition tc) {
        if (tc == TimeCondition.ANY) return true;
        long time = world.getTime() % 24000L;
        return switch (tc) {
            case DAY -> time < 13000L || time >= 23000L;
            case NIGHT -> time >= 13000L && time < 23000L;
            case SUNSET -> time >= 12000L && time <= 13500L;
            case MIDNIGHT -> time >= 17000L && time <= 19000L;
            default -> true;
        };
    }

    public static boolean matchesWeather(World world, WeatherCondition wc) {
        return switch (wc) {
            case ANY -> true;
            case CLEAR -> !world.hasStorm();
            case RAIN -> world.hasStorm();
            case THUNDER -> world.isThundering();
        };
    }

    public static boolean isNight(World world) {
        return matchesTime(world, TimeCondition.NIGHT);
    }

    private boolean matchesAllItemSlotRules(Player player) {
        if (getActiveItemRuleCount() == 0) return true;
        PlayerInventory inv = player.getInventory();

        if (!mainHandRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            addCount(counts, inv.getItemInMainHand());
            if (!matchesSlotRule(counts, mainHandRule)) return false;
        }
        if (!offHandRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            addCount(counts, inv.getItemInOffHand());
            if (!matchesSlotRule(counts, offHandRule)) return false;
        }
        if (!armorRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            for (ItemStack armor : inv.getArmorContents()) addCount(counts, armor);
            if (!matchesSlotRule(counts, armorRule)) return false;
        }
        if (!hotbarRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            for (int i = 0; i < 9; i++) addCount(counts, inv.getItem(i));
            if (!matchesSlotRule(counts, hotbarRule)) return false;
        }
        if (!heldOrWornRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            addCount(counts, inv.getItemInMainHand());
            addCount(counts, inv.getItemInOffHand());
            for (ItemStack armor : inv.getArmorContents()) addCount(counts, armor);
            if (!matchesSlotRule(counts, heldOrWornRule)) return false;
        }
        if (!inventoryRule.isEmpty()) {
            Map<Material, Integer> counts = new HashMap<>();
            // getContents() already includes storage + hotbar + armor + offhand in Paper
            for (ItemStack item : inv.getContents()) addCount(counts, item);
            if (!matchesSlotRule(counts, inventoryRule)) return false;
        }
        return true;
    }

    private static void addCount(Map<Material, Integer> counts, ItemStack item) {
        if (item != null && !item.getType().isAir() && item.getAmount() > 0) {
            counts.merge(item.getType(), item.getAmount(), Integer::sum);
        }
    }

    private static boolean matchesSlotRule(Map<Material, Integer> counts, ItemSlotRule rule) {
        if (rule.isEmpty()) return true;
        if (rule.isMatchAll()) {
            for (String entry : rule.getMaterials()) {
                Material m = ItemSlotRule.parseMaterial(entry);
                int required = ItemSlotRule.parseAmount(entry);
                if (m == null || counts.getOrDefault(m, 0) < required) return false;
            }
            return true;
        } else {
            for (String entry : rule.getMaterials()) {
                Material m = ItemSlotRule.parseMaterial(entry);
                int required = ItemSlotRule.parseAmount(entry);
                if (m != null && counts.getOrDefault(m, 0) >= required) return true;
            }
            return false;
        }
    }

    public static boolean playerHasHeldOrWornItem(Player player, String materialSpec) {
        if (materialSpec == null || materialSpec.isEmpty()) return true;
        PlayerInventory inv = player.getInventory();
        Map<Material, Integer> counts = new HashMap<>();
        addCount(counts, inv.getItemInMainHand());
        addCount(counts, inv.getItemInOffHand());
        for (ItemStack armor : inv.getArmorContents()) addCount(counts, armor);
        for (String part : materialSpec.split(",")) {
            Material target = ItemSlotRule.parseMaterial(part);
            int required = ItemSlotRule.parseAmount(part);
            if (target != null && counts.getOrDefault(target, 0) >= required) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasInventoryItem(Player player, String materialSpec) {
        if (materialSpec == null || materialSpec.isEmpty()) return true;
        PlayerInventory inv = player.getInventory();
        Map<Material, Integer> counts = new HashMap<>();
        for (ItemStack item : inv.getContents()) addCount(counts, item);
        for (String part : materialSpec.split(",")) {
            Material target = ItemSlotRule.parseMaterial(part);
            int required = ItemSlotRule.parseAmount(part);
            if (target != null && counts.getOrDefault(target, 0) >= required) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMaterial(ItemStack item, Material target) {
        return item != null && item.getType() == target;
    }
}
