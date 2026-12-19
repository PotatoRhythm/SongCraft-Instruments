package com.stump.songcraft_instruments.client.steeldrum;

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
 * <p>Holds a steel drum that's being played level in front of the player's middle, with a hand on each side of it.</p>
 * The drum is anchored to the shoulder of the arm holding it rather than following that arm around
 * (see {@link FrontHeldPose}); where it sits from there is set by {@code steel_drum_played.json}. The middle of its
 * widest part is 5 pixels in from the shoulder (in front of the middle of the body), 7 down and 5.5 ahead, its face
 * tilted 25° up towards onlookers, and its top rim stays 2 pixels clear of the body.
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


    /**
     * Puts a hand on each side of the drum
     * @param holdingArm The arm holding the drum
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a steel drum that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeldDrum(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_STEEL_DRUM);
    }
}
