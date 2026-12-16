package com.kingleo.ultimateblockanimation.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;

/**
 * Dynamically catalogs ALL particles registered in Paper 1.21.11+ (plus future versions)
 * with intuitive unique-style Material icons and browsable categories.
 */
public final class ParticleCatalog {

    public enum Category {
        ALL("All Particles", Material.NETHER_STAR),
        FIRE_MAGIC("Fire, Magic & Portal", Material.BLAZE_POWDER),
        NATURE("Nature, Water & Weather", Material.CHERRY_LEAVES),
        COMBAT("Combat, Sculk & Trial", Material.DIAMOND_SWORD),
        COLOR_DUST("Dust, Notes & Glow", Material.REDSTONE),
        MISC("Mobs, Smoke & Misc", Material.FIREWORK_ROCKET);

        private final String displayName;
        private final Material icon;

        Category(String displayName, Material icon) {
            this.displayName = displayName;
            this.icon = icon;
        }

        public String getDisplayName() { return displayName; }
        public Material getIcon() { return icon; }
    }

    public record ParticleEntry(String key, String displayName, Material icon, Category category) {
    }

    private static List<ParticleEntry> cachedEntries;

    private ParticleCatalog() {
    }

    public static List<ParticleEntry> getAll() {
        if (cachedEntries != null) {
            return cachedEntries;
        }
        List<ParticleEntry> list = new ArrayList<>();
        for (Particle p : Registry.PARTICLE_TYPE) {
            NamespacedKey ns = Registry.PARTICLE_TYPE.getKey(p);
            if (ns == null) continue;
            String key = ns.getKey();
            list.add(new ParticleEntry(key, formatName(key), pickIcon(key), pickCategory(key)));
        }
        list.sort(Comparator.comparing(ParticleEntry::key));
        cachedEntries = list;
        return cachedEntries;
    }

    public static List<ParticleEntry> getByCategory(Category category) {
        if (category == null || category == Category.ALL) {
            return getAll();
        }
        List<ParticleEntry> out = new ArrayList<>();
        for (ParticleEntry e : getAll()) {
            if (e.category() == category) {
                out.add(e);
            }
        }
        return out;
    }

    public static Material iconForKey(String key) {
        return pickIcon(key == null ? "" : key.toLowerCase());
    }

    public static String formatName(String key) {
        if (key == null || key.isEmpty()) return "Flame";
        String[] parts = key.replace("minecraft:", "").split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    private static Category pickCategory(String k) {
        if (k.contains("flame") || k.contains("lava") || k.contains("fire") || k.contains("soul")
                || k.contains("portal") || k.contains("enchant") || k.contains("witch") || k.contains("dragon")
                || k.contains("end_rod") || k.contains("totem") || k.contains("reverse_portal") || k.contains("nautilus")
                || k.contains("flash")) {
            return Category.FIRE_MAGIC;
        }
        if (k.contains("water") || k.contains("rain") || k.contains("bubble") || k.contains("splash")
                || k.contains("drip") || k.contains("snow") || k.contains("cherry") || k.contains("leaf")
                || k.contains("leaves") || k.contains("spore") || k.contains("mycelium") || k.contains("composter")
                || k.contains("honey") || k.contains("nectar") || k.contains("ash") || k.contains("falling")
                || k.contains("cloud") || k.contains("firefly") || k.contains("pale_oak")) {
            return Category.NATURE;
        }
        if (k.contains("crit") || k.contains("sweep") || k.contains("damage") || k.contains("explosion")
                || k.contains("sonic") || k.contains("sculk") || k.contains("shriek") || k.contains("vibration")
                || k.contains("trial") || k.contains("ominous") || k.contains("raid") || k.contains("gust")
                || k.contains("wind") || k.contains("vault") || k.contains("cobweb") || k.contains("infested")
                || k.contains("oozing") || k.contains("weaving")) {
            return Category.COMBAT;
        }
        if (k.contains("dust") || k.contains("note") || k.contains("glow") || k.contains("spark")
                || k.contains("wax") || k.contains("scrape") || k.contains("effect") || k.contains("trail")
                || k.contains("heart") || k.contains("happy")) {
            return Category.COLOR_DUST;
        }
        return Category.MISC;
    }

    private static Material pickIcon(String k) {
        if (k.contains("soul_fire")) return Material.SOUL_TORCH;
        if (k.contains("soul")) return Material.SOUL_LANTERN;
        if (k.contains("flame") || k.contains("copper_fire")) return Material.BLAZE_POWDER;
        if (k.contains("lava")) return Material.LAVA_BUCKET;
        if (k.contains("campfire")) return Material.CAMPFIRE;
        if (k.contains("smoke")) return Material.COAL;
        if (k.contains("ash")) return Material.BASALT;
        if (k.contains("portal")) return Material.OBSIDIAN;
        if (k.contains("enchant")) return Material.ENCHANTING_TABLE;
        if (k.contains("end_rod")) return Material.END_ROD;
        if (k.contains("dragon")) return Material.DRAGON_BREATH;
        if (k.contains("witch")) return Material.BREWING_STAND;
        if (k.contains("totem")) return Material.TOTEM_OF_UNDYING;
        if (k.contains("heart") || k.contains("damage_indicator")) return Material.GOLDEN_APPLE;
        if (k.contains("angry")) return Material.MAGMA_CREAM;
        if (k.contains("happy")) return Material.EMERALD;
        if (k.contains("note")) return Material.NOTE_BLOCK;
        if (k.contains("dust_color_transition")) return Material.AMETHYST_SHARD;
        if (k.contains("dust_pillar") || k.contains("dust_plume")) return Material.SAND;
        if (k.contains("dust")) return Material.REDSTONE;
        if (k.contains("cherry")) return Material.CHERRY_LEAVES;
        if (k.contains("pale_oak")) return Material.PALE_OAK_LEAVES;
        if (k.contains("leaves") || k.contains("leaf")) return Material.OAK_LEAVES;
        if (k.contains("spore")) return Material.SPORE_BLOSSOM;
        if (k.contains("firefly")) return Material.GLOW_BERRIES;
        if (k.contains("snow")) return Material.SNOWBALL;
        if (k.contains("water") || k.contains("splash") || k.contains("rain")) return Material.WATER_BUCKET;
        if (k.contains("bubble")) return Material.HEART_OF_THE_SEA;
        if (k.contains("fishing")) return Material.FISHING_ROD;
        if (k.contains("honey") || k.contains("nectar")) return Material.HONEY_BOTTLE;
        if (k.contains("obsidian_tear")) return Material.CRYING_OBSIDIAN;
        if (k.contains("drip")) return Material.POINTED_DRIPSTONE;
        if (k.contains("slime") || k.contains("oozing")) return Material.SLIME_BALL;
        if (k.contains("cobweb") || k.contains("weaving")) return Material.COBWEB;
        if (k.contains("infested")) return Material.INFESTED_STONE;
        if (k.contains("sculk")) return Material.SCULK_CATALYST;
        if (k.contains("shriek")) return Material.SCULK_SHRIEKER;
        if (k.contains("vibration")) return Material.SCULK_SENSOR;
        if (k.contains("sonic")) return Material.ECHO_SHARD;
        if (k.contains("trial") || k.contains("ominous")) return Material.TRIAL_KEY;
        if (k.contains("vault")) return Material.VAULT;
        if (k.contains("raid")) return Material.OMINOUS_BOTTLE;
        if (k.contains("gust") || k.contains("wind")) return Material.WIND_CHARGE;
        if (k.contains("explosion")) return Material.TNT;
        if (k.contains("crit")) return Material.DIAMOND_SWORD;
        if (k.contains("sweep")) return Material.IRON_SWORD;
        if (k.contains("firework")) return Material.FIREWORK_ROCKET;
        if (k.contains("flash")) return Material.GLOWSTONE;
        if (k.contains("glow")) return Material.GLOW_INK_SAC;
        if (k.contains("squid") || k.contains("ink")) return Material.INK_SAC;
        if (k.contains("wax")) return Material.HONEYCOMB;
        if (k.contains("scrape")) return Material.DIAMOND_AXE;
        if (k.contains("electric")) return Material.LIGHTNING_ROD;
        if (k.contains("nautilus")) return Material.NAUTILUS_SHELL;
        if (k.contains("dolphin")) return Material.PRISMARINE_CRYSTALS;
        if (k.contains("composter")) return Material.BONE_MEAL;
        if (k.contains("mycelium")) return Material.MYCELIUM;
        if (k.contains("cloud")) return Material.WHITE_WOOL;
        if (k.contains("sneeze")) return Material.BAMBOO;
        if (k.contains("egg")) return Material.EGG;
        if (k.contains("elder_guardian")) return Material.PRISMARINE_SHARD;
        if (k.contains("block") || k.contains("crumble")) return Material.STONE;
        if (k.contains("item")) return Material.CHEST;
        if (k.contains("effect") || k.contains("spell")) return Material.POTION;
        if (k.contains("trail")) return Material.SPECTRAL_ARROW;
        return Material.FIREWORK_STAR;
    }
}
