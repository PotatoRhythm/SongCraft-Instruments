package com.stump.songcraft_instruments.client.platform;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * Poses the arms of a model for an {@link HumanoidModel.ArmPose arm pose} of the mod
 */
@FunctionalInterface
public interface ArmPoseTransformer {
    /**
     * @param arm The arm that has the pose
     */
    void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm);
}
