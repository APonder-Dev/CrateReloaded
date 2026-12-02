package com.hazebyte.crate.cratereloaded.component.impl;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Which EffectLib effects this server can run. Particle effects use {@code org.bukkit.Particle}, which Minecraft 1.8
 * doesn't have: loading them there fails, so on 1.8 only the effects that never show particles are allowed.
 */
final class ParticleSupport {

    /** Whether this server has {@code org.bukkit.Particle} (1.9+). */
    static final boolean PARTICLES = classExists("org.bukkit.Particle");

    /**
     * EffectLib effects that use no particles and nothing else 1.8 lacks. BigBang is left out (it plays a 1.9+
     * explosion sound), and so is Modified (it wraps another effect, which may use particles).
     */
    private static final Set<String> NO_PARTICLES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("sound", "firework", "jump", "turn", "skyrocket", "bleed")));

    private ParticleSupport() {}

    /** @return whether an effect configured with this {@code class:} can run on this server. */
    static boolean allows(String effectClass) {
        return PARTICLES || NO_PARTICLES.contains(simpleName(effectClass));
    }

    /** {@code Sound}, {@code SoundEffect} and {@code de.slikey.effectlib.effect.SoundEffect} all become "sound". */
    static String simpleName(String effectClass) {
        String name = effectClass.substring(effectClass.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return name.endsWith("effect") && name.length() > "effect".length()
                ? name.substring(0, name.length() - "effect".length())
                : name;
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
