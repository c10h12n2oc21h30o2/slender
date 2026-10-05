package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Color;
import org.bukkit.Particle;
import org.junit.jupiter.api.Test;

/** Revisión final 1: FLASH pide un Color en Paper 26.3; sin él, Lumos lanzaba una excepción. */
class ParticlesTest {
    @Test
    void dataTypedParticlesGetDefaultData() {
        assertEquals(Color.class, Particle.FLASH.getDataType());
        assertTrue(Particles.defaultData(Particle.FLASH) instanceof Color);
        assertNull(Particles.defaultData(Particle.END_ROD));
        for (Particle p : new Particle[]{Particle.CLOUD, Particle.CRIT, Particle.END_ROD, Particle.FLAME, Particle.FLASH,
            Particle.HAPPY_VILLAGER, Particle.LARGE_SMOKE, Particle.SOUL_FIRE_FLAME, Particle.SQUID_INK, Particle.WAX_ON}) {
            Object d = Particles.defaultData(p);
            assertTrue(p.getDataType() == Void.class ? d == null : p.getDataType().isInstance(d), p.name());
        }
    }
}
