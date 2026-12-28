package com.stump.songcraft_instruments.particle;

import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

public class ModParticles {
    public static final Registrar<ParticleType<?>> PARTICLES =
            Registrar.create(Registries.PARTICLE_TYPE);

    public static final RegistryEntry<SimpleParticleType> CUSTOM_NOTE =
            PARTICLES.register("custom_note", () -> new SimpleParticleType(false));

    public static void register() {
        PARTICLES.register();
    }
}
