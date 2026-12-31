package com.stump.songcraft_instruments.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public class CustomNoteParticle extends TextureSheetParticle {

    /** How many ticks in a row the particle engine may miss before it's taken to have dropped the particle */
    private static final int MAX_MISSED_TICKS = 3;

    private final SpriteSet sprites;
    private int missedTicks;

    /**
     * dx = RGB (0xRRGGBB)
     * dy = size
     * dz = unused
     */
    protected CustomNoteParticle(ClientLevel level, double x, double y, double z,
                                 double dx, double dy, double dz, SpriteSet sprites) {

        super(level, x, y, z, 0, 0, 0);

        this.sprites = sprites;

        this.friction = 0.85F;
        this.gravity = 0.0F;

        this.xd = 0;
        this.yd = 0.12;
        this.zd = 0;

        this.lifetime = 10;

        this.quadSize = (float) (dy * (0.75 + level.random.nextDouble() * 0.50));

        int color = ((int) dx) & 0xFFFFFF;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        this.setColor(r, g, b);

        this.setSpriteFromAge(sprites);

        NoteParticleRenderer.add(this);
    }

    ClientLevel getLevel() {
        return level;
    }

    /**
     * Counts a tick of the client, undone by the particle engine ticking the particle.
     * @return Whether the engine no longer ticks the particle: it drops particles without removing them
     */
    boolean isDroppedByEngine() {
        return ++missedTicks > MAX_MISSED_TICKS;
    }

    @Override
    public void tick() {
        missedTicks = 0;
        super.tick();
        this.setSpriteFromAge(sprites);
    }

    /**
     * Does nothing, as {@link NoteParticleRenderer} renders these with {@link #renderNote}.
     * <p>The game itself never gets here ({@link #getRenderType}), but other mods may make the particle engine render
     * every type of particle. Porting Lib does, which Create on Fabric includes: its buffer isn't started for this type,
     * so rendering to it would crash the game.</p>
     */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
    }

    void renderNote(VertexConsumer buffer, Camera camera, float partialTick) {
        super.render(buffer, camera, partialTick);
    }

    /**
     * Skipped by the particle engine's rendering, as {@link NoteParticleRenderer} renders these
     * (as {@link ParticleRenderType#PARTICLE_SHEET_OPAQUE}) before water instead
     */
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.NO_RENDER;
    }
}