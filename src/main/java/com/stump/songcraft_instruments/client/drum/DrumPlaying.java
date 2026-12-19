package com.stump.songcraft_instruments.client.drum;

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
 * <p>Holds a hand drum that's being played upright in front of the player's waist, with both hands on its head.</p>
 * The drum is anchored to the shoulder of the arm holding it (see {@link FrontHeldPose}); where it sits from there
 * is set by {@code drum_played.json}: the middle of its head in front of the middle of the body, 9.5 pixels down from
 * the neck and 5.5 ahead, its top leaning back 15° towards the player, and its side facing onlookers.
 * <p>
 * Carried, {@code drum.json} has it standing upright at the player's side, gripped by its side a little above its
 * middle, ahead of the hand.
 */
@OnlyIn(Dist.CLIENT)
public class DrumPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the drum, for it held in the right hand

    /**
     * Where each arm points, for its fist to rest on the drum's head, 3.8 pixels to its side of the middle, out towards its rim, and just in
     * front of the drum, so the hands cover its head as seen from the front
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(2.525f, 6.414f, -7.244f),
        OTHER_HAND = new Vector3f(7.475f, 6.414f, -7.244f);


    /**
     * Puts both hands on the drum's head
     * @param holdingArm The arm holding the drum
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a drum that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_DRUM);
    }
}
