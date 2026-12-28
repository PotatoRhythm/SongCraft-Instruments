package com.stump.songcraft_instruments.mixins.optional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.mob.MobInstrumentPoses;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has layers drawn over a mob's model, such as a drowned's outer skin or a stray's clothing, follow the arms of a mob
 * holding an instrument (see {@link MobInstrumentPoses}), rather than posing their own arms the mob's usual way.
 * <p>Should another mod change the set up call, this is skipped rather than failing.</p>
 */
@Mixin(RenderLayer.class)
public abstract class RenderLayerMixin {

    @Inject(
        method = "coloredCutoutModelCopyLayerRender",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
            shift = At.Shift.AFTER
        ),
        require = 0
    )
    private static <T extends LivingEntity> void songcraft_instruments$poseLayer(
        EntityModel<T> parentModel, EntityModel<T> model, ResourceLocation texture, PoseStack poseStack,
        MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float partialTick, float red, float green, float blue, CallbackInfo ci) {
        MobInstrumentPoses.poseLayer(parentModel, model);
    }
}
