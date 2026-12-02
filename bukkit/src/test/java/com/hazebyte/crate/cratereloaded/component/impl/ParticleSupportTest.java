package com.hazebyte.crate.cratereloaded.component.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** On 1.8 only particle-free effects run; this checks how effect class names from crate files are matched. */
class ParticleSupportTest {

    @Test
    void simpleName_acceptsEveryWayConfigsNameAnEffect() {
        Assertions.assertEquals("sound", ParticleSupport.simpleName("Sound"));
        Assertions.assertEquals("sound", ParticleSupport.simpleName("SoundEffect"));
        Assertions.assertEquals("sound", ParticleSupport.simpleName("de.slikey.effectlib.effect.SoundEffect"));
        Assertions.assertEquals("skyrocket", ParticleSupport.simpleName("SkyRocket"));
        Assertions.assertEquals("effect", ParticleSupport.simpleName("Effect"));
    }

    @Test
    void everyEffectIsAllowedWhenTheServerHasParticles() {
        Assertions.assertTrue(ParticleSupport.PARTICLES, "the test APIs (1.21 / 26.x) have org.bukkit.Particle");
        Assertions.assertTrue(ParticleSupport.allows("Helix"));
        Assertions.assertTrue(ParticleSupport.allows("Sound"));
    }
}
