package com.stump.songcraft_instruments.client.kalimba;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.FrontHeldPose;
import com.stump.songcraft_instruments.client.ModArmPose;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * <p>Holds a kalimba that's being played in front of the player's chest in both hands, a hand on each side of it,
 * as its tines are played with the thumbs.</p>
 * The kalimba is anchored to the shoulder of the arm holding it (see {@link FrontHeldPose}); where it sits from there
 * is set by {@code kalimba_played.json}: its middle in front of the middle of the body, 8 pixels down from the neck
 * and 6.2 ahead, its face tilted back 40° from upright towards the player's face, the ends of its tines nearest them.
 * <p>
 * Carried, {@code kalimba.json} has it held by one side at the player's side, facing out.
 */
@OnlyIn(Dist.CLIENT)
public class KalimbaPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the kalimba, for it held in the right hand

    /**
     * Where each arm points, for its fist to rest against the middle of the kalimba's side, a little below its middle,
     * just touching it: the holding hand on its own side and the other hand on the far side
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(0.072f, 6.43f, -7.658f),
        OTHER_HAND = new Vector3f(9.928f, 6.43f, -7.658f);


    /**
     * Puts a hand on each side of the kalimba
     * @param holdingArm The arm holding the kalimba
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a kalimba that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_KALIMBA);
    }
}
