package com.stump.songcraft_instruments.client.mob;

import com.stump.songcraft_instruments.client.animation.playing.VerdarachPlaying;
import com.stump.songcraft_instruments.client.animation.pose.ModArmPose;
import com.stump.songcraft_instruments.client.platform.ClientServices;
import com.stump.songcraft_instruments.item.AnimalCallItem;
import com.stump.songcraft_instruments.item.BellChimesItem;
import com.stump.songcraft_instruments.item.ConcertinaItem;
import com.stump.songcraft_instruments.item.DrumItem;
import com.stump.songcraft_instruments.item.DrumsetBlockItem;
import com.stump.songcraft_instruments.item.FluteItem;
import com.stump.songcraft_instruments.item.Gw2BassItem;
import com.stump.songcraft_instruments.item.Gw2VerdarachItem;
import com.stump.songcraft_instruments.item.HeldStringInstrumentItem;
import com.stump.songcraft_instruments.item.InstrumentItem;
import com.stump.songcraft_instruments.item.KalimbaItem;
import com.stump.songcraft_instruments.item.KeyboardBlockItem;
import com.stump.songcraft_instruments.item.KotoBlockItem;
import com.stump.songcraft_instruments.item.MicrophoneInstrumentItem;
import com.stump.songcraft_instruments.item.MicrophoneStandBlockItem;
import com.stump.songcraft_instruments.item.NightwindHornItem;
import com.stump.songcraft_instruments.item.OcarinaItem;
import com.stump.songcraft_instruments.item.SaxophoneItem;
import com.stump.songcraft_instruments.item.SteelDrumItem;
import com.stump.songcraft_instruments.item.SynthItem;
import com.stump.songcraft_instruments.item.WindInstrumentItem;
import com.stump.songcraft_instruments.item.XiaoItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * <p>Has humanoid mobs (zombies, skeletons, piglins...) hold the instruments they carry the way players hold them
 * while playing, rather than out in front like a weapon.</p>
 * Mob renderers don't ask items for an arm pose as the player's does, so the pose is put on the model once the mob's own
 * animation posed it, for the held item layer to anchor the instrument to, and taken off again once the mob is drawn:
 * a renderer's model is shared by every mob it draws.
 * @see com.stump.songcraft_instruments.mixins.optional.LivingEntityRendererMixin
 */
public abstract class MobInstrumentPoses {

    /**
     * Arm poses of instruments held up to the mouth in the hands, rather than anchored to the head:
     * the head looks ahead while playing them, so it doesn't turn into them
     */
    private static final Set<ArmPose> HANDS_AT_MOUTH_POSES = Set.of(ModArmPose.PLAYING_WIND_INSTRUMENT,
        ModArmPose.PLAYING_SAXOPHONE, ModArmPose.PLAYING_NIGHTWIND_HORN_INSTRUMENT, ModArmPose.PLAYING_MICROPHONE);
    /** Arm poses of all instruments played at the mouth */
    public static final Set<ArmPose> MOUTH_POSES = Set.of(ModArmPose.PLAYING_WIND_INSTRUMENT,
        ModArmPose.PLAYING_SAXOPHONE, ModArmPose.PLAYING_NIGHTWIND_HORN_INSTRUMENT, ModArmPose.PLAYING_MICROPHONE,
        ModArmPose.PLAYING_OCARINA, ModArmPose.PLAYING_XIAO, ModArmPose.PLAYING_FLUTE, ModArmPose.PLAYING_ANIMAL_CALL,
        ModArmPose.PLAYING_GW2_VERDARACH);
    /** How far the head can turn while playing an instrument held up to the mouth in the hands, in radians */
    private static final float HANDS_AT_MOUTH_HEAD_LIMIT = 0.15f;

    /**
     * Where a mob's right and left hands hold the microphone stand's pole, in pixels from its neck: low enough on it
     * for its outstretched arms to just reach
     */
    private static final org.joml.Vector3f MICROPHONE_POLE_RIGHT_GRIP = new org.joml.Vector3f(-0.75f, 8, -6.5f),
        MICROPHONE_POLE_LEFT_GRIP = new org.joml.Vector3f(0.75f, 9.5f, -6.5f);

    /** The model posed for the mob being drawn, and its arm poses from before */
    private static @Nullable HumanoidModel<?> posedModel;
    private static ArmPose savedRightPose, savedLeftPose;

    /**
     * @return The arm pose a player playing the given item gets, or null if it's not an instrument.
     * Instruments played as blocks are held out in front with both hands, as players play them once placed.
     */
    private static @Nullable ArmPose poseFor(final ItemStack stack) {
        final Item item = stack.getItem();
        // Subclasses come before the classes they extend
        if (item instanceof Gw2BassItem)
            return ModArmPose.PLAYING_GW2_BASS;
        if (item instanceof NightwindHornItem)
            return ModArmPose.PLAYING_NIGHTWIND_HORN_INSTRUMENT;
        if (item instanceof SaxophoneItem)
            return ModArmPose.PLAYING_SAXOPHONE;
        if (item instanceof Gw2VerdarachItem)
            return ModArmPose.PLAYING_GW2_VERDARACH;
        // Including the trombone
        if (item instanceof WindInstrumentItem)
            return ModArmPose.PLAYING_WIND_INSTRUMENT;
        if (item instanceof HeldStringInstrumentItem)
            return ModArmPose.PLAYING_HELD_STRINGS;
        if (item instanceof OcarinaItem)
            return ModArmPose.PLAYING_OCARINA;
        if (item instanceof XiaoItem)
            return ModArmPose.PLAYING_XIAO;
        if (item instanceof SteelDrumItem)
            return ModArmPose.PLAYING_STEEL_DRUM;
        if (item instanceof KalimbaItem)
            return ModArmPose.PLAYING_KALIMBA;
        if (item instanceof DrumItem)
            return ModArmPose.PLAYING_DRUM;
        if (item instanceof SynthItem)
            return ModArmPose.PLAYING_SYNTH;
        if (item instanceof FluteItem)
            return ModArmPose.PLAYING_FLUTE;
        if (item instanceof ConcertinaItem)
            return ModArmPose.PLAYING_CONCERTINA;
        if (item instanceof BellChimesItem)
            return ModArmPose.PLAYING_BELL_CHIMES;
        if (item instanceof AnimalCallItem)
            return ModArmPose.PLAYING_ANIMAL_CALL;
        if (item instanceof MicrophoneInstrumentItem)
            return ModArmPose.PLAYING_MICROPHONE;
        if (item instanceof InstrumentItem)
            return ModArmPose.PLAYING_ITEM_INSTRUMENT;
        if ((item instanceof KeyboardBlockItem) || (item instanceof DrumsetBlockItem) || (item instanceof KotoBlockItem)
            || (item instanceof MicrophoneStandBlockItem))
            return ModArmPose.PLAYING_BLOCK_INSTRUMENT;
        return null;
    }

    /**
     * @return Whether the given item is an instrument mobs can hold and play, as an item or as a block
     */
    public static boolean isInstrument(final ItemStack stack) {
        return poseFor(stack) != null;
    }

    /**
     * @return Whether the given mob holds the given instrument up as it plays it, so it should show as being played
     * (see {@link com.stump.songcraft_instruments.client.item.ModItemPredicates}): only humanoid mobs
     * and allays do (see {@link AllayHeldInstruments})
     */
    public static boolean isPlayedBy(final LivingEntity entity, final ItemStack stack) {
        if (!(entity instanceof Mob mob))
            return false;

        final ItemStack played = (poseFor(mob.getMainHandItem()) != null) ? mob.getMainHandItem() : mob.getOffhandItem();
        if ((played != stack) || (poseFor(stack) == null))
            return false;

        if (mob instanceof Allay)
            return true;
        return (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob) instanceof LivingEntityRenderer<?, ?> renderer)
            && (renderer.getModel() instanceof HumanoidModel<?>);
    }

    /**
     * @return The arm the given mob holds an instrument up to play in, or null if it holds none
     * (see {@link #isPlayedBy})
     */
    public static @Nullable HumanoidArm playingArm(final LivingEntity entity) {
        if (!(entity instanceof Mob mob))
            return null;
        if (isPlayedBy(mob, mob.getMainHandItem()))
            return mob.getMainArm();
        if (isPlayedBy(mob, mob.getOffhandItem()))
            return mob.getMainArm().getOpposite();
        return null;
    }

    /**
     * Poses the arms of a humanoid mob holding an instrument. Called once the model was set up for the mob.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void pose(final EntityModel<?> entityModel, final LivingEntity entity) {
        if (!(entity instanceof Mob mob) || !(entityModel instanceof HumanoidModel model))
            return;

        HumanoidArm arm = mob.getMainArm();
        ArmPose pose = poseFor(mob.getMainHandItem());
        if (pose == null) {
            pose = poseFor(mob.getOffhandItem());
            arm = arm.getOpposite();
        }
        if (pose == null)
            return;

        posedModel = model;
        savedRightPose = model.rightArmPose;
        savedLeftPose = model.leftArmPose;

        final boolean right = arm == HumanoidArm.RIGHT;
        model.rightArmPose = right ? pose : ArmPose.EMPTY;
        model.leftArmPose = right ? ArmPose.EMPTY : pose;

        // Starts from arms at rest, as vanilla does before posing them, then sways them the same way after
        rest(model.rightArm);
        rest(model.leftArm);
        ClientServices.CLIENT.applyArmPose(pose, model, mob, arm);
        // The microphone stand stands with its microphone at the mouth: hold its pole
        if ((pose == ModArmPose.PLAYING_BLOCK_INSTRUMENT)
            && (right ? mob.getMainHandItem() : mob.getOffhandItem()).getItem() instanceof MicrophoneStandBlockItem) {
            gripPole(model.rightArm, MICROPHONE_POLE_RIGHT_GRIP, -1);
            gripPole(model.leftArm, MICROPHONE_POLE_LEFT_GRIP, 1);
        }
        final float age = mob.tickCount + Minecraft.getInstance().getFrameTime();
        AnimationUtils.bobModelPart(model.rightArm, age, 1);
        AnimationUtils.bobModelPart(model.leftArm, age, -1);

        // The Verdarach is held up at the head, with the arms reaching to it
        if (pose == ModArmPose.PLAYING_GW2_VERDARACH)
            VerdarachPlaying.pose(model, mob);
        // Mobs look around, which would turn their face into instruments held up to the mouth in their hands
        if (HANDS_AT_MOUTH_POSES.contains(pose)) {
            model.head.xRot = Mth.clamp(model.head.xRot, -HANDS_AT_MOUTH_HEAD_LIMIT, HANDS_AT_MOUTH_HEAD_LIMIT);
            model.head.yRot = Mth.clamp(model.head.yRot, -HANDS_AT_MOUTH_HEAD_LIMIT, HANDS_AT_MOUTH_HEAD_LIMIT);
        }

        // The ocarina also steadies the head
        model.hat.copyFrom(model.head);
        if (model instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(model.rightArm);
            playerModel.leftSleeve.copyFrom(model.leftArm);
        }
    }

    /**
     * Gives a layer drawn over the mob's model, such as a drowned's outer skin or a stray's clothing,
     * the pose the mob's model was given, as the layer poses its own copy of the model the mob's usual way.
     * Called once the layer set its model up.
     */
    public static void poseLayer(final EntityModel<?> parentModel, final EntityModel<?> layerModel) {
        if ((parentModel != posedModel) || (posedModel == null) || !(layerModel instanceof HumanoidModel<?> layer))
            return;

        layer.rightArmPose = posedModel.rightArmPose;
        layer.leftArmPose = posedModel.leftArmPose;
        layer.rightArm.copyFrom(posedModel.rightArm);
        layer.leftArm.copyFrom(posedModel.leftArm);
        layer.head.copyFrom(posedModel.head);
        layer.hat.copyFrom(posedModel.hat);
        if (layer instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(layer.rightArm);
            playerModel.leftSleeve.copyFrom(layer.leftArm);
        }
    }

    /**
     * Points the given arm at the given spot on the microphone stand's pole
     * @param side -1 for the right arm, 1 for the left: the middle of the arm is a pixel that way from its shoulder
     */
    private static void gripPole(final ModelPart arm, final org.joml.Vector3f grip, final float side) {
        final org.joml.Vector3f direction = new org.joml.Vector3f(grip).sub(arm.x + side, arm.y, arm.z).normalize();
        arm.xRot = (float) Math.asin(Mth.clamp(direction.z, -1, 1));
        arm.yRot = 0;
        arm.zRot = (float) Mth.atan2(-direction.x, direction.y);
    }

    private static void rest(final ModelPart arm) {
        arm.xRot = 0;
        arm.yRot = 0;
        arm.zRot = 0;
    }

    /**
     * Puts back the arm poses of the model posed for the mob that was just drawn
     */
    public static void restore() {
        if (posedModel == null)
            return;

        posedModel.rightArmPose = savedRightPose;
        posedModel.leftArmPose = savedLeftPose;
        posedModel = null;
    }
}
