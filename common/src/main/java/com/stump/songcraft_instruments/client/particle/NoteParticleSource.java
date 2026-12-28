package com.stump.songcraft_instruments.client.particle;

import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.mob.AllayHeldInstruments;
import com.stump.songcraft_instruments.client.mob.MobInstrumentPoses;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.particle.ModParticles;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Map;
import java.util.function.Supplier;

/**
 * <p>Spawns the note particles of notes played by an entity where the sound comes out of the instrument.</p>
 * Most instruments are held in front of the chest, so their notes come out there. The 3D held instruments
 * have their notes come out of their bell, or the microphone's head, instead.
 * Instruments played as blocks always have their notes come out of the player's chest, for it to show who plays them.
 * Grown humanoid mobs hold instruments as players do (see {@link MobInstrumentPoses}), so their notes come out of
 * the same places. Allays hold them as a smaller player would, placed on their own small body
 * (see {@link AllayHeldInstruments}), so their notes come out of those places as moved onto it.
 * <p>
 * The sources were worked out from the instruments' models and their third person display settings, as they're
 * held in the right hand while played. Held in the left hand, they're mirrored.
 */
public abstract class NoteParticleSource {

    /**
     * How far notes are scattered around their source, in blocks, for the default chest source, for instrument
     * sources, and for those of allays, which are much smaller
     */
    private static final double CHEST_SPREAD = 0.30, SOURCE_SPREAD = 0.20, ALLAY_SPREAD = 0.12;
    /**
     * How large note particles are, those of the GW2 Verdarach, whose big bell sits far from the player,
     * and those of allays, which are much smaller than players
     */
    private static final double DEFAULT_SIZE = 0.15, VERDARACH_SIZE = 0.25, ALLAY_SIZE = 0.125;

    /** Where the neck is above the feet, in blocks, standing and crouching (vanilla lowers the model by 4.2 pixels and the whole player by 0.125) */
    private static final double STANDING_NECK = 1.501, CROUCHING_NECK = STANDING_NECK - 4.2 / 16 - 0.125;
    /** Where an allay's neck is above its feet, in blocks */
    private static final double ALLAY_NECK = 4.5 / 16;
    /**
     * Where the default chest source is in the player model's space, in pixels relative to the neck,
     * as {@link #chestSource} puts it for players
     */
    private static final Vector3f CHEST = new Vector3f(0, (float) (STANDING_NECK - 1.3) * 16, -0.6f * 16);
    /** Where notes come out of an allay holding no instrument it plays, ahead of its chest, in pixels from its neck */
    private static final Vector3f ALLAY_CHEST = new Vector3f(0, 1, -4);

    /**
     * Where the sound comes out of instruments held at the body, in pixels in the player model's space,
     * relative to the neck: x towards the player's left, y down, and -z forward. For instruments held in the right hand.
     */
    private static final Map<Supplier<Item>, Vector3f> BODY_SOURCES = Map.of(
        // The bell, turned up at the bottom of the horn
        ModItems.SAXOPHONE::get, new Vector3f(-0.7f, 1, -11.5f),
        // The bell, facing forward ahead of the mouthpiece
        ModItems.TROMBONE::get, new Vector3f(-1.6f, -3.6f, -14f),
        // The bell, opening out to the side opposite the holding hand
        ModItems.NIGHTWIND_HORN::get, new Vector3f(7.5f, 0, -12.6f),
        // The microphone's head, at the mouth
        ModItems.MICROPHONE::get, new Vector3f(-0.6f, -1, -8),
        // Where the strings are plucked, over the bass's body
        ModItems.GW2_BASS::get, new Vector3f(-3, 6.5f, -10.5f),
        // The open far end, down and ahead of the mouth
        ModItems.XIAO::get, new Vector3f(-2, 10.5f, -12)
    );

    /**
     * Where the GW2 Verdarach's bell is, in pixels in the head's space, for a horn held in the left hand.
     * It's held to the mouth and anchored to the head (see {@link com.stump.songcraft_instruments.client.animation.playing.VerdarachPlaying}),
     * its bell pointing ahead above the head, on the side of the holding hand.
     */
    private static final Vector3f VERDARACH_BELL = new Vector3f(4, -11, -15);
    /** How far the head can turn with the Verdarach at the mouth, in radians, as in VerdarachPlaying */
    private static final float VERDARACH_HEAD_PITCH_LIMIT = (float) Math.toRadians(15),
        VERDARACH_HEAD_YAW_LIMIT = (float) Math.toRadians(20);


    /**
     * Spawns a note particle for a note played by the given entity
     * @param rgb The packed color of the particle
     */
    public static void spawn(final Level level, final Entity initiator, final int rgb) {
        Vec3 source = null;
        double size = DEFAULT_SIZE;
        if (initiator instanceof Player player) {
            source = instrumentSource(player);
            if (playedItem(player).is(ModItems.GW2_VERDARACH.get()))
                size = VERDARACH_SIZE;
        } else if (initiator instanceof Mob mob) {
            source = mobInstrumentSource(mob);
            if (mob instanceof Allay)
                size = ALLAY_SIZE;
        }

        final double spread = (initiator instanceof Allay) ? ALLAY_SPREAD : (source == null) ? CHEST_SPREAD : SOURCE_SPREAD;
        if (source == null)
            source = (initiator instanceof Allay allay) ? toWorld(allay, ALLAY_CHEST, ALLAY_NECK) : chestSource(initiator);

        level.addParticle(
            ModParticles.CUSTOM_NOTE.get(),
            source.x + (level.random.nextDouble() - 0.5) * spread,
            source.y + (level.random.nextDouble() - 0.5) * spread,
            source.z + (level.random.nextDouble() - 0.5) * spread,
            rgb,    // dx = packed color
            size,   // dy = size
            0       // dz unused
        );
    }

    /**
     * @return In front of the entity's chest, where most instruments are held
     */
    private static Vec3 chestSource(final Entity entity) {
        // A mob's body can face away from where it last moved, while it stands turning to look around
        final double radians = Math.toRadians((entity instanceof LivingEntity living) ? living.yBodyRot : entity.getYRot());
        return new Vec3(
            entity.getX() - Math.sin(radians) * 0.6,
            entity.getY() + 1.3,
            entity.getZ() + Math.cos(radians) * 0.6
        );
    }

    /**
     * @return Where the sound comes out of the item instrument the given player is playing,
     * or null to use the default chest source, such as for block instruments
     */
    private static Vec3 instrumentSource(final Player player) {
        final ItemStack stack = playedItem(player);
        if (stack.isEmpty())
            return null;

        final InteractionHand hand = InstrumentOpenProvider.getHand(player);
        final HumanoidArm arm = (hand == InteractionHand.MAIN_HAND) ? player.getMainArm() : player.getMainArm().getOpposite();

        if (stack.is(ModItems.GW2_VERDARACH.get()))
            return verdarachSource(player, arm);

        return bodySource(player, stack, arm, player.isCrouching());
    }

    /**
     * @return Where the sound comes out of the instrument the given mob holds up to play,
     * or null to use the default chest source, such as for babies, which are drawn smaller
     */
    private static @Nullable Vec3 mobInstrumentSource(final Mob mob) {
        final HumanoidArm arm = MobInstrumentPoses.playingArm(mob);
        if ((arm == null) || mob.isBaby())
            return null;
        if (mob instanceof Allay)
            return allaySource(mob, mob.getItemInHand((arm == mob.getMainArm()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND), arm);

        return bodySource(mob, mob.getItemInHand((arm == mob.getMainArm()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND),
            arm, mob.isCrouching());
    }

    /**
     * @return Where the sound comes out of the given instrument the given allay plays in the given arm: where it
     * would come out for a player, or their chest, moved onto the allay as its instrument is.
     * Null if its instrument wasn't placed yet.
     */
    private static @Nullable Vec3 allaySource(final Mob allay, final ItemStack stack, final HumanoidArm arm) {
        Vector3f point = null;
        if (stack.is(ModItems.GW2_VERDARACH.get())) {
            // With the head facing ahead, as the allay barely turns it while playing
            point = new Vector3f(VERDARACH_BELL);
            if (arm == HumanoidArm.RIGHT)
                point.x = -point.x;
        }
        for (final Map.Entry<Supplier<Item>, Vector3f> entry : BODY_SOURCES.entrySet())
            if (stack.is(entry.getKey().get())) {
                point = new Vector3f(entry.getValue());
                if (arm == HumanoidArm.LEFT)
                    point.x = -point.x;
            }

        final Vector3f onAllay = AllayHeldInstruments.onAllay(allay, (point != null) ? point : CHEST);
        return (onAllay == null) ? null : toWorld(allay, onAllay, ALLAY_NECK);
    }

    /**
     * @return Where the sound comes out of the given instrument held at the body in the given arm,
     * or null if it's not one held at the body
     */
    private static Vec3 bodySource(final LivingEntity entity, final ItemStack stack, final HumanoidArm arm,
                                   final boolean crouching) {
        for (final Map.Entry<Supplier<Item>, Vector3f> entry : BODY_SOURCES.entrySet()) {
            if (!stack.is(entry.getKey().get()))
                continue;

            final Vector3f point = new Vector3f(entry.getValue());
            if (arm == HumanoidArm.LEFT)
                point.x = -point.x;

            return toWorld(entity, point, crouching);
        }

        return null;
    }

    /**
     * @return The item instrument the given player has open, or an empty stack when they have none open,
     * such as when playing a block instrument
     */
    private static ItemStack playedItem(final Player player) {
        if (!InstrumentOpenProvider.isOpen(player) || !InstrumentOpenProvider.isItem(player))
            return ItemStack.EMPTY;

        final InteractionHand hand = InstrumentOpenProvider.getHand(player);
        return (hand == null) ? ItemStack.EMPTY : player.getItemInHand(hand);
    }

    private static Vec3 verdarachSource(final Player player, final HumanoidArm arm) {
        final Vector3f point = new Vector3f(VERDARACH_BELL);
        if (arm == HumanoidArm.RIGHT)
            point.x = -point.x;

        // Turn along with the head, as far as it can turn with the horn at its mouth
        final float pitch = Mth.clamp(player.getXRot() * Mth.DEG_TO_RAD,
            -VERDARACH_HEAD_PITCH_LIMIT, VERDARACH_HEAD_PITCH_LIMIT);
        final float yaw = Mth.clamp(Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot) * Mth.DEG_TO_RAD,
            -VERDARACH_HEAD_YAW_LIMIT, VERDARACH_HEAD_YAW_LIMIT);
        point.rotateX(pitch).rotateY(yaw);

        // Players crouch into the notes they play on it
        return toWorld(player, point, true);
    }

    /**
     * @param point A point in the player model's space, in pixels relative to the neck
     * @return Where the given point is in the world, for the given player or humanoid mob
     */
    private static Vec3 toWorld(final LivingEntity player, final Vector3f point, final boolean crouching) {
        return toWorld(player, point, crouching ? CROUCHING_NECK : STANDING_NECK);
    }

    /**
     * @param point A point in the entity model's space, in pixels relative to the neck
     * @param neck How high the neck is above the entity's feet, in blocks
     * @return Where the given point is in the world
     */
    private static Vec3 toWorld(final LivingEntity player, final Vector3f point, final double neck) {
        final double left = point.x / 16, up = -point.y / 16, forward = -point.z / 16;

        final double bodyYaw = Math.toRadians(player.yBodyRot);
        final double sin = Math.sin(bodyYaw), cos = Math.cos(bodyYaw);

        return new Vec3(
            player.getX() + left * cos - forward * sin,
            player.getY() + neck + up,
            player.getZ() + left * sin + forward * cos
        );
    }
}
