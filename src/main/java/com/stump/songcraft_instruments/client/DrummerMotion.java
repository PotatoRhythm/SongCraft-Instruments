package com.stump.songcraft_instruments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.block.blockentity.drumset.DrumsetMotion;
import com.stump.songcraft_instruments.capability.instrumentOpen.InstrumentOpenProvider;
import com.stump.songcraft_instruments.util.DampedSpring;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * <p>Moves players like they're really drumming, every hit landing in their body as they play it.</p>
 * Their head bobs along to the beat: a firm nod on every snare and a smaller one on every kick, with
 * the hi-hat ticking it along in between. Every hit sets the head and body moving rather than jerking them
 * into place, so they swing into each nod and ease back out of it, flowing along with fast fills. Snares, toms and crashes pump their body forward,
 * and they glance over towards whichever cymbal they crash or ride, cocking their head its way.
 * Underneath it all they sway gently side to side while they play.
 * Everything settles back to standing still once they've stopped playing for a moment.
 * <p>Players can stand anywhere around the drumset, so their arms are left alone.</p>
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public class DrummerMotion {
    // Angles are in radians for the head and degrees for the whole body, and timings are in seconds

    /** How hard the quietest notes move players, compared to the loudest */
    private static final float SOFTEST_HIT = 0.45f;

    /**
     * How far players nod their head down on a full hit, and how fast it swings.
     * Damped enough to ease back up without bobbing past where it started.
     */
    private static final float NOD_ANGLE = 0.13f;
    private static final double NOD_RATE = 3.2, NOD_DAMPING = 0.75;
    /** How far players pump their body forward on a full hit, and how fast it swings */
    private static final float PUMP_ANGLE = 2f;
    private static final double PUMP_RATE = 2.5, PUMP_DAMPING = 0.8;
    /** The furthest nods and pumps build up to over fast fills */
    private static final double MAX_NOD = 1.4, MAX_PUMP = 1.2;

    /** How far players turn and cock their head towards a cymbal they hit, and how fast, without overshooting */
    private static final float LOOK_TURN = 0.3f, LOOK_TILT = 0.07f;
    private static final double LOOK_RATE = 1.6, LOOK_DAMPING = 1;
    /** How long players keep looking towards a cymbal, and how far to their side it must be to look all the way */
    private static final double LOOK_HOLD = 1;
    private static final float FULL_LOOK_ANGLE = 70;
    /**
     * How fast players nod to the ride and glance over at it, and how long they keep looking.
     * Riding is steady timekeeping rather than an accent, so the head moves slowly and lingers.
     */
    private static final double RIDE_NOD_RATE = 1.6, RIDE_NOD_DAMPING = 0.85;
    private static final double RIDE_LOOK_RATE = 0.8, RIDE_LOOK_HOLD = 1.6;
    /** How far players nod to the ride and glance over at it */
    private static final double RIDE_NOD = 0.35, MAX_RIDE_NOD = 0.6;
    private static final float RIDE_LOOK = 0.5f;

    /** How far players lean to each side as they sway, and how long a full sway takes */
    private static final float SWAY_ANGLE = 0.4f, SWAY_PERIOD = 2.4f;
    /** How long the sway takes to fade in as players start playing, and to settle once they stop */
    private static final double FADE_IN_TIME = 0.3, FADE_OUT_TIME = 1.5;
    /** How long players keep swaying after their last hit */
    private static final double KEEP_SWAYING_TIME = 2.5;

    private static final Map<UUID, Drummer> DRUMMERS = new HashMap<>();

    /** Whether the player being rendered was moved, for its pose to be restored after */
    private static boolean moved;
    /** The player being rendered, and how their head nods, turns and tilts, for their model to be posed by */
    private static Player renderedPlayer;
    private static float renderedNod, renderedTurn, renderedTilt;
    /**
     * The model whose head was tilted, for it to be straightened back up after.
     * Nothing else resets a head's roll, and the model is shared by all players.
     */
    private static HumanoidModel<?> tiltedModel;

    private static final class Drummer {
        final DampedSpring nod = new DampedSpring(NOD_RATE, NOD_DAMPING),
            pump = new DampedSpring(PUMP_RATE, PUMP_DAMPING),
            rideNod = new DampedSpring(RIDE_NOD_RATE, RIDE_NOD_DAMPING);
        final Glance look = new Glance(LOOK_RATE, LOOK_HOLD), rideLook = new Glance(RIDE_LOOK_RATE, RIDE_LOOK_HOLD);

        double lastHitAt = Double.NEGATIVE_INFINITY;
        /** How much players are swaying, from 0 standing still to 1 swaying fully */
        double activity;
        double updatedAt = now();

        void update(final double now) {
            final double delta = Math.max(0, now - updatedAt);
            updatedAt = now;

            nod.advance(delta);
            rideNod.advance(delta);
            pump.advance(delta);
            look.update(now, delta);
            rideLook.update(now, delta);

            final boolean active = now - lastHitAt < KEEP_SWAYING_TIME;
            final double fadeStep = delta / (active ? FADE_IN_TIME : FADE_OUT_TIME);
            activity = Mth.clamp(activity + (active ? fadeStep : -fadeStep), 0, 1);
        }

        boolean isStill() {
            return (activity <= 0) && isSettled(nod) && isSettled(rideNod) && isSettled(pump)
                && isSettled(look.spring) && isSettled(rideLook.spring);
        }

        /** How far the head is nodded down, by the beat and the ride together */
        double nod() {
            return Mth.clamp(nod.position, -0.3, MAX_NOD) + Mth.clamp(rideNod.position, -0.2, MAX_RIDE_NOD);
        }

        /** How far the head is turned towards a cymbal, from -1 all the way left to 1 all the way right */
        float look() {
            return Mth.clamp((float) (look.spring.position + rideLook.spring.position), -1, 1);
        }

        private static boolean isSettled(final DampedSpring spring) {
            return Math.abs(spring.position - spring.target) < 1e-3 && Math.abs(spring.velocity) < 1e-2;
        }
    }


    /**
     * A glance towards a cymbal, which turns the head over and holds it there for a moment before turning back
     */
    private static final class Glance {
        final DampedSpring spring;
        final double hold;
        double until = Double.NEGATIVE_INFINITY;

        Glance(final double rate, final double hold) {
            // Damped just enough not to swing past the cymbal
            spring = new DampedSpring(rate, LOOK_DAMPING);
            this.hold = hold;
        }

        void update(final double now, final double delta) {
            if (now >= until)
                spring.target = 0;
            spring.advance(delta);
        }
    }


    /**
     * Moves the given player along with a note they played on the given drumset.
     * Called once the drumset itself was hit, for it to tell which cymbal the note struck.
     * @param note The note's index, as laid out on the drumset's screen
     * @param volume The note's volume, from 0 to 1
     */
    public static void onHit(final Player player, final DrumsetBlockEntity drumset, final int note, final float volume) {
        final double now = now();
        final Drummer drummer = DRUMMERS.computeIfAbsent(player.getUUID(), (uuid) -> new Drummer());
        drummer.update(now);
        drummer.lastHitAt = now;

        final float hit = SOFTEST_HIT + (1 - SOFTEST_HIT) * Mth.clamp(volume, 0, 1);

        switch (note) {
            case DrumsetMotion.BASS, DrumsetMotion.BASS_2 -> move(drummer, hit * 0.4, hit * 0.35);
            case DrumsetMotion.SNARE, DrumsetMotion.SNARE_2 -> move(drummer, hit, hit * 0.8);
            case DrumsetMotion.GHOST, DrumsetMotion.GHOST_2, DrumsetMotion.CROSS_STICK -> move(drummer, hit * 0.25, 0);
            case DrumsetMotion.HIGH_TOM, DrumsetMotion.MID_TOM, DrumsetMotion.LOW_TOM -> move(drummer, hit * 0.6, hit * 0.5);

            case DrumsetMotion.CRASH -> {
                move(drummer, hit * 1.2, hit);
                lookTowards(drummer.look, player, drumset, drumset.getMotion().lastCrash(), 1, now);
            }
            case DrumsetMotion.RIDE -> {
                drummer.rideNod.impulse(hit * RIDE_NOD, MAX_RIDE_NOD);
                lookTowards(drummer.rideLook, player, drumset, DrumsetMotion.RIDE_CYMBAL, RIDE_LOOK, now);
            }

            case DrumsetMotion.HI_HAT_CLOSED -> move(drummer, hit * 0.2, 0);
            case DrumsetMotion.HI_HAT_OPEN -> move(drummer, hit * 0.45, hit * 0.2);
            case DrumsetMotion.HI_HAT_FOOT -> move(drummer, hit * 0.15, hit * 0.2);

            default -> {}
        }
    }

    private static void move(final Drummer drummer, final double nod, final double pump) {
        drummer.nod.impulse(nod, MAX_NOD);
        drummer.pump.impulse(pump, MAX_PUMP);
    }

    /**
     * Has the given player glance towards the given cymbal of the drumset, as far as given
     */
    private static void lookTowards(final Glance glance, final Player player, final DrumsetBlockEntity drumset,
                                    final int cymbal, final float amount, final double now) {
        drumset.getCymbalPosition(cymbal).ifPresent((position) -> {
            final Vec3 towards = position.subtract(player.position());
            if (towards.horizontalDistanceSqr() < 1e-4)
                return;

            // Yaw turns players to their right as it grows, as does a head's Y rotation
            final float yaw = (float) Math.toDegrees(Math.atan2(-towards.x, towards.z));
            final float side = Mth.clamp(Mth.wrapDegrees(yaw - player.yBodyRot) / FULL_LOOK_ANGLE, -1, 1);

            glance.spring.target = side * amount;
            glance.until = now + glance.hold;
        });
    }


    // Lowest priority, so that no other listener cancels the render after the player was moved
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPreRenderPlayer(final RenderPlayerEvent.Pre event) {
        straightenHead();
        renderedPlayer = null;

        final Player player = event.getEntity();
        final Drummer drummer = DRUMMERS.get(player.getUUID());
        if (drummer == null)
            return;

        if (!InstrumentOpenProvider.isOpen(player)) {
            DRUMMERS.remove(player.getUUID());
            return;
        }

        drummer.update(now());
        if (drummer.isStill()) {
            DRUMMERS.remove(player.getUUID());
            return;
        }

        final float look = drummer.look();
        renderedPlayer = player;
        renderedNod = NOD_ANGLE * (float) drummer.nod();
        renderedTurn = LOOK_TURN * look;
        // A head's positive roll drops its left ear, so a look to the right tilts it the other way
        renderedTilt = -LOOK_TILT * look;

        final float activity = ease(drummer.activity);
        final float sway = activity * SWAY_ANGLE
            * Mth.sin((player.tickCount + event.getPartialTick()) / 20f / SWAY_PERIOD * Mth.TWO_PI);
        final float pump = PUMP_ANGLE * (float) Mth.clamp(drummer.pump.position, -0.3, MAX_PUMP);

        final PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        moved = true;

        // Lean about the player's feet, facing the way their body does
        final float bodyRot = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(pump));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyRot));
    }

    @SubscribeEvent
    public static void onPostRenderPlayer(final RenderPlayerEvent.Post event) {
        straightenHead();
        renderedPlayer = null;

        if (!moved)
            return;

        event.getPoseStack().popPose();
        moved = false;
    }

    @SubscribeEvent
    public static void onLevelUnload(final LevelEvent.Unload event) {
        DRUMMERS.clear();
        renderedPlayer = null;
        tiltedModel = null;
    }


    /**
     * Nods, turns and tilts the head of the player being rendered along with their drumming.
     * Called once their model has been posed for rendering.
     */
    public static void moveHead(final HumanoidModel<?> model, final LivingEntity entity) {
        if (entity != renderedPlayer)
            return;

        model.head.xRot += renderedNod;
        model.head.yRot += renderedTurn;
        // The roll is set rather than added onto, as nothing resets it between frames
        model.head.zRot = renderedTilt;
        model.hat.copyFrom(model.head);
        tiltedModel = model;
    }

    /**
     * Straightens back up the head of whichever model was last tilted, so that no other player rendered with it
     * keeps the tilt
     */
    private static void straightenHead() {
        if (tiltedModel == null)
            return;

        tiltedModel.head.zRot = 0;
        tiltedModel.hat.zRot = 0;
        tiltedModel = null;
    }


    /**
     * Eases a fade so that what it fades starts and settles softly
     */
    private static float ease(final double fade) {
        return (float) (fade * fade * (3 - 2 * fade));
    }

    private static double now() {
        return System.nanoTime() / 1e9;
    }
}
