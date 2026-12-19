package com.stump.songcraft_instruments.client.animalcall;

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
 * <p>Raises the hands of a player blowing an animal call, a curved horn, up to their mouth.</p>
 * The end of the horn's narrow mouthpiece touches the mouth, and the horn rises 30 degrees, forward and turned
 * 35 degrees out to the holding hand's side, its bell curling out that way and its face to onlookers.
 * The holding hand grips it near its bell, and the other hand steadies it from under its narrow end. See {@link MouthHeldPose}.
 * <p>
 * The positions were worked out from the horn's sprite and its played item model display settings
 * ({@code animal_call_played.json}). Carried, {@code animal_call.json} has it held by its middle, pointing ahead.
 */
@OnlyIn(Dist.CLIENT)
public class AnimalCallPlaying {
    // Positions are in model pixels, for the horn held in the right hand

    /** Where each arm points, from the head */
    private static final Vector3f HOLDING_HAND = new Vector3f(-6.206f, -1.706f, -9.209f),
        OTHER_HAND = new Vector3f(-2.797f, 1.06f, -6.19f);

    /** How far the head can pitch and turn while playing, in radians */
    private static final float HEAD_PITCH_LIMIT = 0.3f, HEAD_YAW_LIMIT = 0.4f;


    /**
     * Keeps the head from turning far, and raises both hands to the horn at the mouth
     * @param holdingArm The arm holding the horn
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        MouthHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, 0, OTHER_HAND, HEAD_PITCH_LIMIT, HEAD_YAW_LIMIT);
    }

    /**
     * Holds an animal call being played at the mouth, turning with the head, rather than following the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        if (parentModel instanceof HumanoidModel<?> model
            && ((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) == ModArmPose.PLAYING_ANIMAL_CALL)
            MouthHeldPose.anchorToHead(model, arm, poseStack, HOLDING_HAND, 0);
    }
}
