package com.stump.songcraft_instruments.mixins.optional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.mob.AllayHeldInstruments;
import com.stump.songcraft_instruments.client.mob.VanillaAllayLook;
import com.stump.songcraft_instruments.client.mob.MobInstrumentPoses;
import net.minecraft.client.model.AllayModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has humanoid mobs hold their instruments as players playing them do (see {@link MobInstrumentPoses}).
 * <p>Poses the arms right after the model was set up for the mob, so after the mob's own arm animation,
 * and puts the model back once the mob is drawn. Should another mod change the set up call,
 * this is skipped rather than failing, and mobs just hold instruments like any other item.</p>
 * <p>Also has allays holding an instrument drawn with vanilla's model rather than a resource pack's (see {@link VanillaAllayLook}).</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Shadow
    protected M model;

    /** The renderer's own model, while an allay holding an instrument is drawn with vanilla's */
    @Unique
    private M songcraft_instruments$ownModel;

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD"),
        require = 0
    )
    @SuppressWarnings("unchecked")
    private void songcraft_instruments$useVanillaModel(T entity, float entityYaw, float partialTicks, PoseStack poseStack,
                                                       MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        // Should another mod have cut the last drawing short
        songcraft_instruments$restoreModel();
        // Another mod's own kind of model is left alone, as its renderer may count on it
        if (VanillaAllayLook.isFor(entity) && (model != null) && (model.getClass() == AllayModel.class)) {
            songcraft_instruments$ownModel = model;
            model = (M) (Object) VanillaAllayLook.model();
        }
    }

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
        songcraft_instruments$restoreModel();
    }

    @Unique
    private void songcraft_instruments$restoreModel() {
        if (songcraft_instruments$ownModel != null) {
            model = songcraft_instruments$ownModel;
            songcraft_instruments$ownModel = null;
        }
    }
}
