package com.hazebyte.crate.cratereloaded.util.item;

import com.cryptomorin.xseries.profiles.builder.XSkull;
import com.cryptomorin.xseries.profiles.objects.ProfileInputType;
import com.cryptomorin.xseries.profiles.objects.Profileable;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import java.util.UUID;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * Applies and reads base64-encoded skull textures. The textures are stored as a "textures" profile property whose
 * value is the base64-encoded skin payload.
 *
 * <p>On Paper the Paper profile API is used. Spigot and older servers have no profile API (or a different one), so
 * XSeries' XSkull applies the texture there, on every version from 1.8. The Paper code is in {@link PaperProfiles},
 * which is only loaded on servers that have it.</p>
 */
public class HeadTexture {

    private static final String TEXTURES = "textures";

    private static final boolean PAPER_PROFILES = hasPaperProfiles();

    private HeadTexture() {}

    private static boolean hasPaperProfiles() {
        try {
            Class<?> profile = Class.forName("com.destroystokyo.paper.profile.PlayerProfile");
            SkullMeta.class.getMethod("setPlayerProfile", profile);
            Bukkit.class.getMethod("createProfile", UUID.class, String.class);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /**
     * Applies a base64-encoded texture to the given skull meta.
     *
     * @param meta the skull meta to modify
     * @param base64 the base64-encoded value of the "textures" profile property
     * @return the same skull meta, with the texture applied
     */
    public static SkullMeta applyToMeta(@NonNull SkullMeta meta, @NonNull String base64) {
        if (PAPER_PROFILES) {
            PaperProfiles.apply(meta, base64);
        } else {
            XSkull.of(meta)
                    .profile(Profileable.of(ProfileInputType.BASE64, base64))
                    .lenient()
                    .apply();
        }
        return meta;
    }

    /**
     * Reads the base64-encoded texture value from the given skull meta.
     *
     * @param meta the skull meta to read from
     * @return the base64 "textures" value, or {@code null} if the meta has no profile or texture
     */
    public static String fromMeta(@NonNull SkullMeta meta) {
        if (PAPER_PROFILES) {
            return PaperProfiles.read(meta);
        }
        try {
            return Profileable.of(meta).getProfileValue();
        } catch (RuntimeException e) {
            return null; // no profile on this skull
        }
    }

    /** Paper's profile API. Only loaded where {@link #PAPER_PROFILES} is true. */
    private static final class PaperProfiles {

        static void apply(SkullMeta meta, String base64) {
            PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), "");
            profile.setProperty(new ProfileProperty(TEXTURES, base64));
            meta.setPlayerProfile(profile);
        }

        static String read(SkullMeta meta) {
            PlayerProfile profile = meta.getPlayerProfile();
            if (profile == null) {
                return null;
            }
            return profile.getProperties().stream()
                    .filter(property -> TEXTURES.equals(property.getName()))
                    .map(ProfileProperty::getValue)
                    .findFirst()
                    .orElse(null);
        }
    }
}
