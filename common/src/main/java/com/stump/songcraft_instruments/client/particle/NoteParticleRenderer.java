package com.stump.songcraft_instruments.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders note particles before water and other translucent blocks, rather than after them as particles are.
 * <p>Water writes depth, so particles drawn after it are hidden behind its surface: notes played underwater
 * could only be seen from underwater (except on Fabulous graphics). Drawn first, water is drawn over them
 * as over anything else underwater.</p>
 * <p>Note particles are ticked by the particle engine as usual, but skipped by its rendering
 * ({@link ParticleRenderType#NO_RENDER}).</p>
 */
public final class NoteParticleRenderer {
    private static final List<CustomNoteParticle> PARTICLES = new ArrayList<>();

    private NoteParticleRenderer() {
    }

    static void add(CustomNoteParticle particle) {
        PARTICLES.add(particle);
    }

    /**
     * Called at the end of every tick of the client, as nothing is rendered after leaving a world: the particles
     * would keep it in memory while the next one loads.
     * <p>Also forgets the particles the engine dropped without removing them, as it does when resources are reloaded:
     * never ticked again, they would stay in place forever.</p>
     */
    public static void onClientTick() {
        removeGone();
        // The engine doesn't tick particles while the game is paused
        if (!Minecraft.getInstance().isPaused())
            PARTICLES.removeIf(CustomNoteParticle::isDroppedByEngine);
    }

    /**
     * Forgets the particles removed by the engine, or left behind in another level (e.g. on changing dimension)
     */
    private static void removeGone() {
        final Level level = Minecraft.getInstance().level;
        PARTICLES.removeIf((particle) -> !particle.isAlive() || (particle.getLevel() != level));
    }

    /**
     * Called right after the level's block entities were rendered
     */
    public static void render(final PoseStack poseStack, final Camera camera, final Frustum frustum, final float partialTick) {
        final Minecraft minecraft = Minecraft.getInstance();
        removeGone();
        if (PARTICLES.isEmpty())
            return;

        final LightTexture lightTexture = minecraft.gameRenderer.lightTexture();

        // As ParticleEngine#render does
        lightTexture.turnOnLightLayer();
        RenderSystem.enableDepthTest();
        final PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(poseStack.last().pose());
        RenderSystem.applyModelViewMatrix();

        RenderSystem.setShader(GameRenderer::getParticleShader);
        final Tesselator tesselator = Tesselator.getInstance();
        final BufferBuilder buffer = tesselator.getBuilder();
        ParticleRenderType.PARTICLE_SHEET_OPAQUE.begin(buffer, minecraft.getTextureManager());

        for (final CustomNoteParticle particle : PARTICLES) {
            if (!frustum.isVisible(particle.getBoundingBox()))
                continue;
            particle.renderNote(buffer, camera, partialTick);
        }

        ParticleRenderType.PARTICLE_SHEET_OPAQUE.end(tesselator);

        modelView.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        lightTexture.turnOffLightLayer();
    }
}
