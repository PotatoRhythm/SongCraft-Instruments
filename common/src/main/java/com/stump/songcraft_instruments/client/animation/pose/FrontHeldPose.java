package com.stump.songcraft_instruments.client.animation.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * <p>Puts both hands on an instrument held in front of the body, such as the steel drum, kalimba, drum, synth,
 * concertina and bell rack.</p>
 * While played, the instrument is anchored to the shoulder of the arm holding it rather than following that arm around:
 * where it sits from there is set by its played item model's display settings.
 * <p>Spots are in model pixels from the shoulder of the arm holding the instrument, for it held in the right hand,
 * and mirrored for the left.</p>
 */
public abstract class FrontHeldPose {

    /** How far vanilla raises the arms of a crouching player once they're posed */
    private static final float CROUCHING_ARM_RAISE = 0.4f;
    /** How far in from the shoulder skeleton models hold items, in pixels */
    private static final float SKELETON_HAND_INSET = 1;
    /** How wide a regular (not slim) arm is */
    private static final float REGULAR_ARM_WIDTH = 4;
    /** Only picks an arm's cube, of which it has just the one */
    private static final RandomSource RANDOM = RandomSource.create();


    /**
     * Points each arm at its spot on the instrument
     * @param holdingArm The arm holding the instrument
     * @param holdingHand Where the holding arm points
     * @param otherHand Where the other arm points
     */
    public static void pose(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm,
                            final Vector3f holdingHand, final Vector3f otherHand) {
        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart holdingPart = right ? model.rightArm : model.leftArm,
            otherPart = right ? model.leftArm : model.rightArm;

        // The hands' positions are from the holding shoulder, which the other shoulder mirrors
        final Vector3f shoulder = new Vector3f(holdingPart.x, holdingPart.y, holdingPart.z);
        ArmPoses.aim(holdingPart, ArmPoses.mirrored(new Vector3f(holdingHand), right).add(shoulder));
        ArmPoses.aim(otherPart, ArmPoses.mirrored(new Vector3f(otherHand), right).add(shoulder));

        // Vanilla raises the arms of a crouching player only after this, and the instrument stays with the shoulder
        if (model.crouching) {
            model.rightArm.xRot -= CROUCHING_ARM_RAISE;
            model.leftArm.xRot -= CROUCHING_ARM_RAISE;
        }

        // Vanilla sways both arms gently once they're posed, which would move the hands off the instrument
        ArmPoses.cancelIdleSway(model, entity);
    }

    /**
     * Keeps an instrument that's being played with the given pose in front of the body, rather than letting it follow
     * the arm holding it. Called by the held item layer once it moved to the given arm's hand, before it renders the
     * item there.
     */
    public static void anchorToShoulder(final EntityModel<?> parentModel, final HumanoidArm arm,
                                        final PoseStack poseStack, final HumanoidModel.ArmPose pose) {
        if (!(parentModel instanceof HumanoidModel<?> model))
            return;
        final boolean right = arm == HumanoidArm.RIGHT;
        if ((right ? model.rightArmPose : model.leftArmPose) != pose)
            return;

        // Undo the arm's own rotation, leaving the instrument placed from the shoulder
        final ModelPart part = right ? model.rightArm : model.leftArm;
        poseStack.mulPose(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).conjugate());

        // A player with slim arms holds items half a pixel further in (see PlayerModel#translateToHand),
        // which would move the instrument off the middle of the body, towards the other hand
        if ((model instanceof PlayerModel<?>) && !part.isEmpty()) {
            final ModelPart.Cube cube = part.getRandomCube(RANDOM);
            final float width = cube.maxX - cube.minX;
            if (width < REGULAR_ARM_WIDTH)
                poseStack.translate((right ? -1 : 1) * (REGULAR_ARM_WIDTH - width) / 2 / 16f, 0, 0);
        }
        // Skeletons, wither skeletons and strays hold items a pixel further in (see SkeletonModel#translateToHand),
        // which would likewise move the instrument towards the other hand
        if (model instanceof SkeletonModel<?>)
            poseStack.translate((right ? -1 : 1) * SKELETON_HAND_INSET / 16f, 0, 0);
    }
}
