package com.stump.songcraft_instruments.client.steeldrum;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.ModArmPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * <p>Holds a steel drum that's being played level in front of the player's middle, with a hand on each side of it.</p>
 * The drum is anchored to the shoulder of the arm holding it rather than following that arm around;
 * where it sits from there is set by {@code steel_drum_played.json}. The middle of its widest part is 5 pixels in
 * from the shoulder (in front of the middle of the body), 7 down and 5.5 ahead, its face tilted 25° up towards
 * onlookers, and its top rim stays 2 pixels clear of the body.
 * <p>
 * Carried, {@code steel_drum.json} hangs it from the hand by its top rim, inside the fist.
 */
@OnlyIn(Dist.CLIENT)
public class SteelDrumPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the drum, for the drum held in the right hand

    /**
     * Where each hand grips the drum, against the middle of its side, at its widest:
     * the holding hand on its own side and the other hand on the far side.
     * The drum's sides are 5.5 pixels either side of the middle of the body. An arm's box sits 1 pixel further out
     * than the line it's aimed along, and a tilted arm reaches in a little further at its fist, so the hands are aimed
     * 1.5 further out than the sides, for the fists to rest against them rather than float beside them or sink in.
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(-2, 7, -5.5f),
        OTHER_HAND = new Vector3f(12, 7, -5.5f);

    /** How far vanilla raises the arms of a crouching player once they're posed */
    private static final float CROUCHING_ARM_RAISE = 0.4f;


    /**
     * Puts a hand on each side of the drum
     * @param holdingArm The arm holding the drum
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart holdingPart = right ? model.rightArm : model.leftArm,
            otherPart = right ? model.leftArm : model.rightArm;

        // The hands' positions are from the holding shoulder, which the other shoulder mirrors
        final Vector3f shoulder = new Vector3f(holdingPart.x, holdingPart.y, holdingPart.z);
        aim(holdingPart, mirrored(new Vector3f(HOLDING_HAND), right).add(shoulder));
        aim(otherPart, mirrored(new Vector3f(OTHER_HAND), right).add(shoulder));

        // Vanilla raises the arms of a crouching player only after this, and the drum stays with the shoulder
        if (model.crouching) {
            model.rightArm.xRot -= CROUCHING_ARM_RAISE;
            model.leftArm.xRot -= CROUCHING_ARM_RAISE;
        }

        // Vanilla sways both arms gently once they're posed, which would move the hands off the drum
        final float age = entity.tickCount + Minecraft.getInstance().getFrameTime();
        cancelIdleSway(model.rightArm, age, 1);
        cancelIdleSway(model.leftArm, age, -1);
    }

    /**
     * Keeps a steel drum that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeldDrum(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        if (!(parentModel instanceof HumanoidModel<?> model))
            return;
        final boolean right = arm == HumanoidArm.RIGHT;
        if ((right ? model.rightArmPose : model.leftArmPose) != ModArmPose.PLAYING_STEEL_DRUM)
            return;

        // Undo the arm's own rotation, leaving the drum placed from the shoulder
        final ModelPart part = right ? model.rightArm : model.leftArm;
        poseStack.mulPose(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).conjugate());
    }


    /** Points the given arm from its shoulder towards the given point */
    private static void aim(final ModelPart arm, final Vector3f target) {
        final Vector3f direction = target.sub(arm.x, arm.y, arm.z).normalize();
        arm.xRot = (float) Math.asin(Mth.clamp(direction.z, -1, 1));
        arm.yRot = 0;
        arm.zRot = (float) Mth.atan2(-direction.x, direction.y);
    }

    /** The given position held in the given hand: as is for the right, mirrored for the left */
    private static Vector3f mirrored(final Vector3f position, final boolean right) {
        if (!right)
            position.x = -position.x;
        return position;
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
