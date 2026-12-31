package com.stump.songcraft_instruments.client.animation.pose;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * What the poses of players holding instruments have in common
 */
public abstract class ArmPoses {

    /** Points the given arm from its shoulder towards the given point */
    public static void aim(final ModelPart arm, final Vector3f target) {
        final Vector3f direction = target.sub(arm.x, arm.y, arm.z).normalize();
        arm.xRot = (float) Math.asin(Mth.clamp(direction.z, -1, 1));
        arm.yRot = 0;
        arm.zRot = (float) Mth.atan2(-direction.x, direction.y);
    }

    /** The given position held in the given hand: as is for the right, mirrored for the left */
    public static Vector3f mirrored(final Vector3f position, final boolean right) {
        if (!right)
            position.x = -position.x;
        return position;
    }

    /**
     * Takes away ahead of time the idle sway vanilla adds onto both arms once they're posed
     * (see {@link net.minecraft.client.model.AnimationUtils#bobModelPart}), so that they end up where they were posed
     * rather than moving the hands off the instrument
     */
    public static void cancelIdleSway(final HumanoidModel<?> model, final LivingEntity entity) {
        final float age = entity.tickCount + Minecraft.getInstance().getFrameTime();
        cancelIdleSway(model.rightArm, age, 1);
        cancelIdleSway(model.leftArm, age, -1);
    }

    /**
     * @param side 1 for the right arm, -1 for the left
     */
    private static void cancelIdleSway(final ModelPart arm, final float age, final float side) {
        arm.zRot -= side * (Mth.cos(age * 0.09f) * 0.05f + 0.05f);
        arm.xRot -= side * Mth.sin(age * 0.067f) * 0.05f;
    }
}
