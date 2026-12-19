package com.stump.songcraft_instruments.client.flute;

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
 * <p>Raises the hands of a player playing a flute, held out sideways from the lips as a transverse flute is.</p>
 * The flute's mouth hole rests on the lower lip, and the flute runs out towards the holding hand's side, turned
 * 20 degrees forward and sloping 10 degrees down. The holding hand holds it near its far end, 9.5 pixels from the lips,
 * and the other hand reaches across under the chin to hold it 3.5 pixels from the lips. Both hands are under the flute,
 * so they don't hide it. See {@link MouthHeldPose}.
 * <p>
 * The positions were worked out from the flute's sprite and its played item model display settings
 * ({@code flute_played.json}), and keep both arms clear of the head.
 */
@OnlyIn(Dist.CLIENT)
public class FlutePlaying {
    // Positions are in model pixels, for the flute held in the right hand

    /** Where each arm points, from the head */
    private static final Vector3f HOLDING_HAND = new Vector3f(-8.695f, 2.15f, -9.291f),
        OTHER_HAND = new Vector3f(-4.014f, 1.858f, -4.327f);

    /** How far the head can pitch and turn while playing, in radians */
    private static final float HEAD_PITCH_LIMIT = 0.3f, HEAD_YAW_LIMIT = 0.4f;


    /**
     * Keeps the head from turning far, and raises both hands to the flute at the mouth
     * @param holdingArm The arm holding the flute
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        MouthHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, 0, OTHER_HAND, HEAD_PITCH_LIMIT, HEAD_YAW_LIMIT);
    }

    /**
     * Holds a flute being played at the mouth, turning with the head, rather than following the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        if (parentModel instanceof HumanoidModel<?> model
            && ((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) == ModArmPose.PLAYING_FLUTE)
            MouthHeldPose.anchorToHead(model, arm, poseStack, HOLDING_HAND, 0);
    }
}
