package com.stump.songcraft_instruments.client.verdarach;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.capability.instrumentOpen.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.ModArmPose;
import com.stump.songcraft_instruments.client.PlayerAnimations;
import com.stump.songcraft_instruments.client.gui.instrument.gw2_verdarach.Gw2VerdarachScreen;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.stump.songcraft_instruments.client.PlayerAnimations.now;

/**
 * <p>Moves players like they're really playing the GW2 Verdarach.</p>
 * While the horn is open it's held up to the player's mouth the way it's played in Guild Wars 2: it's
 * {@link #anchorHeldHorn anchored} to their head rather than the hand holding it, standing upright with its mouthpiece
 * at their lips, its tube running down in front of their chest and looping round behind them, on the side of the
 * holding hand, up over their head to the bell, which points ahead above it.
 * The holding hand grips the tube just below the mouthpiece while the free arm is swung back out of the way.
 * The head only turns so far, for the horn not to swing into the player's body.
 * While notes are played the player crouches down into them.
 * <p>
 * The horn's placement (see {@code gw2_verdarach_played.json}) and where the hands grip it were worked out from
 * the horn's model, for a horn held in the left hand. Held in the right hand, everything is mirrored.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public class VerdarachPlaying {

    /**
     * Where the holding hand grips the horn's tube below the mouthpiece, in pixels in the head's space,
     * for a horn held in the left hand
     */
    private static final Vector3f TUBE_GRIP = new Vector3f(2.31f, 1.53f, -6.84f);
    /**
     * How far the free arm is swung back and out to the side, in radians, for a horn held in the left hand.
     * It swings back further as the player crouches, to keep the same angle to their leaning body.
     */
    private static final float FREE_ARM_BACK = 0.8f, FREE_ARM_OUT = 0.45f;
    /**
     * How far across the holding arm, in pixels, its hand grips the tube, for a horn held in the left hand.
     * The left arm runs from -1 to 3 across, so the tube runs through the middle of the fist.
     */
    private static final float GRIP_SIDE = 0.5f;
    /** How far down an arm its hand reaches, from the shoulder */
    private static final float ARM_REACH = 10;

    /** How far the head can look up or down and turn to each side with the horn at its mouth, in radians */
    private static final float HEAD_PITCH_LIMIT = (float) Math.toRadians(15), HEAD_YAW_LIMIT = (float) Math.toRadians(20);

    /** How long players stay crouched after their last note ended, in seconds, so they don't bob between notes */
    private static final double CROUCH_LINGER = 0.15;
    /** How far vanilla lowers a crouching player, in blocks */
    private static final float CROUCH_DROP = 0.125f;

    private static final Map<UUID, Playing> PLAYING = new HashMap<>();

    /** The crouch the player being rendered was lowered into, for it to be undone after */
    private static final PlayerAnimations.PoseLayer CROUCH = new PlayerAnimations.PoseLayer();

    /** Where the held item layer was before it moved to a hand, for a horn being played to be moved to the head instead */
    private static final Matrix4f beforeHandPose = new Matrix4f();
    private static final Matrix3f beforeHandNormal = new Matrix3f();

    private static final class Playing {
        int heldNotes;
        double lastNoteAt = Double.NEGATIVE_INFINITY;

        boolean isPlaying() {
            return heldNotes > 0 || now() - lastNoteAt < CROUCH_LINGER;
        }
    }


    @SubscribeEvent
    public static void onHeldNoteSoundPlayed(final HeldNoteSoundPlayedEvent event) {
        final Playing playing = getPlaying(event);
        if (playing == null)
            return;

        if (event.phase == HeldSoundPhase.ATTACK)
            playing.heldNotes++;
        else if (playing.heldNotes > 0)
            playing.heldNotes--;

        playing.lastNoteAt = now();
    }

    @SubscribeEvent
    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        final Playing playing = getPlaying(event);
        if (playing != null)
            playing.lastNoteAt = now();
    }

    private static Playing getPlaying(final InstrumentPlayedEvent<?> event) {
        if (!event.level().isClientSide || !event.isByPlayer()
            || !Gw2VerdarachScreen.INSTRUMENT_ID.equals(event.soundMeta().instrumentId()))
            return null;

        return PLAYING.computeIfAbsent(event.entityInfo().get().entity.getUUID(), (uuid) -> new Playing());
    }


    // Lowest priority, so that no other listener cancels the render after the player was lowered
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPreRenderPlayer(final RenderPlayerEvent.Pre event) {
        final Player player = event.getEntity();
        final Playing playing = PLAYING.get(player.getUUID());
        if (playing == null)
            return;

        if (!hasHornOpen(player)) {
            // Forget notes cut off by closing the horn
            PLAYING.remove(player.getUUID());
            return;
        }

        // Players already crouching are already lowered
        if (!playing.isPlaying() || player.isCrouching())
            return;

        // Set after vanilla read whether the player is crouching, and before it poses the model
        event.getRenderer().getModel().crouching = true;

        final PoseStack poseStack = event.getPoseStack();
        CROUCH.push(poseStack);
        poseStack.translate(0, -CROUCH_DROP, 0);
    }

    @SubscribeEvent
    public static void onPostRenderPlayer(final RenderPlayerEvent.Post event) {
        CROUCH.pop(event.getPoseStack());
    }

    @SubscribeEvent
    public static void onLevelUnload(final LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide())
            return;
        PLAYING.clear();
    }


    /**
     * Reaches the player's holding hand up to the horn at their mouth, swings the other back, and keeps their head from turning the horn
     * into their body. Called once vanilla posed the model, crouching included.
     */
    public static void pose(final HumanoidModel<?> model, final LivingEntity entity) {
        final boolean holdingRight;
        if (model.rightArmPose == ModArmPose.PLAYING_GW2_VERDARACH)
            holdingRight = true;
        else if (model.leftArmPose == ModArmPose.PLAYING_GW2_VERDARACH)
            holdingRight = false;
        else
            return;

        model.head.xRot = Mth.clamp(model.head.xRot, -HEAD_PITCH_LIMIT, HEAD_PITCH_LIMIT);
        model.head.yRot = Mth.clamp(model.head.yRot, -HEAD_YAW_LIMIT, HEAD_YAW_LIMIT);
        model.hat.copyFrom(model.head);

        // Held in the right hand, everything is mirrored
        final float mirror = holdingRight ? -1 : 1;
        final Vector3f tube = inModel(model.head, new Vector3f(TUBE_GRIP).mul(mirror, 1, 1));

        final ModelPart holdingArm = holdingRight ? model.rightArm : model.leftArm,
            freeArm = holdingRight ? model.leftArm : model.rightArm;
        reach(holdingArm, mirror * GRIP_SIDE, tube);

        // Swinging the right arm out to the side takes a positive roll, and the left a negative one
        freeArm.xRot = FREE_ARM_BACK + model.body.xRot;
        freeArm.yRot = 0;
        freeArm.zRot = mirror * FREE_ARM_OUT;
    }

    /**
     * @return Where the given point in the given part's space is in the model's
     */
    private static Vector3f inModel(final ModelPart part, final Vector3f point) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)
            .transform(point, new Vector3f())
            .add(part.x, part.y, part.z);
    }

    /**
     * Rotates the given arm for its hand to reach the given point in the model's space
     * @param gripSide How far across the arm the hand grips, in pixels
     */
    private static void reach(final ModelPart arm, final float gripSide, final Vector3f target) {
        final Vector3f toTarget = target.sub(arm.x, arm.y, arm.z);

        // How far down the arm the target is, taking the grip off to the side into account
        final float down = Math.min(
            Mth.sqrt(Math.max(toTarget.lengthSquared() - gripSide * gripSide, 1e-4f)),
            ARM_REACH
        );

        // Raise the arm for the hand to be as high as the target...
        final float xRot = -(float) Math.acos(Mth.clamp(toTarget.y / down, -1, 1));
        // ...then turn it towards the target
        final float handX = gripSide, handZ = down * Mth.sin(xRot);
        final float yRot = Mth.wrapDegrees((float) Math.toDegrees(
            Math.atan2(handZ, handX) - Math.atan2(toTarget.z, toTarget.x)
        )) * Mth.DEG_TO_RAD;

        arm.xRot = xRot;
        arm.yRot = yRot;
        arm.zRot = 0;
    }


    /**
     * Notes where the held item layer is before it moves to a hand, for {@link #anchorHeldHorn} to go back to.
     */
    public static void beforeHand(final PoseStack poseStack) {
        final PoseStack.Pose pose = poseStack.last();
        beforeHandPose.set(pose.pose());
        beforeHandNormal.set(pose.normal());
    }

    /**
     * Holds a horn being played up to the player's mouth, rather than letting it follow the arm holding it.
     * Called by the held item layer once it moved to the given arm's hand, before it renders the item there.
     */
    public static void anchorHeldHorn(final EntityModel<?> parentModel, final LivingEntity entity,
                                      final HumanoidArm arm, final PoseStack poseStack) {
        if (!(parentModel instanceof HumanoidModel<?> model))
            return;
        if (((arm == HumanoidArm.RIGHT) ? model.rightArmPose : model.leftArmPose) != ModArmPose.PLAYING_GW2_VERDARACH)
            return;

        final PoseStack.Pose pose = poseStack.last();
        pose.pose().set(beforeHandPose);
        pose.normal().set(beforeHandNormal);
        model.head.translateAndRotate(poseStack);
    }


    /**
     * @return Whether the given player has a GW2 Verdarach open in their hand
     */
    private static boolean hasHornOpen(final Player player) {
        if (!InstrumentOpenProvider.isOpen(player) || !InstrumentOpenProvider.isItem(player))
            return false;

        final InteractionHand hand = InstrumentOpenProvider.getHand(player);
        return (hand != null) && player.getItemInHand(hand).is(ModItems.GW2_VERDARACH.get());
    }
}
