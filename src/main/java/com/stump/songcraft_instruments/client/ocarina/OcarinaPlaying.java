package com.stump.songcraft_instruments.client.ocarina;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.ModArmPose;
import com.stump.songcraft_instruments.client.MouthHeldPose;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * <p>Raises the hands of a player playing an ocarina up to their mouth.</p>
 * The hand holding the ocarina brings its mouthpiece to the lips, turned so the ocarina runs across under the nose,
 * and the other hand cups its far end. See {@link MouthHeldPose}.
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


    /**
     * Keeps the head from turning far, and raises both hands to the ocarina at the mouth
     * @param holdingArm The arm holding the ocarina
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        MouthHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, HOLDING_ARM_ROLL, OTHER_HAND,
            HEAD_PITCH_LIMIT, HEAD_YAW_LIMIT);
    }

    /**
     * Holds an ocarina being played at the mouth, turning with the head, rather than following the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        if (parentModel instanceof HumanoidModel<?> model
            && ((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) == ModArmPose.PLAYING_OCARINA)
            MouthHeldPose.anchorToHead(model, arm, poseStack, HOLDING_HAND, HOLDING_ARM_ROLL);
    }
}
