package com.stump.songcraft_instruments.mixins.optional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.AllayHeldInstruments;
import com.stump.songcraft_instruments.client.MobInstrumentPoses;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has humanoid mobs hold their instruments as players playing them do (see {@link MobInstrumentPoses}).
 * <p>Poses the arms right after the model was set up for the mob, so after the mob's own arm animation,
 * and puts the model back once the mob is drawn. Should another mod change the set up call,
 * this is skipped rather than failing, and mobs just hold instruments like any other item.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Shadow
    protected M model;

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
            shift = At.Shift.AFTER
        ),
        require = 0
    )
    private void songcraft_instruments$poseMobInstrument(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                                        MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        MobInstrumentPoses.pose(model, entity);
        AllayHeldInstruments.poseArms(model, entity);
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("RETURN"),
        require = 0
    )
    private void songcraft_instruments$restorePose(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                                  MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        MobInstrumentPoses.restore();
    }
}
