package com.stump.songcraft_instruments.client.concertina;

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
 * <p>Holds a concertina that's being played out in front of the player's chest, a hand on each of its ends,
 * squeezing its bellows between them.</p>
 * The concertina is anchored to the shoulder of the arm holding it (see {@link FrontHeldPose}); where it sits from
 * there is set by {@code concertina_played.json}: its middle in front of the middle of the body, 6.4 pixels down from
 * the neck and 6.5 ahead, upright and leaning back 5° towards the player, its face to onlookers, and its drawn handles
 * at the fists.
 * <p>
 * Carried, {@code concertina.json} has it hanging by the middle of its top from the player's hand, facing out.
 */
@OnlyIn(Dist.CLIENT)
public class ConcertinaPlaying {
    // Positions are in model pixels from the shoulder of the arm holding the concertina, for it held in the right hand

    /**
     * Where each arm points, for the middle of the inner side of its fist to meet an end of the concertina at its
     * drawn handle: the holding hand on its own side and the other hand on the far side. The end's corner just above
     * the handle sinks half a pixel into the arm at most. Regular, slim and skeleton arms all have their inner side 1 pixel in from the shoulder's pivot, so they
     * all meet it the same way
     */
    private static final Vector3f HOLDING_HAND = new Vector3f(-1.44f, 6.144f, -7.758f),
        OTHER_HAND = new Vector3f(11.44f, 6.144f, -7.758f);


    /**
     * Puts a hand on each end of the concertina
     * @param holdingArm The arm holding the concertina
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        FrontHeldPose.pose(model, entity, holdingArm, HOLDING_HAND, OTHER_HAND);
    }

    /**
     * Keeps a concertina that's being played in front of the player, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final HumanoidArm arm, final PoseStack poseStack) {
        FrontHeldPose.anchorToShoulder(parentModel, arm, poseStack, ModArmPose.PLAYING_CONCERTINA);
    }
}
