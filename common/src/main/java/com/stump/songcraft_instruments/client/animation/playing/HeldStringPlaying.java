package com.stump.songcraft_instruments.client.animation.playing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.animation.pose.ArmPoses;
import com.stump.songcraft_instruments.client.animation.pose.ModArmPose;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>Holds the electric guitar, bass guitar, cello and double bass in place while they're played.</p>
 * The instrument stays put on the player's body (the guitars hang across it, the cello and double bass stand on the
 * ground in front of it) rather than following the arm holding it, and the hands are put on it:
 * the holding hand over the strings, and the other on the neck.
 * <p>
 * The positions were worked out from each instrument's sprite and item model display settings,
 * so that the hands land on the strings and neck without the instruments clipping through the player.
 */
public class HeldStringPlaying {
    // Positions are in model pixels

    /**
     * Where an instrument is held while played, for it held in the right hand.
     * Its positions are relative to the shoulder of the arm holding it.
     * @param anchorRotation The instrument's rotation from the shoulder, in degrees around X, Y then Z,
     *                       in place of the holding arm's own
     * @param anchorTranslation How far the instrument is moved from the shoulder, before it's rotated
     * @param fretHand Where the other hand holds the neck
     * @param pickHand Where the holding hand rests on the strings
     * @param grounded Whether the instrument stands on the ground, for it to stay there as the player crouches
     */
    private record Hold(Vector3f anchorRotation, Vector3f anchorTranslation,
                        Vector3f fretHand, Vector3f pickHand, boolean grounded) {}

    /** How high a standing player's shoulders are, which grounded instruments are placed from */
    private static final float SHOULDER_Y = 2;
    /** How wide a regular (not slim) arm is, which the cello and double bass item models stand against */
    private static final float REGULAR_ARM_WIDTH = 4;
    /** How many pixels a cello or double bass held at the player's side (not played) is lifted above its item model's spot */
    private static final float CARRIED_LIFT = 2;
    /** Only picks an arm's cube, of which it has just the one */
    private static final RandomSource RANDOM = RandomSource.create();

    private static Map<Item, Hold> holds;

    private static Map<Item, Hold> holds() {
        // Items only exist after registration, so the map is built on first use
        if (holds == null) {
            holds = new HashMap<>();
            holds.put(ModItems.ELECTRIC_GUITAR.get(), new Hold(
                new Vector3f(-86.63f, -8.49f, 128.95f), new Vector3f(11.576f, 9.68f, -9.273f),
                new Vector3f(11.083f, 4.643f, -8.794f), new Vector3f(0.437f, 9.01f, -4.822f), false));
            holds.put(ModItems.BASS_GUITAR.get(), new Hold(
                new Vector3f(-90.79f, -3.55f, 128.84f), new Vector3f(11.871f, 7.966f, -10.36f),
                new Vector3f(10.885f, 3.089f, -9.467f), new Vector3f(1.563f, 8.204f, -6.605f), false));
            holds.put(ModItems.CELLO.get(), new Hold(
                new Vector3f(-11.98f, -79.93f, -10.76f), new Vector3f(2.848f, -0.76f, -1.157f),
                new Vector3f(3.472f, 6.807f, -3.354f), new Vector3f(2.798f, 8.593f, -6.112f), true));
            holds.put(ModItems.DOUBLE_BASS.get(), new Hold(
                new Vector3f(-34.97f, -80.12f, -23.71f), new Vector3f(0.992f, 0.28f, -3.038f),
                new Vector3f(3.183f, 3.908f, -6.208f), new Vector3f(2.544f, 5.274f, -9.257f), true));
        }
        return holds;
    }


    /**
     * Puts the given player's hands on the string instrument they're playing.
     * @param holdingArm The arm holding the instrument, whose hand goes over the strings
     */
    public static void poseArms(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm holdingArm) {
        final Hold hold = holds().get(heldItem(entity, holdingArm).getItem());
        if (hold == null)
            return;

        putHandsOn(model, hold, holdingArm);

        // Vanilla sways both arms gently once they're posed, which would move the hands off the instrument
        ArmPoses.cancelIdleSway(model, entity);
    }

    /** Points the arms at where the hands go on the given instrument, held in the given arm */
    private static void putHandsOn(final HumanoidModel<?> model, final Hold hold, final HumanoidArm holdingArm) {
        final boolean right = holdingArm == HumanoidArm.RIGHT;
        final ModelPart holdingPart = right ? model.rightArm : model.leftArm,
            otherPart = right ? model.leftArm : model.rightArm;

        // Where the instrument's positions are measured from: grounded ones from a standing player's shoulder,
        // as they stay on the ground
        final Vector3f origin = new Vector3f(holdingPart.x, hold.grounded() ? SHOULDER_Y : holdingPart.y, holdingPart.z);

        ArmPoses.aim(holdingPart, ArmPoses.mirrored(new Vector3f(hold.pickHand()), right).add(origin));
        ArmPoses.aim(otherPart, ArmPoses.mirrored(new Vector3f(hold.fretHand()), right).add(origin));
    }

    /**
     * Keeps a string instrument that's being played where it's held on the player's body, rather than letting it
     * follow the arm holding it around.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeldInstrument(final EntityModel<?> parentModel, final ItemStack stack,
                                            final HumanoidArm arm, final PoseStack poseStack) {
        if (!(parentModel instanceof HumanoidModel<?> model))
            return;

        final Hold hold = holds().get(stack.getItem());
        if (hold == null)
            return;

        final boolean right = arm == HumanoidArm.RIGHT;
        final ModelPart part = right ? model.rightArm : model.leftArm;
        // Mirrored for the left hand
        final float side = right ? 1 : -1;

        if ((right ? model.rightArmPose : model.leftArmPose) != ModArmPose.PLAYING_HELD_STRINGS) {
            if (hold.grounded()) {
                standAgainstArm(part, side, poseStack);
                // Up the arm, so it's carried off the ground rather than dragged along it
                poseStack.translate(0, -CARRIED_LIFT / 16f, 0);
            }
            return;
        }

        // Undo the arm's own rotation and take on the instrument's instead
        poseStack.mulPose(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).conjugate());

        // Keep instruments standing on the ground there as the shoulders drop
        if (hold.grounded())
            poseStack.translate(0, (SHOULDER_Y - part.y) / 16f, 0);

        final Vector3f translation = hold.anchorTranslation(), rotation = hold.anchorRotation();
        poseStack.translate(side * translation.x / 16f, translation.y / 16f, translation.z / 16f);
        poseStack.mulPose(new Quaternionf().rotationXYZ(
            rotation.x * Mth.DEG_TO_RAD, side * rotation.y * Mth.DEG_TO_RAD, side * rotation.z * Mth.DEG_TO_RAD
        ));
    }


    /**
     * Moves a cello or double bass held at the player's side in against the arm holding it.
     * Its item model stands it against a regular 4 pixel wide arm; a slim arm is a pixel narrower, and holds items
     * half a pixel further in, so the instrument would stand off from it.
     * @param side 1 for the right arm, -1 for the left
     */
    private static void standAgainstArm(final ModelPart arm, final float side, final PoseStack poseStack) {
        if (arm.isEmpty())
            return;

        final ModelPart.Cube cube = arm.getRandomCube(RANDOM);
        final float width = cube.maxX - cube.minX;
        if (width >= REGULAR_ARM_WIDTH)
            return;

        // Towards the body, where the narrower arm's outer side is
        poseStack.translate(side * (REGULAR_ARM_WIDTH - width) / 2 / 16f, 0, 0);
    }

    private static ItemStack heldItem(final LivingEntity entity, final HumanoidArm arm) {
        return entity.getItemInHand((entity.getMainArm() == arm) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }
}
