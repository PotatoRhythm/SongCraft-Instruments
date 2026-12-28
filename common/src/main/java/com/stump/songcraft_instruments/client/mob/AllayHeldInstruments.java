package com.stump.songcraft_instruments.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.animation.pose.HeldInstrumentAnchors;
import com.stump.songcraft_instruments.client.animation.pose.ModArmPose;
import com.stump.songcraft_instruments.client.animation.pose.MouthHeldPose;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AllayModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * <p>Has allays hold instruments the way players hold them while playing them.</p>
 * An allay's model has no such poses, so an unseen player's model stands in for it: it's posed as a player playing
 * the instrument would be (see {@link MobInstrumentPoses}), and the instrument is placed from it as in a player's
 * hands, with the stand-in shrunk onto the allay. As an allay is much smaller than a player, the stand-in is lined up
 * where the instrument is played: at the mouth for instruments played there, so they meet the allay's, and otherwise
 * in front of the waist, where the allay's hands are. How big and where exactly is set for each instrument
 * (see {@link #PLACEMENTS}), so it never moves about. The allay's own short arms then reach towards where the
 * stand-in's hands are.
 */
public abstract class AllayHeldInstruments {

    /**
     * Where each instrument is placed on an allay, as it's held in its right hand (mirrored for the left): how big the
     * stand-in is on it, and where the stand-in's mouth (for instruments played there) or chest (for the others)
     * is on the allay's body, in pixels from its neck.
     * <p>These were found once by fitting each instrument to the allay: as big as it can be, with the allay's hands
     * reaching where the stand-in's are, and kept out of the allay's head and body. Instruments held in the hands
     * that are missing here are placed as {@link #HANDS_DEFAULT}, the place most of them fit best.</p>
     */
    private static final Map<Supplier<Item>, Placement> PLACEMENTS = Map.ofEntries(
        Map.entry(ModItems.NIGHTWIND_HORN::get, mouth(0.5f, 0, -0.5f, -3)),
        Map.entry(ModItems.UKULELE::get, hands(0.6f, -0.5f, -4, -1)),
        Map.entry(ModItems.GUITAR::get, hands(0.6f, -0.5f, -4, -1)),
        Map.entry(ModItems.PIPA::get, hands(0.6f, -0.5f, -3.5f, -1)),
        Map.entry(ModItems.SHAMISEN::get, hands(0.6f, -0.5f, -4, -1)),
        Map.entry(ModItems.KOTO::get, hands(0.6f, 0, -4, -1)),
        Map.entry(ModItems.MICROPHONE_STAND::get, mouth(0.5f, 0, -0.5f, -2.5f)),
        Map.entry(ModItems.DRUMSET::get, hands(0.43f, 0, -1.5f, -1)),
        Map.entry(ModItems.KEYBOARD::get, hands(0.6f, 0, -4, -1)),
        Map.entry(ModItems.MICROPHONE::get, mouth(0.85f, 0, -1, -1)),
        Map.entry(ModItems.ELECTRIC_GUITAR::get, hands(0.6f, 1.5f, -3.5f, -1.5f)),
        Map.entry(ModItems.BASS_GUITAR::get, hands(0.6f, 1, -3, -1)),
        Map.entry(ModItems.TROMBONE::get, mouth(0.5f, 0, -0.5f, -4.25f)),
        Map.entry(ModItems.SAXOPHONE::get, mouth(0.5f, 0, -0.5f, -2.5f)),
        Map.entry(ModItems.HARP::get, hands(0.5f, -1.5f, -2.5f, -1.5f)),
        Map.entry(ModItems.CELLO::get, hands(0.6f, 0.5f, -4, -1)),
        Map.entry(ModItems.STEEL_DRUM::get, hands(0.6f, 0, -3.5f, -1)),
        Map.entry(ModItems.KALIMBA::get, hands(0.5f, 0, -3, -1)),
        Map.entry(ModItems.DRUM::get, hands(0.6f, 0, -3.5f, -1)),
        Map.entry(ModItems.FLUTE::get, mouth(0.5f, 0, -1.25f, -3)),
        Map.entry(ModItems.XIAO::get, mouth(0.5f, 0, -1.25f, -3)),
        Map.entry(ModItems.OCARINA::get, mouth(0.85f, 0, -1.25f, -2.5f)),
        Map.entry(ModItems.SYNTH::get, hands(0.55f, 0, -3.75f, -1)),
        Map.entry(ModItems.BELL_CHIMES::get, hands(0.5f, 0, -1, -1)),
        Map.entry(ModItems.ANIMAL_CALL::get, mouth(0.5f, 0, -1, -2.5f)),
        Map.entry(ModItems.CONCERTINA::get, hands(0.45f, 0, -2.41f, -4.39f)),
        Map.entry(ModItems.GW2_BASS::get, hands(0.6f, 0.5f, -1.5f, -1)),
        Map.entry(ModItems.GW2_VERDARACH::get, mouth(0.5f, 0, -0.5f, -2.5f)),
        Map.entry(ModItems.DOUBLE_BASS::get, hands(0.55f, 1.5f, -3.5f, -1)),
        Map.entry(ModItems.NOTE_BLOCK_INSTRUMENT::get, hands(0.6f, 1, -4, -1))
    );
    /**
     * Instruments drawn bigger in a player's hands than suits an allay, and the scale their item model is drawn at on
     * an allay instead, in place of the one it gives for the hand
     */
    private static final Map<Supplier<Item>, Float> ALLAY_ITEM_SCALES = Map.of(
        ModItems.GUITAR::get, 0.7f,
        ModItems.SHAMISEN::get, 0.7f
    );
    /**
     * Instruments drawn somewhere else in an allay's hands than the stand-in holds them, and how far off, in pixels in
     * the stand-in's model, for the right hand (mirrored for the left). The instrument alone moves, so the allay's
     * arms still reach where they did: the bell sits higher in its hands, the harp rests against the inner side of
     * the arm holding it, rather than going through its short hand, clear of its face, and the concertina is held out
     * in front of the lower part of its face, its handles in its hands
     */
    private static final Map<Supplier<Item>, Vector3f> ALLAY_ITEM_OFFSETS = Map.of(
        ModItems.BELL_CHIMES::get, new Vector3f(0, -2, 0),
        ModItems.HARP::get, new Vector3f(2.47f, 1.5f, -1.5f),
        ModItems.CONCERTINA::get, new Vector3f(0, -0.45f, 7.68f)
    );
    /**
     * Instruments an allay holds with its arms spread wider than the stand-in's hands, and by how much each hand's
     * reach is moved out to its side, in pixels in the stand-in's model: the concertina is wider than an allay's
     * shoulders, so its short arms come round the outside of its ends rather than through them
     */
    private static final Map<Supplier<Item>, Float> ALLAY_ARM_SPREADS = Map.of(
        ModItems.CONCERTINA::get, 5f
    );
    /** Where instruments held in the hands are placed when not given above, and those played at the mouth */
    private static final Placement HANDS_DEFAULT = hands(0.6f, -1, -4, -1), MOUTH_DEFAULT = mouth(0.5f, 0, -0.5f, -2.5f);
    /**
     * Where the allay grips the microphone stand's pole, below the microphone, in pixels in the stand-in's model,
     * the right hand's: mirrored for the left
     */
    private static final Vector3f MICROPHONE_STAND_GRIP = new Vector3f(-0.6f, 3, -6);
    /**
     * The mouth of a player, from their neck, in pixels: where instruments played at the mouth are lined up
     */
    private static final Vector3f PLAYER_MOUTH = new Vector3f(0, -2, -4);
    /** Where a player's right fist is down their arm, in pixels: mirrored for the left */
    private static final Vector3f RIGHT_FIST = new Vector3f(-1, 10, 0);
    /** Where the allay's right shoulder is on its body, in pixels: mirrored for the left */
    private static final Vector3f RIGHT_SHOULDER = new Vector3f(-1.75f, 0.5f, 0);
    /**
     * The front of the stand-in's chest, from its neck, in pixels: where instruments held in the hands are lined up
     */
    private static final Vector3f PLAYER_CHEST = new Vector3f(0, 0, -2);
    /** How far down the stand-in's body its hand is at most, in pixels, to count as on the instrument rather than hanging free */
    private static final float ON_INSTRUMENT_Y = 10.5f;
    /** How far out an allay's free arm floats at rest, in radians, as vanilla has it */
    private static final float FREE_ARM_OUT = 0.43633232f;
    /**
     * How much of its reach to the side and ahead the neck of an instrument held across the body keeps, for it to
     * rise close along the allay's narrow body rather than reach out past it
     */
    private static final float NECK_SIDEWAYS = 0.35f, NECK_AHEAD = 0.3f;
    /**
     * How far along from the picking hand to the stand-in's fretting hand the allay grips the neck of an instrument
     * held across the body: its short arm reaches the neck lower down, beside its body rather than its head
     */
    private static final float NECK_GRIP = 0.6f;
    /** Arm poses of instruments held across the body by their neck, turned in to fit the allay */
    private static final Set<HumanoidModel.ArmPose> ACROSS_BODY_POSES = Set.of(ModArmPose.PLAYING_HELD_STRINGS,
        ModArmPose.PLAYING_GW2_BASS);

    /**
     * Where an instrument is placed on an allay
     * @param atMouth Whether it's played at the mouth, so the stand-in's mouth is lined up rather than its chest
     * @param scale How big the stand-in is on the allay
     * @param allayPoint Where the stand-in's mouth or chest is on the allay's body, in pixels from its neck,
     *                   for the right hand
     */
    private record Placement(boolean atMouth, float scale, Vector3f allayPoint) {
        /** @return The point the stand-in lines up there, in pixels from its neck */
        Vector3f standInPoint() {
            return atMouth ? PLAYER_MOUTH : PLAYER_CHEST;
        }
        /** @return Where that point is on the allay's body, for the given hand */
        Vector3f allayPoint(final HumanoidArm arm) {
            final Vector3f point = new Vector3f(allayPoint);
            if (arm == HumanoidArm.LEFT)
                point.x = -point.x;
            return point;
        }
    }
    private static Placement hands(final float scale, final float x, final float y, final float z) {
        return new Placement(false, scale, new Vector3f(x, y, z));
    }
    private static Placement mouth(final float scale, final float x, final float y, final float z) {
        return new Placement(true, scale, new Vector3f(x, y, z));
    }

    /** The player's model standing in for allays, once made */
    private static @Nullable HumanoidModel<LivingEntity> standIn;
    /** Where the stand-in and the allay line up, in pixels from their necks, for the allay being drawn */
    private static final Vector3f standInPoint = new Vector3f(), allayPoint = new Vector3f();
    /** How big the stand-in is on the allay being drawn */
    private static float scale = 1;
    /**
     * How an instrument held across the body is turned in, around the picking hand, in the stand-in's model,
     * for the allay being drawn
     */
    private static final Vector3f turnPivot = new Vector3f();
    private static final Quaternionf turnIn = new Quaternionf();


    /**
     * @return The arm the given allay plays an instrument in, or null if it holds none
     */
    private static @Nullable HumanoidArm playingArm(final LivingEntity entity) {
        return (entity instanceof Allay) ? MobInstrumentPoses.playingArm(entity) : null;
    }

    /**
     * Poses the stand-in as a player playing the allay's instrument, and reaches the allay's arms towards its hands.
     * Called once the model was set up for the allay.
     */
    public static void poseArms(final EntityModel<?> entityModel, final LivingEntity entity) {
        if (!(entityModel instanceof AllayModel model))
            return;
        final ModelPart body = model.root().getChild("body");
        if (playingArm(entity) == null)
            return;

        if (standIn == null)
            standIn = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER));
        for (final ModelPart part : new ModelPart[]{standIn.head, standIn.hat, standIn.body, standIn.rightArm,
            standIn.leftArm, standIn.rightLeg, standIn.leftLeg})
            part.resetPose();
        standIn.crouching = false;
        standIn.riding = false;
        standIn.young = false;
        standIn.attackTime = 0;
        standIn.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        standIn.leftArmPose = HumanoidModel.ArmPose.EMPTY;

        // The stand-in stands on the allay's body; its head turns as the allay's does from there
        final ModelPart root = model.root(), head = root.getChild("head");
        standIn.head.xRot = head.xRot - body.xRot;
        standIn.head.yRot = head.yRot;
        standIn.head.zRot = head.zRot;
        standIn.hat.copyFrom(standIn.head);
        MobInstrumentPoses.pose(standIn, entity);
        // Playing some instruments keeps the head from turning far, which the allay's head then does too
        head.xRot = standIn.head.xRot + body.xRot;
        head.yRot = standIn.head.yRot;

        final HumanoidArm playing = playingArm(entity);
        final HumanoidModel.ArmPose pose = (playing == HumanoidArm.RIGHT) ? standIn.rightArmPose : standIn.leftArmPose;
        final ItemStack played = entity.getItemInHand((playing == ((Allay) entity).getMainArm()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        // The microphone stand is played as a block, but its microphone is at the mouth
        final boolean microphoneStand = played.is(ModItems.MICROPHONE_STAND.get());
        final boolean atMouth = MobInstrumentPoses.MOUTH_POSES.contains(pose) || microphoneStand;
        // Where the stand-in's hands are, or for the microphone stand, where the allay grips its pole
        final Vector3f holdingFist, otherFist;
        if (microphoneStand) {
            holdingFist = grip(playing);
            otherFist = grip(playing.getOpposite());
        } else {
            holdingFist = standInFist(playing);
            otherFist = standInFist(playing.getOpposite());
            for (final Map.Entry<Supplier<Item>, Float> entry : ALLAY_ARM_SPREADS.entrySet())
                if (played.is(entry.getKey().get())) {
                    // Out to each hand's own side: the right hand's is -x
                    holdingFist.x += ((playing == HumanoidArm.RIGHT) ? -1 : 1) * entry.getValue();
                    otherFist.x += ((playing == HumanoidArm.RIGHT) ? 1 : -1) * entry.getValue();
                }
        }
        // The Verdarach's free arm is swung back away from it
        final boolean otherOnInstrument = (otherFist.y < ON_INSTRUMENT_Y) && (pose != ModArmPose.PLAYING_GW2_VERDARACH);

        // An instrument held across the body by its neck reaches out past the allay's narrow body:
        // turn it in around the picking hand, for the neck to point up across the allay instead
        turnIn.identity();
        turnPivot.set(holdingFist);
        if (otherOnInstrument && ACROSS_BODY_POSES.contains((playing == HumanoidArm.RIGHT) ? standIn.rightArmPose : standIn.leftArmPose)) {
            final Vector3f neck = new Vector3f(otherFist).sub(holdingFist);
            final Vector3f narrowed = new Vector3f(neck.x * NECK_SIDEWAYS, neck.y, neck.z * NECK_AHEAD);
            turnIn.rotationTo(neck, narrowed);
            turnIn.transform(neck);
            otherFist.set(holdingFist).add(neck.mul(NECK_GRIP));
        }

        final Placement placement = placementOf(played, atMouth);
        scale = placement.scale;
        standInPoint.set(placement.standInPoint());
        allayPoint.set(placement.allayPoint(playing));

        reachOrRest(body, playing, holdingFist, true);
        reachOrRest(body, playing.getOpposite(), otherFist, otherOnInstrument);
    }

    /**
     * @return Where the given instrument is placed on an allay
     * @param atMouth Whether it's played at the mouth, for instruments missing from {@link #PLACEMENTS}
     */
    private static Placement placementOf(final ItemStack stack, final boolean atMouth) {
        for (final Map.Entry<Supplier<Item>, Placement> entry : PLACEMENTS.entrySet())
            if (stack.is(entry.getKey().get()))
                return entry.getValue();
        return atMouth ? MOUTH_DEFAULT : HANDS_DEFAULT;
    }

    /**
     * @return Where the allay's shoulder on the given side is on its body, in pixels
     */
    private static Vector3f shoulder(final HumanoidArm arm) {
        final Vector3f shoulder = new Vector3f(RIGHT_SHOULDER);
        if (arm == HumanoidArm.LEFT)
            shoulder.x = -shoulder.x;
        return shoulder;
    }

    /**
     * @return Where the allay's hand on the given arm grips the microphone stand's pole, in pixels in the stand-in's model
     */
    private static Vector3f grip(final HumanoidArm arm) {
        final Vector3f grip = new Vector3f(MICROPHONE_STAND_GRIP);
        if (arm == HumanoidArm.LEFT)
            grip.x = -grip.x;
        return grip;
    }

    /**
     * @return Where the stand-in's hand on the given arm is, in pixels in its model
     */
    private static Vector3f standInFist(final HumanoidArm arm) {
        final boolean right = arm == HumanoidArm.RIGHT;
        final ModelPart standInArm = right ? standIn.rightArm : standIn.leftArm;
        final Vector3f fist = new Vector3f(RIGHT_FIST);
        if (!right)
            fist.x = -fist.x;
        return new Quaternionf().rotationZYX(standInArm.zRot, standInArm.yRot, standInArm.xRot).transform(fist)
            .add(standInArm.x, standInArm.y, standInArm.z);
    }

    /**
     * Reaches the allay's given arm to where the stand-in's hand is on the instrument, or rests it if it's not on it
     * @param fist Where the stand-in's hand is, in pixels in its model
     */
    private static void reachOrRest(final ModelPart body, final HumanoidArm arm, final Vector3f fist, final boolean onInstrument) {
        final boolean right = arm == HumanoidArm.RIGHT;
        final ModelPart part = body.getChild(right ? "right_arm" : "left_arm");
        if (!onInstrument) {
            part.xRot = 0;
            part.yRot = 0;
            part.zRot = right ? FREE_ARM_OUT : -FREE_ARM_OUT;
            return;
        }

        final Vector3f target = new Vector3f(fist);
        toAllay(target);
        reach(part, target.sub(shoulder(arm)));
    }

    /**
     * @param point A point in the model of a player holding the instrument the given allay plays, in pixels from
     *              the neck
     * @return Where that point is on the allay's body, in pixels from its neck, as its instrument is placed on it;
     * null if it plays none
     */
    public static @Nullable Vector3f onAllay(final LivingEntity entity, final Vector3f point) {
        final HumanoidArm arm = playingArm(entity);
        if (arm == null)
            return null;
        final ItemStack played = entity.getItemInHand(
            (arm == ((Allay) entity).getMainArm()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        final Placement placement = placementOf(played, false);
        return new Vector3f(point).sub(placement.standInPoint()).mul(placement.scale).add(placement.allayPoint(arm));
    }

    /** Moves the given point from the stand-in's model to the allay's body, in pixels */
    private static void toAllay(final Vector3f point) {
        point.sub(standInPoint).mul(scale).add(allayPoint);
    }

    /** Points the given arm down its length towards the given direction */
    private static void reach(final ModelPart arm, final Vector3f direction) {
        direction.normalize();
        arm.xRot = (float) Math.asin(Mth.clamp(direction.z, -1, 1));
        arm.yRot = 0;
        arm.zRot = (float) Mth.atan2(-direction.x, direction.y);
    }

    /**
     * Holds an instrument in an allay's hands as it would be in those of a player playing it, the stand-in's.
     * Called by the held item layer once it moved to the hand, before it renders the item there.
     */
    public static void anchorHeld(final EntityModel<?> parentModel, final LivingEntity entity, final ItemStack stack,
                                  final HumanoidArm arm, final PoseStack poseStack) {
        if (!(parentModel instanceof AllayModel model) || (standIn == null) || (playingArm(entity) != arm))
            return;

        // Onto the allay's body, where the stand-in stands
        MouthHeldPose.backToBeforeHand(poseStack);
        model.root().translateAndRotate(poseStack);
        model.root().getChild("body").translateAndRotate(poseStack);
        poseStack.translate(allayPoint.x / 16, allayPoint.y / 16, allayPoint.z / 16);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-standInPoint.x / 16, -standInPoint.y / 16, -standInPoint.z / 16);
        for (final Map.Entry<Supplier<Item>, Vector3f> entry : ALLAY_ITEM_OFFSETS.entrySet())
            if (stack.is(entry.getKey().get())) {
                final Vector3f offset = entry.getValue();
                poseStack.translate(((arm == HumanoidArm.RIGHT) ? offset.x : -offset.x) / 16, offset.y / 16, offset.z / 16);
            }

        intoHand(entity, stack, arm, poseStack);
        rescaleItem(entity, stack, arm, poseStack);
    }

    /**
     * Draws an instrument from {@link #ALLAY_ITEM_SCALES} at its scale there rather than the one its item model gives
     * for the hand. It's scaled around where its item model places it from the hand, so it stays there.
     * Called in the hand, before the held item layer turns to draw the item from there.
     */
    private static void rescaleItem(final LivingEntity entity, final ItemStack stack, final HumanoidArm arm,
                                    final PoseStack poseStack) {
        Float allayScale = null;
        for (final Map.Entry<Supplier<Item>, Float> entry : ALLAY_ITEM_SCALES.entrySet())
            if (stack.is(entry.getKey().get()))
                allayScale = entry.getValue();
        if (allayScale == null)
            return;

        final boolean right = arm == HumanoidArm.RIGHT;
        final ItemTransform transform = Minecraft.getInstance().getItemRenderer()
            .getModel(stack, entity.level(), entity, entity.getId()).getTransforms()
            .getTransform(right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
        if (transform.scale.x() == 0)
            return;
        final float factor = allayScale / transform.scale.x();

        // Where the item model places the item, as the held item layer then gets there from the hand:
        // a pixel to the side, 2 down and 10 ahead, and turned over (see ItemInHandLayer#renderArmWithItem),
        // and the item model's translation, mirrored for the left hand (see ItemTransform#apply)
        final float x = (right ? transform.translation.x() : -transform.translation.x()) + (right ? 1 : -1) / 16f,
            y = transform.translation.y() + 0.125f,
            z = transform.translation.z() - 0.625f;
        final Vector3f pivot = new Vector3f(-x, -z, -y);

        poseStack.translate(pivot.x, pivot.y, pivot.z);
        poseStack.scale(factor, factor, factor);
        poseStack.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    /**
     * Moves from the stand-in's model into its given hand, where the instrument is drawn from, as the held item layer
     * does for players
     */
    private static void intoHand(final LivingEntity entity, final ItemStack stack, final HumanoidArm arm,
                                 final PoseStack poseStack) {
        // Turned in, for instruments held across the body
        poseStack.translate(turnPivot.x / 16, turnPivot.y / 16, turnPivot.z / 16);
        poseStack.mulPose(turnIn);
        poseStack.translate(-turnPivot.x / 16, -turnPivot.y / 16, -turnPivot.z / 16);

        HeldInstrumentAnchors.beforeHand(poseStack);
        standIn.translateToHand(arm, poseStack);
        HeldInstrumentAnchors.anchor(standIn, entity, stack, arm, poseStack);
    }
}
