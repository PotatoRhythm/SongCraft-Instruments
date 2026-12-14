package com.stump.songcraft_instruments.client.ocarina;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * <p>Raises the hands of a player playing an ocarina up to their mouth.</p>
 * The hand holding the ocarina brings its mouthpiece to the lips, turned so the ocarina runs across under the nose,
 * and the other hand cups its far end. The ocarina itself just stays in the hand, as its item model holds it.
 * The head only turns a little while playing, so the arms can follow it.
 * <p>
 * The positions were worked out from the ocarina's sprite and item model display settings.
 */
@OnlyIn(Dist.CLIENT)
public class OcarinaPlaying {
    // Positions are in model pixels, for the ocarina held in the right hand

    /**
     * Where each arm points, from the head. The holding hand brings the mouthpiece to the lips,
     * and the other hand closes around the far end of the ocarina.
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(-4.749f, -0.823f, -9.59f),
        OTHER_HAND = new Vector3f(1.694f, 0.883f, -7.306f);
    /** How far the holding arm turns on itself, in radians, to bring the ocarina across under the nose */
    private static final float HOLDING_ARM_ROLL = -1.412f;

    /** How far the head can pitch and turn while playing, in radians */
    private static final float HEAD_PITCH_LIMIT = 0.35f, HEAD_YAW_LIMIT = 0.45f;

    /** Where vanilla puts the head and shoulders of a crouching player, which it only does once arms are posed */
    private static final float CROUCHING_HEAD_Y = 4.2f, CROUCHING_SHOULDER_Y = 5.2f;
    /** How far vanilla raises the arms of a crouching player once they're posed */
    private static final float CROUCHING_ARM_RAISE = 0.4f;


    /**
     * Keeps the head from turning far, and raises both hands to the ocarina at the mouth
     * @param holdingArm The arm holding the ocarina
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        model.head.xRot = Mth.clamp(model.head.xRot, -HEAD_PITCH_LIMIT, HEAD_PITCH_LIMIT);
        model.head.yRot = Mth.clamp(model.head.yRot, -HEAD_YAW_LIMIT, HEAD_YAW_LIMIT);

        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart holdingPart = right ? model.rightArm : model.leftArm,
            otherPart = right ? model.leftArm : model.rightArm;

        // Vanilla moves the head and shoulders down for crouching only after this, so take that in now
        final float headY = model.crouching ? CROUCHING_HEAD_Y : model.head.y,
            shoulderY = model.crouching ? CROUCHING_SHOULDER_Y : holdingPart.y;

        aim(holdingPart, shoulderY, fromHead(model.head, headY, HOLDING_HAND, right), right ? HOLDING_ARM_ROLL : -HOLDING_ARM_ROLL);
        aim(otherPart, shoulderY, fromHead(model.head, headY, OTHER_HAND, right), 0);

        if (model.crouching) {
            model.rightArm.xRot -= CROUCHING_ARM_RAISE;
            model.leftArm.xRot -= CROUCHING_ARM_RAISE;
        }

        // Vanilla sways both arms gently once they're posed, which would move the hands off the ocarina
        final float age = entity.tickCount + Minecraft.getInstance().getFrameTime();
        cancelIdleSway(model.rightArm, age, 1);
        cancelIdleSway(model.leftArm, age, -1);
    }


    /**
     * @return Where the given point from the head is in the model's space, mirrored for the left hand
     */
    private static Vector3f fromHead(final ModelPart head, final float headY, final Vector3f point, final boolean right) {
        final Vector3f mirrored = new Vector3f(point);
        if (!right)
            mirrored.x = -mirrored.x;

        return new Quaternionf().rotationZYX(head.zRot, head.yRot, head.xRot)
            .transform(mirrored)
            .add(head.x, headY, head.z);
    }

    /**
     * Raises the given arm towards the given point, turns it to face it, then turns the arm on itself by the given roll.
     * Pitching and turning keeps a raised arm upright, before it's rolled.
     */
    private static void aim(final ModelPart arm, final float shoulderY, final Vector3f target, final float roll) {
        final Vector3f direction = target.sub(arm.x, shoulderY, arm.z).normalize();
        final float pitch = -(float) Math.acos(Mth.clamp(direction.y, -1, 1));
        final float sinPitch = Mth.sin(pitch);
        final float yaw = (Math.abs(sinPitch) < 1e-4f) ? 0 : (float) Mth.atan2(direction.x / sinPitch, direction.z / sinPitch);

        // Model parts rotate around Z, then Y, then X
        final Matrix3f rotation = new Matrix3f().rotationY(yaw).rotateX(pitch).rotateY(roll);
        arm.xRot = (float) Mth.atan2(rotation.m12, rotation.m22);
        arm.yRot = (float) -Math.asin(Mth.clamp(rotation.m02, -1, 1));
        arm.zRot = (float) Mth.atan2(rotation.m01, rotation.m00);
    }

    /**
     * Takes away ahead of time the idle sway vanilla adds onto a posed arm
     * (see {@link net.minecraft.client.model.AnimationUtils#bobModelPart}), so that the arm ends up where it was posed
     * @param side 1 for the right arm, -1 for the left
     */
    private static void cancelIdleSway(final ModelPart arm, final float age, final float side) {
        arm.zRot -= side * (Mth.cos(age * 0.09f) * 0.05f + 0.05f);
        arm.xRot -= side * Mth.sin(age * 0.067f) * 0.05f;
    }
}
