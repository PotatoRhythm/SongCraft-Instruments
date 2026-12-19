package com.stump.songcraft_instruments.client.synth;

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
 * <p>Holds a synth that's being played level in front of the player's waist, with both hands on its keys.</p>
 * The synth is anchored to the shoulder of the arm holding it (see {@link FrontHeldPose}); where it sits from there
 * is set by {@code synth_played.json}: its keys nearest the player, the middle of their edge 7.6 pixels down from the
 * neck and 3.6 ahead, for the arms to reach out to it, its far edge dipping 25° for its face to show to onlookers.
 * <p>
 * Carried, {@code synth.json} has it held by its top edge at the player's side, like a case.
 */
@OnlyIn(Dist.CLIENT)
public class SynthPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the synth, for it held in the right hand

    /**
     * Where each arm points, for its fist to rest on the keys: the holding hand on the high keys on its own side,
     * the other hand on the low keys on the far side
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(1.397f, 5.548f, -8.202f),
        OTHER_HAND = new Vector3f(7.985f, 5.402f, -8.171f);


    /**
     * Puts both hands on the synth's keys
     * @param holdingArm The arm holding the synth
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a synth that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_SYNTH);
    }
}
