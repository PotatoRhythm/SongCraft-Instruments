package com.stump.songcraft_instruments.client.xiao;

import com.stump.songcraft_instruments.client.ModArmPose;
import com.stump.songcraft_instruments.client.MouthHeldPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * <p>Raises the hands of a player playing a xiao, held down and forward from the lips as an end-blown flute is.</p>
 * The xiao's mouthpiece rests on the lower lip, and the flute runs 55 degrees down and leans 15 degrees towards
 * the holding hand. The holding hand grips it lower down, 7 pixels from the lips, and the other hand above,
 * 4.5 pixels from the lips. See {@link MouthHeldPose}.
 * <p>
 * The positions were worked out from the xiao's sprite and its played item model display settings
 * ({@code xiao_played.json}), and keep both arms clear of the head and the flute clear of the body.
 */
@OnlyIn(Dist.CLIENT)
public class XiaoPlaying {
    // Positions are in model pixels, for the xiao held in the right hand

    /**
     * Where each arm points, from the head. The flute rests against the side of each fist that faces up and ahead,
     * rather than through the middle, so the blocky hands hide less of it
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(-0.45f, 7.908f, -7.5f),
        OTHER_HAND = new Vector3f(-1.495f, 5.627f, -6.232f);

    /** How far the head can pitch and turn while playing, in radians */
    private static final float HEAD_PITCH_LIMIT = 0.3f, HEAD_YAW_LIMIT = 0.4f;


    /**
     * Keeps the head from turning far, and raises both hands to the xiao at the mouth
     * @param holdingArm The arm holding the xiao
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        MouthHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, 0, OTHER_HAND, HEAD_PITCH_LIMIT, HEAD_YAW_LIMIT);
    }

    /**
     * Holds a xiao being played at the mouth, turning with the head, rather than following the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        if (parentModel instanceof HumanoidModel<?> model
            && ((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) == ModArmPose.PLAYING_XIAO)
            MouthHeldPose.anchorToHead(model, arm, poseStack, HOLDING_HAND, 0);
    }
}
