package com.hazebyte.crate.cratereloaded.util.item;

import com.cryptomorin.xseries.XPotion;
import com.hazebyte.crate.cratereloaded.util.format.Digits;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.potion.PotionEffectType;

public class Potions {
    private static final Map<String, PotionEffectType> POTIONS = new HashMap<>();

    static {
        put("absorption", "absorption");
        put("blindness", "blindness");
        put("confusion", "nausea");
        put("nausea", "nausea");
        put("resistance", "resistance");
        put("haste", "haste");
        put("fire_resistance", "fire_resistance");
        put("harm", "instant_damage");
        put("instant_damage", "instant_damage");
        put("heal", "instant_health");
        put("instant_health", "instant_health");
        put("health_boost", "health_boost");
        put("hunger", "hunger");
        put("strength", "strength");
        put("invisibility", "invisibility");
        put("jump", "jump_boost");
        put("jump_boost", "jump_boost");
        put("levitation", "levitation");
        put("luck", "luck");
        put("unluck", "unluck");
        put("night_vision", "night_vision");
        put("poison", "poison");
        put("regeneration", "regeneration");
        put("saturation", "saturation");
        put("slowness", "slowness");
        put("fatigue", "mining_fatigue");
        put("mining_fatigue", "mining_fatigue");
        put("slow_falling", "slow_falling");
        put("conduit_power", "conduit_power");
        put("dolphins_grace", "dolphins_grace");
        put("speed", "speed");
        put("water_breath", "water_breathing");
        put("weakness", "weakness");
        put("wither", "wither");

        // Pre-1.20.5 constant names Minecraft renamed; kept so configs written before the rename resolve.
        put("damage_resistance", "resistance");
        put("fast_digging", "haste");
        put("increase_damage", "strength");
        put("slow", "slowness");
        put("slow_digging", "mining_fatigue");
    }

    /**
     * Maps a config alias to the effect with the given name. XSeries knows the modern {@code minecraft:} names and
     * the older Bukkit constants (renamed in 1.20.5) on every version from 1.8, so the same lookup works on any
     * server. Effects this server does not have are skipped.
     */
    private static void put(String name, String key) {
        PotionEffectType type = lookup(key);
        if (type != null) {
            POTIONS.put(name, type);
        }
    }

    /** The server's effect type for a modern or legacy name, or null. */
    private static PotionEffectType lookup(String name) {
        return XPotion.of(name).map(XPotion::getPotionEffectType).orElse(null);
    }

    /** Vanilla potion names for effects whose name differs ("Potion of Swiftness", not "of Speed"). */
    private static final Map<String, String> VANILLA_NAMES = new HashMap<>();

    static {
        VANILLA_NAMES.put("SPEED", "Swiftness");
        VANILLA_NAMES.put("JUMP_BOOST", "Leaping");
        VANILLA_NAMES.put("INSTANT_HEALTH", "Healing");
        VANILLA_NAMES.put("INSTANT_DAMAGE", "Harming");
        VANILLA_NAMES.put("UNLUCK", "Bad Luck");
    }

    /**
     * The name an effect's potion has in game, e.g. "Swiftness" for speed or "Fire Resistance".
     *
     * @return the name, or null if XSeries doesn't know the effect
     */
    public static String displayName(PotionEffectType type) {
        if (type == null) {
            return null;
        }
        XPotion potion;
        try {
            potion = XPotion.of(type);
        } catch (RuntimeException e) {
            return null;
        }
        if (potion == null) {
            return null;
        }
        String vanilla = VANILLA_NAMES.get(potion.name());
        if (vanilla != null) {
            return vanilla;
        }
        StringBuilder name = new StringBuilder();
        for (String word : potion.name().toLowerCase(java.util.Locale.ROOT).split("_")) {
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    public static PotionEffectType getByName(String string) {
        PotionEffectType potionEffectType;
        if (Digits.containsDigit(string)) {
            potionEffectType = PotionEffectType.getById(Integer.parseInt(string));
        } else {
            potionEffectType = PotionEffectType.getByName(string.toUpperCase());
        }

        if (potionEffectType == null) {
            potionEffectType = POTIONS.get(string.toLowerCase());
        }
        if (potionEffectType == null && !Digits.containsDigit(string)) {
            potionEffectType = lookup(string);
        }
        return potionEffectType;
    }
}
