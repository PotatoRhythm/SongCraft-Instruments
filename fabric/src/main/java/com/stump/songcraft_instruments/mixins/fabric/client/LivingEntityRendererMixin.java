package com.stump.songcraft_instruments.mixins.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.ClientHooks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    // Past the start of the method, where other mods may skip drawing the entity
    @Inject(method = RENDER, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0))
    private void songcraft_instruments$preRender(final LivingEntity entity, final float yaw, final float partialTick,
                                                 final PoseStack poseStack, final MultiBufferSource buffer, final int light,
                                                 final CallbackInfo ci) {
        ClientHooks.onPreRenderLiving(entity);
    }
    @Inject(method = RENDER, at = @At("RETURN"))
    private void songcraft_instruments$postRender(final LivingEntity entity, final float yaw, final float partialTick,
                                                  final PoseStack poseStack, final MultiBufferSource buffer, final int light,
                                                  final CallbackInfo ci) {
        ClientHooks.onPostRenderLiving();
    }
}
