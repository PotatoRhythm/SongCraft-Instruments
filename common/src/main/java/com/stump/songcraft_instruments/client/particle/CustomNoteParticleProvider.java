package com.stump.songcraft_instruments.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class CustomNoteParticleProvider implements ParticleProvider<SimpleParticleType> {

    private final SpriteSet sprites;

    public CustomNoteParticleProvider(SpriteSet sprites) {
        this.sprites = sprites;
    }

    @Nullable
    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                   double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        return new CustomNoteParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
    }
}