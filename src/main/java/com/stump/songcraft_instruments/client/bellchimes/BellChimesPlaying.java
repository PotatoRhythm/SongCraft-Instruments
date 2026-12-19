package com.stump.songcraft_instruments.client.bellchimes;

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
 * <p>Holds a rack of chime bells that's being played in front of the player's body by its edges, a hand against
 * the outside of each of its two posts, the arms angled out evenly.</p>
 * The rack is anchored to the shoulder of the arm holding it (see {@link FrontHeldPose}); where it sits from there
 * is set by {@code bell_chimes_played.json}: its middle in front of the middle of the body, 7.2 pixels down from the neck
 * and 6 ahead, upright, its bells to onlookers. It's drawn at the size that lets the arms run along its posts.
 * <p>
 * Carried, {@code bell_chimes.json} has it hanging by the middle of its top beam from the player's hand, facing out.
 */
@OnlyIn(Dist.CLIENT)
public class BellChimesPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the bell rack, for it held in the right hand

    /**
     * Where each arm points, for the inner side of its fist to rest against the outside of a post, level with the
     * lower row of bells, touching it all the way down the hand and sinking in 0.3 pixels at most: the holding hand on
     * its own side and the other hand on the far side. Regular, slim and skeleton arms all have their inner side
     * 1 pixel in from the shoulder's pivot, so they all meet it the same way
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(-0.293f, 7.077f, -7.059f),
        OTHER_HAND = new Vector3f(10.293f, 7.077f, -7.059f);


    /**
     * Puts a hand against each of the rack's posts
     * @param holdingArm The arm holding the bell rack
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a bell rack that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_BELL_CHIMES);
    }
}
