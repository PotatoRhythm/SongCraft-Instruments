package com.stump.songcraft_instruments.mixins.fabric.client;

import com.stump.songcraft_instruments.fabric.client.ArmPoses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow
    public HumanoidModel.ArmPose rightArmPose;
    @Shadow
    public HumanoidModel.ArmPose leftArmPose;

    @Inject(method = "poseRightArm", at = @At("TAIL"))
    private void songcraft_instruments$poseRightArm(final LivingEntity entity, final CallbackInfo ci) {
        ArmPoses.apply(rightArmPose, (HumanoidModel<?>) (Object) this, entity, HumanoidArm.RIGHT);
    }
    @Inject(method = "poseLeftArm", at = @At("TAIL"))
    private void songcraft_instruments$poseLeftArm(final LivingEntity entity, final CallbackInfo ci) {
        ArmPoses.apply(leftArmPose, (HumanoidModel<?>) (Object) this, entity, HumanoidArm.LEFT);
    }
}
