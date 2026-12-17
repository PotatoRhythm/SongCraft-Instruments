package com.stump.songcraft_instruments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * <p>Raises both hands to an instrument held up to the mouth, such as the ocarina and the xiao.</p>
 * Each arm points at a spot given from the head, so the hands follow the head as it turns.
 * While played, the instrument is {@link #anchorToHead anchored} to the head: it's held where the holding hand
 * would hold it with the head level, and turns with the head from there, so it stays at the lips however the head
 * turns. The head only turns a little while playing, so the arms can follow it.
 * <p>Spots are in model pixels from the head, for the instrument held in the right hand,
 * and mirrored for the left.</p>
 */
@OnlyIn(Dist.CLIENT)
public abstract class MouthHeldPose {

    /** Where vanilla puts the head and shoulders of a crouching player, which it only does once arms are posed */
    private static final float CROUCHING_HEAD_Y = 4.2f, CROUCHING_SHOULDER_Y = 5.2f;
    /** How far vanilla raises the arms of a crouching player once they're posed */
    private static final float CROUCHING_ARM_RAISE = 0.4f;

    /** Where the held item layer was before it moved to a hand, for {@link #anchorToHead} to go back to */
    private static final Matrix4f beforeHandPose = new Matrix4f();
    private static final Matrix3f beforeHandNormal = new Matrix3f();

    /**
     * Keeps the head from turning far, and raises both hands to the instrument at the mouth
     * @param holdingArm The arm holding the instrument
     * @param holdingHand Where the holding arm points, from the head
     * @param holdingRoll How far the holding arm turns on itself, in radians
     * @param otherHand Where the other arm points, from the head
     * @param headPitchLimit How far the head can pitch while playing, in radians
     * @param headYawLimit How far the head can turn while playing, in radians
     */
    public static void pose(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm,
                            final Vector3f holdingHand, final float holdingRoll, final Vector3f otherHand,
                            final float headPitchLimit, final float headYawLimit) {
        model.head.xRot = Mth.clamp(model.head.xRot, -headPitchLimit, headPitchLimit);
        model.head.yRot = Mth.clamp(model.head.yRot, -headYawLimit, headYawLimit);

        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart holdingPart = right ? model.rightArm : model.leftArm,
            otherPart = right ? model.leftArm : model.rightArm;

        // Vanilla moves the head and shoulders down for crouching only after this, so take that in now
        final float headY = model.crouching ? CROUCHING_HEAD_Y : model.head.y,
            shoulderY = model.crouching ? CROUCHING_SHOULDER_Y : holdingPart.y;

        aim(holdingPart, shoulderY, fromHead(model.head, headY, holdingHand, right), right ? holdingRoll : -holdingRoll);
        aim(otherPart, shoulderY, fromHead(model.head, headY, otherHand, right), 0);

        if (model.crouching) {
            model.rightArm.xRot -= CROUCHING_ARM_RAISE;
            model.leftArm.xRot -= CROUCHING_ARM_RAISE;
        }

        // Vanilla sways both arms gently once they're posed, which would move the hands off the instrument
        final float age = entity.tickCount + Minecraft.getInstance().getFrameTime();
        cancelIdleSway(model.rightArm, age, 1);
        cancelIdleSway(model.leftArm, age, -1);
    }


    /**
     * Notes where the held item layer is before it moves to a hand, for {@link #anchorToHead} to go back to.
     */
    public static void beforeHand(final PoseStack poseStack) {
        final PoseStack.Pose pose = poseStack.last();
        beforeHandPose.set(pose.pose());
        beforeHandNormal.set(pose.normal());
    }

    /**
     * Takes the held item layer back to where it was before it moved to a hand (see {@link #beforeHand})
     */
    public static void backToBeforeHand(final PoseStack poseStack) {
        final PoseStack.Pose pose = poseStack.last();
        pose.pose().set(beforeHandPose);
        pose.normal().set(beforeHandNormal);
    }

    /**
     * Holds an instrument being played at the mouth, turning with the head, rather than letting it follow the arm
     * holding it, which can only roughly follow the head. It's held where the holding hand would hold it with
     * the head level, as posed by {@link #pose}, so with the head level nothing changes.
     * Called by the held item layer once it moved to the holding hand, before it renders the item there.
     * @param holdingHand Where the holding arm points, from the head, as given to {@link #pose}
     * @param holdingRoll How far the holding arm turns on itself, as given to {@link #pose}
     */
    public static void anchorToHead(final HumanoidModel<?> model, final HumanoidArm holdingArm,
                                    final PoseStack poseStack, final Vector3f holdingHand, final float holdingRoll) {
        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart head = model.head, arm = right ? model.rightArm : model.leftArm;

        backToBeforeHand(poseStack);

        // Turn with the head around its pivot...
        head.translateAndRotate(poseStack);
        poseStack.translate(-head.x / 16, -head.y / 16, -head.z / 16);

        // ...from where the holding hand would be with the head level. The head and shoulders have their final
        // heights by now, crouching included, but the arm still needs vanilla's crouching raise
        final Vector3f level = new Vector3f(holdingHand);
        if (!right)
            level.x = -level.x;
        final Vector3f rotation = aimRotation(
            new Vector3f(arm.x, arm.y, arm.z), level.add(head.x, head.y, head.z), right ? holdingRoll : -holdingRoll
        );
        if (model.crouching)
            rotation.x -= CROUCHING_ARM_RAISE;

        poseStack.translate(arm.x / 16, arm.y / 16, arm.z / 16);
        poseStack.mulPose(new Quaternionf().rotationZYX(rotation.z, rotation.y, rotation.x));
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
        final Vector3f rotation = aimRotation(new Vector3f(arm.x, shoulderY, arm.z), target, roll);
        arm.xRot = rotation.x;
        arm.yRot = rotation.y;
        arm.zRot = rotation.z;
    }

    /**
     * @return The rotation around X, Y and Z of an arm from the given shoulder {@link #aim aimed} at the given point
     */
    private static Vector3f aimRotation(final Vector3f shoulder, final Vector3f target, final float roll) {
        final Vector3f direction = target.sub(shoulder).normalize();
        final float pitch = -(float) Math.acos(Mth.clamp(direction.y, -1, 1));
        final float sinPitch = Mth.sin(pitch);
        final float yaw = (Math.abs(sinPitch) < 1e-4f) ? 0 : (float) Mth.atan2(direction.x / sinPitch, direction.z / sinPitch);

        // Model parts rotate around Z, then Y, then X
        final Matrix3f rotation = new Matrix3f().rotationY(yaw).rotateX(pitch).rotateY(roll);
        return new Vector3f(
            (float) Mth.atan2(rotation.m12, rotation.m22),
            (float) -Math.asin(Mth.clamp(rotation.m02, -1, 1)),
            (float) Mth.atan2(rotation.m01, rotation.m00)
        );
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
