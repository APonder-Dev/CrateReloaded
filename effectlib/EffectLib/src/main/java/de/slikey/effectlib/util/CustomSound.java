package de.slikey.effectlib.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

import org.bukkit.Sound;
import org.bukkit.Location;

import com.cryptomorin.xseries.XSound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class CustomSound {
    // Sound is an enum up to Minecraft 1.21.2 and an interface from 1.21.3 (valueOf and name() stay, deprecated).
    // Code compiled against one calls the other the wrong way, so these go through method handles, which work
    // with both. This lets one jar built against an older API run on newer servers.
    private static final MethodHandle SOUND_VALUE_OF = soundHandle(true);
    private static final MethodHandle SOUND_NAME = soundHandle(false);

    private static MethodHandle soundHandle(boolean valueOf) {
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            return valueOf
                    ? lookup.findStatic(Sound.class, "valueOf", MethodType.methodType(Sound.class, String.class))
                    : lookup.findVirtual(Sound.class, "name", MethodType.methodType(String.class));
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /**
     * {@code Sound.valueOf(name)}: the sound, or null if there is none by that name. Names from another version
     * (crate files use modern names such as {@code ENTITY_BAT_TAKEOFF}, which 1.8 - 1.12 call {@code BAT_TAKEOFF})
     * are translated by XSeries.
     */
    private static Sound soundValueOf(String name) {
        if (SOUND_VALUE_OF != null) {
            try {
                Sound sound = (Sound) SOUND_VALUE_OF.invoke(name);
                if (sound != null) {
                    return sound;
                }
            } catch (Throwable e) {
                // IllegalArgumentException: no such sound on this server; try the cross-version name below
            }
        }
        try {
            return XSound.of(name).map(XSound::get).orElse(null);
        } catch (Throwable e) {
            return null; // XSeries not present (EffectLib used on its own)
        }
    }

    /** {@code sound.name()}, or its string form if that isn't available. */
    private static String soundName(Sound sound) {
        if (SOUND_NAME != null) {
            try {
                return (String) SOUND_NAME.invoke(sound);
            } catch (Throwable ignored) {
                // fall through
            }
        }
        return String.valueOf(sound);
    }

    private static boolean initializedReflection;
    private static Method player_playCustomSoundMethod;
    private static Method player_stopSoundMethod;
    private static Method player_stopCustomSoundMethod;

    private Sound sound;
    private String customSound;
    private float volume = 1.0f;
    private float pitch = 1.0f;
    private int range = 0;

    public CustomSound(Sound sound) {
        this.sound = sound;
        this.customSound = null;
    }

    /**
     * Format: <soundName>,<volume>,<pitch>,<range>
     */
    public CustomSound(String key) {
        if (key != null && key.length() > 0) {
            String[] pieces = key.split(",");
            String soundName = pieces[0];

            if (soundName.indexOf('.') < 0) {
                try {
                    sound = soundValueOf(soundName.toUpperCase());
                } catch (Exception ex) {
                    sound = null;
                }
                if (sound == null) {
                    customSound = soundName;
                }
            } else {
                customSound = soundName;
            }

            if (pieces.length > 1) {
                try {
                    volume = Float.parseFloat(pieces[1]);
                } catch (Exception ex) {
                    volume = 1;
                }
            }

            if (pieces.length > 2) {
                try {
                    pitch = Float.parseFloat(pieces[2]);
                } catch (Exception ex) {
                    pitch = 1;
                }
            }

            if (pieces.length > 3) {
                try {
                    range = Integer.parseInt(pieces[3]);
                } catch (Exception ex) {
                    range = 0;
                }
            }
        }
    }

    private static void initializeReflection(Logger logger) {
        if (!initializedReflection) {
            initializedReflection = true;

            try {
                player_playCustomSoundMethod = Player.class.getMethod("playSound", Location.class, String.class, Float.TYPE, Float.TYPE);
            } catch (Exception ex) {
				if (logger != null) logger.warning("Failed to bind to custom sound method");
            }

            try {
                player_stopCustomSoundMethod = Player.class.getMethod("stopSound", String.class);
            } catch (Exception ex) {
				if (logger != null) logger.warning("Failed to bind to stop custom sound method");
            }

            try {
                player_stopSoundMethod = Player.class.getMethod("stopSound", Sound.class);
            } catch (Exception ex) {
				if (logger != null) logger.warning("Failed to bind to stop sound method");
            }
        }
    }

    public boolean isCustom() {
        return sound == null;
    }

    public String getCustomSound() {
        return customSound;
    }

    public Sound getSound() {
        return sound;
    }

    public float getVolume() {
        return volume;
    }

    public float getPitch() {
        return pitch;
    }

    public void setVolume(float volume) {
        this.volume = volume;
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
    }

    public void stop(Player player) {
		if (sound != null) stopSound(null, player, sound);
		if (customSound != null && !customSound.isEmpty()) stopSound(null, player, customSound);
    }

    public int hashCode() {
        // Cast: Sound is an enum before 1.21.3 and an interface after; Object.hashCode works with both.
        return (sound == null ? 0 : ((Object) sound).hashCode()) + 31 * (Float.floatToIntBits(pitch) + 31 * Float.floatToIntBits(volume));
    }

    public boolean equals(Object other) {
        if (!(other instanceof CustomSound)) return false;

        CustomSound otherEffect = (CustomSound) other;
        return sound != otherEffect.sound || pitch != otherEffect.pitch || volume != otherEffect.volume;
    }

    public int getRange() {
        return range;
    }

    public void play(Plugin plugin, Location sourceLocation) {
        play(plugin, plugin == null ? null : plugin.getLogger(), sourceLocation);
    }

    public void play(Logger logger, Location sourceLocation, Collection<Player> players) {
        play(logger, sourceLocation, players, true, true);
    }

    public void play(Logger logger, Location sourceLocation, Collection<Player> players, boolean playBuiltin, boolean playCustom) {
        for (Player player : players) {
            if (playCustom && customSound != null) {
                try {
                    playCustomSound(logger, player, sourceLocation, customSound, volume, pitch);
                } catch (Exception ex) {
                    if (logger != null) logger.warning("Failed to play custom sound: " + customSound);
                }
            }
            if (playBuiltin && sound != null) {
                try {
                    player.playSound(sourceLocation, sound, volume, pitch);
                } catch (Exception ex) {
                    if (logger != null) logger.warning("Failed to play sound: " + sound);
                }
            }
        }
    }

    public void play(Plugin plugin, Logger logger, Location sourceLocation) {
        play(plugin, logger, sourceLocation, null);
    }

    public void play(Plugin plugin, Logger logger, Location sourceLocation, Collection<Player> players) {
        if (sourceLocation == null || plugin == null) return;

        // Special-case for legacy behavior of using builtin sound method use
        boolean playBuiltin = range > 0 || players != null;
        if (players == null) {
            if (!playBuiltin) {
                // This is here to match the previous behavior when range = 0, which falls back to the native
                // sound play method
                if (sourceLocation.getWorld() != null){
                    sourceLocation.getWorld().playSound(sourceLocation, sound, volume, pitch);
                }
            }

            players = new ArrayList<>();
            int range = this.range;
            if (range <= 0) range = (int) (volume > 1.0 ? (16.0 * volume) : 16.0);
            int rangeSquared = range * range;
            Collection<? extends Player> allPlayers = plugin.getServer().getOnlinePlayers();
            for (Player player : allPlayers) {
                Location location = player.getLocation();
                if (location.getWorld() != null) {
                    if (location.getWorld().equals(sourceLocation.getWorld()) && location.distanceSquared(sourceLocation) <= rangeSquared) {
                        players.add(player);
                    }
                }
            }
        }

        play(logger, sourceLocation, players, playBuiltin, true);
    }

    public void play(Plugin plugin, Entity entity) {
        play(plugin, plugin == null ? null : plugin.getLogger(), entity);
    }

    public void play(Plugin plugin, Logger logger, Entity entity) {
        if (entity == null || plugin == null) return;

        Location sourceLocation = entity.getLocation();
        if (customSound != null) {
            try {
                if (range > 0) {
                    int rangeSquared = range * range;
                    Collection<? extends Player> players = plugin.getServer().getOnlinePlayers();
                    for (Player player : players) {
                        Location location = player.getLocation();
                        if (location.getWorld() != null) {
                            if (location.getWorld().equals(sourceLocation.getWorld()) && location.distanceSquared(sourceLocation) <= rangeSquared) {
                                // player.playSound(sourceLocation, customSound, volume, pitch);
                                playCustomSound(logger, player, sourceLocation, customSound, volume, pitch);
                            }
                        }
                    }
                } else if (entity instanceof Player) {
                    Player player = (Player) entity;
                    // player.playSound(sourceLocation, customSound, volume, pitch);
                    playCustomSound(logger, player, sourceLocation, customSound, volume, pitch);

                }
            } catch (Exception ex) {
                if (logger != null) logger.warning("Failed to play custom sound: " + customSound);
            }
        }

        if (sound != null) {
            try {
                if (entity instanceof Player && range <= 0) {
                    Player player = (Player) entity;
                    player.playSound(sourceLocation, sound, volume, pitch);
                } else if (range > 0 && sourceLocation.getWorld() != null) {
                    sourceLocation.getWorld().playSound(sourceLocation, sound, volume, pitch);
                }
            } catch (Exception ex) {
                if (logger != null) logger.warning("Failed to play sound: " + sound);
            }
        }
    }

    public void setRange(int range) {
        this.range = range;
    }

    public String toString() {
        String soundName = sound == null ? customSound : soundName(sound);
		if (soundName == null) return "";
        return soundName + "," + volume + "," + pitch + "," + range;
    }

    public static void stopSound(Logger logger, Player player, String sound) {
        initializeReflection(logger);
        if (player_stopCustomSoundMethod == null) return;
        try {
            player_stopCustomSoundMethod.invoke(player, sound);
        } catch (Exception ex) {
            if (logger != null) logger.log(Level.WARNING, "Failed to stop custom sound: " + sound, ex);
        }
    }

    public static void stopSound(Logger logger, Player player, Sound sound) {
        initializeReflection(logger);
        if (player_stopSoundMethod == null) return;
        try {
            player_stopSoundMethod.invoke(player, sound);
        } catch (Exception ex) {
            if (logger != null) logger.log(Level.WARNING, "Failed to stop sound: " + sound, ex);
        }
    }

    public static void playCustomSound(Logger logger, Player player, Location location, String sound, float volume, float pitch) {
        initializeReflection(logger);
        if (player_playCustomSoundMethod == null) return;
        try {
            player_playCustomSoundMethod.invoke(player, location, sound, volume, pitch);
        } catch (Exception ex) {
            if (logger != null) logger.log(Level.WARNING, "Failed to play custom sound: " + sound, ex);
        }
    }

}
