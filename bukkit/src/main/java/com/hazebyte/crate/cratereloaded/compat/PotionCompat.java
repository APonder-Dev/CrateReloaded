package com.hazebyte.crate.cratereloaded.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collection;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

/**
 * Potion API differences between Minecraft versions, from 1.8 to 26.x.
 *
 * <ul>
 *   <li>1.8: no {@link PotionData}, no splash or lingering potion items. A potion's base type, level, splash and
 *       extended flags are the item's damage value, which the legacy {@code Potion} class reads and writes.
 *   <li>1.9 - 1.20.4: the base potion is {@link PotionData} on the {@link PotionMeta}.
 *   <li>1.20.2+: {@code PotionMeta#setBasePotionType}; 1.20.5 renamed several {@link PotionType} constants
 *       ({@code SPEED} became {@code SWIFTNESS} and so on) and moved the long/strong variants into their own
 *       types ({@code LONG_SWIFTNESS}, {@code STRONG_SWIFTNESS}).
 * </ul>
 *
 * <p>Lookups go by name and the newer methods are found once at class load. Code that uses a class some versions
 * lack is in a nested class that is only loaded on versions that have it, so the same bytecode runs on all of
 * them.
 */
public final class PotionCompat {

    /** {@code PotionMeta#setBasePotionType(PotionType)}, or {@code null} before 1.20.2. */
    private static final MethodHandle SET_BASE_POTION_TYPE = findSetBasePotionType();

    /** Whether {@link PotionData} exists (1.9+). Without it the server stores potions as damage values (1.8). */
    private static final boolean POTION_DATA = classExists("org.bukkit.potion.PotionData");

    /** The splash potion item, or null before 1.9 (a splash potion is then a {@code POTION} with a flag). */
    public static final Material SPLASH_POTION = Material.matchMaterial("SPLASH_POTION");

    /** The lingering potion item, or null before 1.9. */
    public static final Material LINGERING_POTION = Material.matchMaterial("LINGERING_POTION");

    private PotionCompat() {}

    private static MethodHandle findSetBasePotionType() {
        try {
            return MethodHandles.publicLookup()
                    .findVirtual(
                            PotionMeta.class, "setBasePotionType", MethodType.methodType(void.class, PotionType.class));
        } catch (NoSuchMethodException | IllegalAccessException e) {
            return null;
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** @return whether this server has the 1.20.2+ base potion type API. */
    public static boolean hasBasePotionType() {
        return SET_BASE_POTION_TYPE != null;
    }

    /** @return whether potions are stored as damage values (1.8), so the {@code *Legacy} methods apply. */
    public static boolean isLegacy() {
        return !POTION_DATA && SET_BASE_POTION_TYPE == null;
    }

    /** @return whether the item is a splash potion, on any version. */
    public static boolean isSplash(ItemStack item) {
        if (item == null) {
            return false;
        }
        if (SPLASH_POTION != null) {
            return item.getType() == SPLASH_POTION;
        }
        return item.getType() == Material.POTION && LegacyPotions.isSplash(item);
    }

    /**
     * Returns the first {@link PotionType} constant that exists on this server.
     *
     * @param names candidate constant names, modern name first
     * @return the matching type, or {@code null} if none exists
     */
    public static PotionType type(String... names) {
        for (String name : names) {
            try {
                return PotionType.valueOf(name);
            } catch (IllegalArgumentException ignored) {
                // Try the next candidate.
            }
        }
        return null;
    }

    /**
     * Sets the base potion of {@code meta}. On 1.8 the base potion is the item's damage value instead: use
     * {@link #applyLegacy} or {@link #toItemStackLegacy} there; this method then leaves the meta unchanged.
     *
     * @param meta the meta to change
     * @param type the unmodified base type, e.g. {@code SWIFTNESS}
     * @param extended whether the long-duration variant is wanted
     * @param upgraded whether the level II variant is wanted
     */
    public static void setBase(PotionMeta meta, PotionType type, boolean extended, boolean upgraded) {
        if (SET_BASE_POTION_TYPE == null) {
            if (POTION_DATA) {
                PotionDataApi.setBase(meta, type, extended, upgraded);
            }
            return;
        }
        PotionType resolved = type;
        if (upgraded) {
            PotionType strong = type("STRONG_" + type.name());
            resolved = strong != null ? strong : type;
        } else if (extended) {
            PotionType lng = type("LONG_" + type.name());
            resolved = lng != null ? lng : type;
        }
        try {
            SET_BASE_POTION_TYPE.invoke(meta, resolved);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("setBasePotionType failed", e);
        }
    }

    /**
     * The base potion of a vanilla potion item (the type it was brewed as, not custom effects), on any version.
     *
     * @return the base potion, or {@code null} for water, awkward, mundane and other potions without an effect
     */
    public static BasePotion base(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof PotionMeta)) {
            return null;
        }
        BasePotion base = POTION_DATA ? PotionDataApi.base((PotionMeta) item.getItemMeta()) : LegacyPotions.base(item);
        return base == null || base.getEffectType() == null ? null : base;
    }

    /** 1.8: a potion item with the given base potion, encoded in its damage value. */
    public static ItemStack toItemStackLegacy(
            PotionType type, int level, boolean splash, boolean extended, int amount) {
        return LegacyPotions.toItemStack(type, level, splash, extended, amount);
    }

    /** 1.8: sets the item's damage value to the given base potion. */
    public static void applyLegacy(ItemStack item, PotionType type, int level, boolean splash, boolean extended) {
        LegacyPotions.apply(item, type, level, splash, extended);
    }

    /** 1.8: the effects the given base potion gives. */
    public static Collection<PotionEffect> effectsLegacy(PotionType type, int level, boolean extended) {
        return LegacyPotions.effects(type, level, extended);
    }

    /** A vanilla potion's base: its effect, whether it is level II and whether it lasts longer. */
    public static final class BasePotion {
        private final PotionEffectType effectType;
        private final boolean upgraded;
        private final boolean extended;

        BasePotion(PotionEffectType effectType, boolean upgraded, boolean extended) {
            this.effectType = effectType;
            this.upgraded = upgraded;
            this.extended = extended;
        }

        public PotionEffectType getEffectType() {
            return effectType;
        }

        public boolean isUpgraded() {
            return upgraded;
        }

        public boolean isExtended() {
            return extended;
        }
    }

    /** 1.9+: {@link PotionData}. Only loaded where it exists. */
    private static final class PotionDataApi {

        static void setBase(PotionMeta meta, PotionType type, boolean extended, boolean upgraded) {
            meta.setBasePotionData(new PotionData(type, extended, upgraded));
        }

        static BasePotion base(PotionMeta meta) {
            PotionData data = meta.getBasePotionData();
            if (data == null || data.getType() == null) {
                return null;
            }
            return new BasePotion(data.getType().getEffectType(), data.isUpgraded(), data.isExtended());
        }
    }

    /**
     * 1.8: the legacy {@code org.bukkit.potion.Potion} class, which keeps the base potion in the damage value. It
     * was removed from newer APIs, so it is reached by reflection (the source then compiles for every build family);
     * only 1.8 servers use this path.
     */
    private static final class LegacyPotions {

        private static final Class<?> POTION = legacyPotionClass();

        private static Class<?> legacyPotionClass() {
            try {
                return Class.forName("org.bukkit.potion.Potion");
            } catch (ClassNotFoundException | LinkageError e) {
                return null;
            }
        }

        static ItemStack toItemStack(PotionType type, int level, boolean splash, boolean extended, int amount) {
            return (ItemStack)
                    call(potion(type, level, splash, extended), "toItemStack", new Class<?>[] {int.class}, amount);
        }

        static void apply(ItemStack item, PotionType type, int level, boolean splash, boolean extended) {
            call(potion(type, level, splash, extended), "apply", new Class<?>[] {ItemStack.class}, item);
        }

        @SuppressWarnings("unchecked")
        static Collection<PotionEffect> effects(PotionType type, int level, boolean extended) {
            return (Collection<PotionEffect>) call(potion(type, level, false, extended), "getEffects", new Class<?>[0]);
        }

        static boolean isSplash(ItemStack item) {
            Object potion = fromItemStack(item);
            return potion != null && (Boolean) call(potion, "isSplash", new Class<?>[0]);
        }

        static BasePotion base(ItemStack item) {
            Object potion = fromItemStack(item);
            if (potion == null) {
                return null;
            }
            PotionType type = (PotionType) call(potion, "getType", new Class<?>[0]);
            if (type == null) {
                return null;
            }
            int level = (Integer) call(potion, "getLevel", new Class<?>[0]);
            boolean extended = (Boolean) call(potion, "hasExtendedDuration", new Class<?>[0]);
            return new BasePotion(type.getEffectType(), level > 1, extended);
        }

        private static Object potion(PotionType type, int level, boolean splash, boolean extended) {
            try {
                Object potion =
                        POTION.getConstructor(PotionType.class, int.class).newInstance(type, Math.max(1, level));
                call(potion, "setSplash", new Class<?>[] {boolean.class}, splash);
                if (extended && !type.isInstant()) {
                    call(potion, "setHasExtendedDuration", new Class<?>[] {boolean.class}, true);
                }
                return potion;
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("Legacy potion API unavailable", e);
            }
        }

        /** {@code Potion.fromItemStack(item)}, or null for damage values it can't read (water bottle and others). */
        private static Object fromItemStack(ItemStack item) {
            try {
                return POTION.getMethod("fromItemStack", ItemStack.class).invoke(null, item);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }

        private static Object call(Object target, String method, Class<?>[] types, Object... args) {
            try {
                return POTION.getMethod(method, types).invoke(target, args);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Legacy potion API unavailable: " + method, e);
            }
        }
    }
}
