package com.stump.songcraft_instruments.entity.performer;

import com.stump.songcraft_instruments.block.blockentity.LooperBlockEntity;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperPlayback;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperVolumeControls;
import com.stump.songcraft_instruments.block.blockentity.speaker.Speaker;
import com.stump.songcraft_instruments.entity.MusicListeners;
import com.stump.songcraft_instruments.entity.performer.BandSounds.DrumRole;
import com.stump.songcraft_instruments.entity.performer.BandSounds.Kind;
import com.stump.songcraft_instruments.entity.performer.BandTracks.Track;
import com.stump.songcraft_instruments.entity.performer.MobPerformers.MobInstrument;
import com.stump.songcraft_instruments.entity.performer.MobPerformers.SoundSet;
import com.stump.songcraft_instruments.entity.vehicle.LooperBoat;
import com.stump.songcraft_instruments.entity.vehicle.LooperMinecart;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CDampenNotesPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CNoteReleasePacket;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldNoteSoundPacketUtil;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.networking.packet.instrument.util.NoteSoundPacketUtil;
import com.stump.songcraft_instruments.recording.Recording;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import com.stump.songcraft_instruments.util.LooperUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * <p>Allays holding an instrument near a playing looper take over its tracks: while an allay plays a track,
 * the looper leaves it out and the allay plays its notes instead, on its own instrument, in the particle colors
 * they were recorded with, as loud as they were
 * recorded (and as the looper's volume sets them). Server side; each looper's playback has its own band.</p>
 * <ul>
 *     <li>An allay takes the first track no other allay plays that its instrument can play
 *     (see {@link BandTracks} for what a track is and their order). It keeps it until it lets go of
 *     its instrument, leaves, or the record changes; the looper then plays the track again.
 *     A player switches it to the next free track it can play by sneaking and using an empty hand on it.
 *     Allays remember their track and place in the line-up while they hold their instrument, even across reloads,
 *     and take them back when they rejoin a looper playing the same record, if they're free.</li>
 *     <li>Pitched instruments play any pitched track, folding notes past their range by octaves.
 *     Drums play drum tracks whose hits they have, or close stand-ins for them (see {@link BandSounds}).</li>
 *     <li>Drums play along with the rest of their kit, the drums of their instrument that make up a whole set
 *     together (see {@link BandSounds#kitsWith}), each hit on the allay's own drums when they have it.</li>
 *     <li>An allay keeps the sound type it plays its instrument with when that (with its kit) can play the track,
 *     and only switches to another of its instrument's when it can't.</li>
 *     <li>While they play, allays line up in front of the looper in the order they joined and hover there, rather than
 *     following their player or fetching items, facing out to the audience the way the looper does. They glance at a
 *     player who comes near for {@link #GLANCE_TICKS}, then face the audience again. They stay in the band, keeping
 *     their tracks, until they're let go of, even while the looper is stopped: an allay whose instrument is taken waits
 *     in its place {@link #LEAVE_TICKS} for another, and the band as long for a record taken out to be put back. A
 *     looper that's broken lets them go at once. They come back to the band as they're loaded again.</li>
 *     <li>Speakers paired to the looper relay what its allays play, as they relay the looper.</li>
 *     <li>Held notes play as held notes on held instruments. Tapped notes played on a held instrument are held
 *     until just after the track's next note starts ({@link #LEGATO_TICKS}), at most {@link #MAX_HOLD_TICKS},
 *     whenever the recorded key was let go of, and held notes played on a tapped instrument
 *     are stopped as they're let go.</li>
 * </ul>
 */
public final class AllayBand {

    /** How close an allay comes to join, as close as allays come to dance to music, and how far it may go once in */
    private static final double JOIN_RANGE = MusicListeners.ALLAY_DANCE_RANGE, KEEP_RANGE = 24;
    /** How often allays are checked on, in ticks */
    private static final int REFRESH_TICKS = 10;
    /**
     * How long after its band last checked on it while playing an allay may join another, in ticks: a looper that
     * plays may take the allays of one that stopped
     */
    private static final int CLAIM_TICKS = 40;
    /**
     * How long an allay whose instrument was taken waits in its place before it leaves, and how long the band waits
     * for a record taken out of the looper to be put back, in ticks: 10 seconds
     */
    private static final int LEAVE_TICKS = 20 * 10;
    /** How often an allay that was in a band as it was unloaded looks for its looper again, in ticks */
    private static final int HOME_CHECK_TICKS = 20;
    /** How long tapped notes played on held instruments are held, at least and at most, in ticks */
    private static final int MIN_HOLD_TICKS = 4, MAX_HOLD_TICKS = 40;
    /**
     * How long after the track's next note starts such a held note is let go of, in ticks, so the notes run into
     * each other smoothly rather than leaving a gap between them
     */
    private static final int LEGATO_TICKS = 4;


    //#region Claims

    /** The band each allay plays in, and when that band last checked on it */
    private record Claim(AllayBand band, long checkedAt) {}
    private static final Map<UUID, Claim> CLAIMS = new HashMap<>();

    /**
     * @return Whether the mob is in a looper's band, and so doesn't play on its own: while it plays a track,
     * also while the looper is stopped, and while it waits to leave
     */
    public static boolean isPlayingAlong(final Mob mob) {
        if (mob.level().isClientSide)
            return false;
        final Claim claim = CLAIMS.get(mob.getUUID());
        return (claim != null) && claim.band().isWithBand(mob, mob.level().getGameTime());
    }

    /** @return Whether the band checked on the allay lately while playing, so no other band may take it */
    private boolean isCurrent(final Claim claim, final Allay allay, final long now) {
        return (now - claim.checkedAt() <= CLAIM_TICKS) && plays(allay);
    }
    /** @return Whether the mob is still in the band: playing a track, or waiting in its place to leave */
    private boolean isWithBand(final Mob mob, final long now) {
        maintain(now);
        final Claim claim = CLAIMS.get(mob.getUUID());
        return (claim != null) && (claim.band() == this) && (mob instanceof Allay allay)
            && (plays(allay) || leaving.containsKey(allay));
    }

    /**
     * Lets go of the allay: it's no longer in the band
     * @param forget Whether it forgets the band, rather than coming back to it as it's loaded again: kept only when
     * the looper is gone, as it may only have been unloaded
     */
    private void letGo(final Allay allay, final boolean forget) {
        CLAIMS.computeIfPresent(allay.getUUID(), (uuid, claim) -> (claim.band() == this) ? null : claim);
        forget(allay);
        if (forget && allay.isAlive())
            MobPerformers.leaveHome(allay);
    }

    static void clearClaims() {
        CLAIMS.clear();
    }

    //#endregion


    //#region Line-up

    /**
     * How close a player must come for an allay playing along to glance at them, and how far off they must go again
     * to be glanced at again as they come back, in blocks: not over and over as they stand about at its edge
     */
    private static final double LOOK_RANGE = 8, LOOK_AWAY_RANGE = 10;
    /**
     * How long an allay playing along glances at a player who comes near before it faces the audience again,
     * in ticks
     */
    private static final int GLANCE_TICKS = 40;
    /**
     * How close to its place an allay playing along is held to be there, in blocks, and how fast it turns to face the
     * audience once it is, in degrees a tick: its body faces out the way the looper does, whichever way it flew in
     */
    private static final double IN_PLACE_DISTANCE = 1.5;
    private static final float TURN_SPEED = 15;

    /** Where the allays hover, worked out once a tick, and the game time it was worked out at */
    private final BandLineUp lineUp;
    private long placesAt = Long.MIN_VALUE;
    /** How they fly there */
    private final BandFlight flight = new BandFlight();

    /** The players near an allay playing along, and the one it glances at, until when */
    private static final class Gaze {
        Set<UUID> near = Set.of();
        @Nullable UUID glancingAt;
        long until;
    }
    private final Map<Allay, Gaze> gazes = new HashMap<>();

    /**
     * Keeps an allay in the band in its place in the line-up, facing out to the audience the way the looper faces
     * but for glancing at players who come near (see {@link #look}). Called after its brain has picked where to go
     * and look, before it moves and turns its head. Has an allay that was in a band as it was unloaded go back to it.
     */
    public static void stayWithBand(final Allay allay) {
        final long now = allay.level().getGameTime();
        final Claim claim = CLAIMS.get(allay.getUUID());
        if ((claim == null) || !claim.band().isWithBand(allay, now)) {
            if (!CLAIMS.containsKey(allay.getUUID()))
                returnHome(allay);
            return;
        }
        final AllayBand band = claim.band();
        final Vec3 place = band.placeOf(allay, now);
        if (place == null)
            return;

        band.flight.flyTo(allay, place, now, band.playback.host().getHostVehicle() != null);

        band.look(allay, place, now);
    }

    /**
     * Has an allay playing along face out to the audience, the way the looper faces, but for glancing at a player who
     * comes near for {@link #GLANCE_TICKS}: the nearest, if more come at once. Once in its place, its body turns
     * to the audience too. It's held there by small nudges, which the game takes for moving, and a moving mob's body
     * keeps facing the way it moves, its head turning only so far from it.
     */
    private void look(final Allay allay, final Vec3 place, final long now) {
        if (allay.position().distanceToSqr(place) < IN_PLACE_DISTANCE * IN_PLACE_DISTANCE) {
            final float yaw = Mth.approachDegrees(allay.getYRot(), facing().toYRot(), TURN_SPEED);
            allay.setYRot(yaw);
            allay.setYBodyRot(yaw);
        }
        final Gaze gaze = gazes.computeIfAbsent(allay, (key) -> new Gaze());
        Set<UUID> near = Set.of();
        Player newcomer = null;
        for (final Player player : allay.level().players()) {
            if (player.isSpectator() || !player.isAlive())
                continue;
            final double distance = player.distanceTo(allay);
            final boolean wasNear = gaze.near.contains(player.getUUID());
            if ((distance > LOOK_AWAY_RANGE) || (!wasNear && (distance > LOOK_RANGE)))
                continue;
            if (near.isEmpty())
                near = new HashSet<>();
            near.add(player.getUUID());
            if (!wasNear && ((newcomer == null) || (distance < newcomer.distanceTo(allay))))
                newcomer = player;
        }
        gaze.near = near;
        if (newcomer != null) {
            gaze.glancingAt = newcomer.getUUID();
            gaze.until = now + GLANCE_TICKS;
        }

        final Player glancedAt = ((gaze.glancingAt != null) && (now < gaze.until) && near.contains(gaze.glancingAt))
            ? allay.level().getPlayerByUUID(gaze.glancingAt) : null;
        if (glancedAt != null) {
            allay.getLookControl().setLookAt(glancedAt.getX(), glancedAt.getEyeY(), glancedAt.getZ());
        } else {
            gaze.glancingAt = null;
            final Vec3 ahead = place.add(Vec3.atLowerCornerOf(facing().getNormal()).scale(8));
            allay.getLookControl().setLookAt(ahead.x, allay.getEyeY(), ahead.z);
        }
    }

    /** Forgets how the allay was getting on in its place, as it leaves the band */
    private void forget(final Allay allay) {
        flight.forget(allay);
        gazes.remove(allay);
    }

    /** @return The way the band faces: the way the looper faces, out to its audience */
    private Direction facing() {
        return playback.host().getBandFacing();
    }

    /**
     * @return Where the allay hovers while it's in the band (see {@link BandLineUp#layOut}), or null if it isn't
     */
    private @Nullable Vec3 placeOf(final Allay allay, final long now) {
        if (placesAt != now) {
            placesAt = now;
            lineUp.layOut(allay.level(), line(), now);
        }
        return lineUp.placeOf(allay);
    }
    /**
     * @return The allays in the band, those waiting to leave too, in the order they joined: the order they line up
     * in
     */
    private List<Allay> line() {
        final Map<Allay, Long> orders = new HashMap<>();
        members.values().forEach((member) -> orders.put(member.allay, member.joinOrder()));
        leaving.forEach((allay, left) -> orders.put(allay, left.order()));
        final List<Allay> line = new ArrayList<>(orders.keySet());
        line.sort(Comparator.<Allay>comparingLong(orders::get).thenComparingInt(Allay::getId));
        return line;
    }

    //#endregion


    /**
     * An allay playing a track
     * @param soundIndex The sound type of its instrument it plays the track with
     * @param kit The sound types it plays: its own first, then the rest of its drum kit, if it plays drums of one
     * @param joinOrder When it joined the band, against the others: its place in the line-up
     */
    private record Member(Allay allay, Item item, MobInstrument instrument, int soundIndex, List<SoundSet> kit,
                          Map<SourceKey, List<Played>> sounding, long joinOrder) {}
    /** The sound types an allay plays a track with, as {@link Member#kit} */
    private record Choice(int soundIndex, List<SoundSet> kit) {}
    /** A sample an allay plays, at a pitch */
    private record Target(SoundSet sounds, int index, int pitch) {}
    /** A note of the track that sounds, as recorded */
    private record SourceKey(String soundType, int index, int pitch) {}
    /**
     * A note an allay plays for a note of the track
     * @param releaseAt When a held note it holds for a tapped one is let go of, or -1 for when the track's is
     * @param volume Its volume as recorded, before the looper's, for a {@link BandCapture}
     * @param performer The record's performer whose part it plays
     */
    private record Played(@Nullable NoteSound note, @Nullable HeldNoteSound held, NoteSoundMetadata meta, long releaseAt,
                          int volume, int performer) {}

    private final LooperPlayback playback;
    /** What takes down what the allays play, while a looper records over the record; null otherwise */
    private @Nullable BandCapture capture;
    private @Nullable Recording recording;
    private @Nullable BandTracks tracks;
    /** The hash of the recording, which allays remember their seats by */
    private int recordingHash;
    /** The allays playing, by the track they play */
    private final Map<Integer, Member> members = new HashMap<>();
    /**
     * An allay whose instrument was taken, waiting in its place in the line-up to leave, or to be handed another
     * @param order Its join order, kept if it takes a track again
     * @param leaveAt When it leaves
     */
    private record Leaving(long order, long leaveAt) {}
    private final Map<Allay, Leaving> leaving = new HashMap<>();
    /** When the record was found taken out of the looper, or -1 while it's still in */
    private long recordGoneAt = -1;
    /** The game time the band last checked on its allays at, as it does once a tick at most */
    private long maintainedAt = Long.MIN_VALUE;
    private long nextRefresh = 0;
    /** The join order of the next allay to join */
    private long nextJoinOrder = 0;
    /**
     * Whether the allays play without being heard, as the rest of the record is played through for the capture at
     * once (see {@link #playRestSilently}), and the game time it is for them meanwhile
     */
    private boolean silent = false;
    private long silentTime;

    public AllayBand(final LooperPlayback playback) {
        this.playback = playback;
        lineUp = new BandLineUp(playback);
    }

    /**
     * Has what the allays play taken down, as a looper recording over the record does, or stops it with null
     */
    public void setCapture(final @Nullable BandCapture capture) {
        this.capture = capture;
    }


    //#region Joining and leaving

    /**
     * Checks on the allays playing and lets nearby ones join, and lets go of held notes when due.
     * Called every tick the looper plays the recording.
     */
    public void tick(final Recording recording) {
        if (!(playback.host().getHostLevel() instanceof ServerLevel level))
            return;

        if (!adopt(recording)) {
            disband(true);
            setRecording(recording);
            nextRefresh = 0;
        }

        final long now = level.getGameTime();
        maintain(now);
        releaseDue(now);

        if (now < nextRefresh)
            return;
        nextRefresh = now + REFRESH_TICKS;
        refresh(level, now);
    }

    private void setRecording(final Recording recording) {
        this.recording = recording;
        tracks = new BandTracks(recording);
        recordingHash = recording.hashCode();
    }
    /**
     * Takes up the record as the one the band plays, if it's the one it plays, or another copy of it, as when
     * the record is put back in, so the allays keep their tracks
     * @return Whether it did
     */
    private boolean adopt(final Recording recording) {
        if ((recording == this.recording) && (tracks != null))
            return true;
        if ((this.recording == null) || (recording.hashCode() != recordingHash))
            return false;
        this.recording = recording;
        tracks = new BandTracks(recording);
        return true;
    }

    /**
     * Checks on the allays in the band, whether the looper plays or not: at most once a tick, every tick an allay
     * of the band or the looper ticks.
     * <ul>
     *     <li>A broken looper lets them all go at once. A record taken out lets them go once {@link #LEAVE_TICKS}
     *     have passed without it being put back.</li>
     *     <li>An allay that's dead, gone, too far off, or taken by another looper's band is let go of at once.</li>
     *     <li>An allay whose instrument was taken, or changed, waits in its place {@link #LEAVE_TICKS}, taking a track
     *     again if it's handed another instrument meanwhile.</li>
     * </ul>
     */
    private void maintain(final long now) {
        if ((maintainedAt == now) || (members.isEmpty() && leaving.isEmpty()))
            return;
        maintainedAt = now;

        final LooperPlayback.Host host = playback.host();
        if (host.isHostRemoved() || !(host.getHostLevel() instanceof ServerLevel level)) {
            disband(false);
            return;
        }

        final Recording current = host.getRecording();
        if ((current != null) && adopt(current)) {
            recordGoneAt = -1;
        } else if (recordGoneAt < 0) {
            recordGoneAt = now;
        } else if (now - recordGoneAt >= LEAVE_TICKS) {
            disband(true);
            return;
        }

        final Vec3 center = Vec3.atCenterOf(host.getSoundPos());
        for (final Iterator<Member> it = members.values().iterator(); it.hasNext(); ) {
            final Member member = it.next();
            final Allay allay = member.allay;
            final Claim claim = CLAIMS.get(allay.getUUID());
            final boolean takenAway = (claim == null) || (claim.band() != this);
            final boolean gone = !allay.isAlive() || allay.isRemoved() || (allay.level() != level);
            // From its place, as it trails a moving looper; from the looper if it has none yet
            final Vec3 place = lineUp.placeOf(allay);
            final boolean tooFar = allay.position().distanceToSqr((place != null) ? place : center)
                > KEEP_RANGE * KEEP_RANGE;
            final boolean changed = (MobPerformers.heldInstrument(allay) != member.item)
                || (MobPerformers.soundIndex(allay) != member.soundIndex);
            if (!takenAway && !gone && !tooFar && !changed)
                continue;

            // The looper takes the track back from its next note
            silence(member);
            it.remove();
            if (takenAway)
                forget(allay);
            else if (gone || tooFar)
                letGo(allay, tooFar);
            else
                leaving.put(allay, new Leaving(member.joinOrder(), now + LEAVE_TICKS));
        }

        final List<Allay> handedAnother = new ArrayList<>();
        for (final Iterator<Map.Entry<Allay, Leaving>> it = leaving.entrySet().iterator(); it.hasNext(); ) {
            final Map.Entry<Allay, Leaving> entry = it.next();
            final Allay allay = entry.getKey();
            final Claim claim = CLAIMS.get(allay.getUUID());
            if ((claim == null) || (claim.band() != this)) {
                it.remove();
                forget(allay);
            } else if (!allay.isAlive() || allay.isRemoved() || (allay.level() != level)) {
                it.remove();
                letGo(allay, false);
            } else if (now >= entry.getValue().leaveAt()) {
                it.remove();
                letGo(allay, true);
            } else if (MobPerformers.instrumentOf(allay) != null) {
                handedAnother.add(allay);
            }
        }
        if ((tracks != null) && (recordGoneAt < 0))
            handedAnother.forEach((allay) -> join(allay, now));
    }

    /**
     * Has an allay that was in the band as it was unloaded take its seat back
     * @return Whether it's in the band
     */
    private boolean rejoin(final Allay allay, final long now) {
        final LooperPlayback.Host host = playback.host();
        if (host.isHostRemoved()
                || (allay.distanceToSqr(Vec3.atCenterOf(host.getSoundPos())) > KEEP_RANGE * KEEP_RANGE))
            return false;
        final Recording current = host.getRecording();
        if (current == null)
            return false;
        if (!adopt(current)) {
            disband(true);
            setRecording(current);
        }
        if (plays(allay))
            return true;
        if (isClaimed(allay, now) || (members.size() >= tracks.size()))
            return false;
        join(allay, now);
        return plays(allay);
    }

    /**
     * Has an allay that was in a band as it was unloaded go back to it, once its looper is loaded too,
     * or forget it if the looper is gone or it can't
     */
    private static void returnHome(final Allay allay) {
        if (!(allay.level() instanceof ServerLevel level)
                || ((allay.tickCount + allay.getId()) % HOME_CHECK_TICKS != 0))
            return;
        final MobPerformers.Seat seat = MobPerformers.seat(allay);
        if ((seat == null) || !seat.hasHome())
            return;

        LooperPlayback looper = null;
        if (seat.looperPos() != null) {
            if (!level.isLoaded(seat.looperPos()))
                return;
            final LooperBlockEntity block = LooperUtil.getFromPos(level, seat.looperPos());
            if (block != null)
                looper = block.playback();
        } else {
            // Not found, it may not be loaded yet
            final Entity vehicle = level.getEntity(seat.vehicle());
            if (vehicle == null)
                return;
            if (vehicle instanceof LooperBoat boat)
                looper = boat.looper().playback();
            else if (vehicle instanceof LooperMinecart minecart)
                looper = minecart.looper().playback();
        }
        if ((looper == null) || !looper.band().rejoin(allay, level.getGameTime()))
            MobPerformers.leaveHome(allay);
    }

    private void refresh(final ServerLevel level, final long now) {
        final Vec3 center = Vec3.atCenterOf(playback.host().getSoundPos());
        for (final Member member : members.values())
            CLAIMS.put(member.allay.getUUID(), new Claim(this, now));

        if ((tracks == null) || (members.size() >= tracks.size()))
            return;

        final List<Allay> allays = level.getEntitiesOfClass(Allay.class, new AABB(center, center).inflate(JOIN_RANGE),
            (allay) -> allay.isAlive() && (allay.distanceToSqr(center) <= JOIN_RANGE * JOIN_RANGE)
                && (MobPerformers.instrumentOf(allay) != null) && !plays(allay) && !isClaimed(allay, now));
        // Allays coming back to their seats first, in their old order, so others don't take their tracks
        allays.sort(Comparator.<Allay>comparingLong((allay) -> {
                final MobPerformers.Seat seat = savedSeat(allay);
                return (seat == null) ? Long.MAX_VALUE : seat.order();
            })
            .thenComparingDouble((allay) -> allay.distanceToSqr(center)));

        for (final Allay allay : allays) {
            if (members.size() >= tracks.size())
                return;
            join(allay, now);
        }
    }

    /** @return Whether the allay already plays a track of this band: an allay plays one track at most */
    private boolean plays(final Allay allay) {
        return members.values().stream().anyMatch((member) -> member.allay == allay);
    }

    /** @return Whether the allay plays in another looper's band */
    private boolean isClaimed(final Allay allay, final long now) {
        final Claim claim = CLAIMS.get(allay.getUUID());
        return (claim != null) && (claim.band() != this) && claim.band().isCurrent(claim, allay, now);
    }

    /**
     * Has the allay take the first free track it can play, if any. One waiting to leave keeps its place in the line-up.
     */
    private void join(final Allay allay, final long now) {
        final MobInstrument instrument = MobPerformers.instrumentOf(allay);
        if (instrument == null)
            return;
        final Leaving left = leaving.get(allay);

        // Its old seat, if it's free and it can still play it
        final MobPerformers.Seat seat = savedSeat(allay);
        if ((seat != null) && (seat.track() < tracks.size()) && !members.containsKey(seat.track())) {
            final Choice choice = choose(instrument, MobPerformers.soundIndex(allay), tracks.get(seat.track()));
            if (choice != null) {
                nextJoinOrder = Math.max(nextJoinOrder, seat.order() + 1);
                seat(allay, instrument, seat.track(), choice, seat.order(), now);
                return;
            }
        }

        for (int i = 0; i < tracks.size(); i++) {
            if (members.containsKey(i))
                continue;
            final Choice choice = choose(instrument, MobPerformers.soundIndex(allay), tracks.get(i));
            if (choice == null)
                continue;

            seat(allay, instrument, i, choice, (left != null) ? left.order() : nextJoinOrder++, now);
            return;
        }
    }

    /** Has the allay play the track, and remembers where it sits */
    private void seat(final Allay allay, final MobInstrument instrument, final int trackIndex, final Choice choice,
                      final long order, final long now) {
        final Track track = tracks.get(trackIndex);
        MobPerformers.setSoundIndex(allay, choice.soundIndex());
        members.put(trackIndex, new Member(allay, MobPerformers.heldInstrument(allay), instrument, choice.soundIndex(),
            choice.kit(), new HashMap<>(), order));
        MobPerformers.setSeat(allay, seatAt(trackIndex, order));
        CLAIMS.put(allay.getUUID(), new Claim(this, now));
        leaving.remove(allay);
        // The allay plays the track's notes from here on; the looper's own still held would hang
        playback.releaseHeldNotesOf(track.performer(), track.instrumentId());
    }

    /** @return The seat of an allay playing the track in this band, at its place in the line-up */
    private MobPerformers.Seat seatAt(final int trackIndex, final long order) {
        final UUID vehicle = playback.host().getHostVehicle();
        return new MobPerformers.Seat(recordingHash, trackIndex, order,
            (vehicle == null) ? playback.host().getSoundPos().immutable() : null, vehicle);
    }

    /** @return The seat the allay remembers in a band playing this band's record, or null if it has none */
    private @Nullable MobPerformers.Seat savedSeat(final Allay allay) {
        final MobPerformers.Seat seat = MobPerformers.seat(allay);
        return ((seat != null) && (seat.recording() == recordingHash)) ? seat : null;
    }

    /**
     * Sneaking and using an empty hand on an allay playing along switches it to another track,
     * rather than taking its instrument back. Cancelled on the client as well, so it doesn't show the allay letting go.
     * @return The interaction's result if this handled it, or null to let it go on
     */
    public static @Nullable InteractionResult onInteract(final Player player, final Entity target, final InteractionHand hand) {
        if (!(target instanceof Allay allay) || !(allay instanceof IBandAllay bandAllay)
                || (hand != InteractionHand.MAIN_HAND)
                || !player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty())
            return null;

        final boolean clientSide = allay.level().isClientSide;
        if (!(clientSide ? bandAllay.songcraft_instruments$playsAlong() : isPlayingAlong(allay)))
            return null;

        if (!clientSide)
            CLAIMS.get(allay.getUUID()).band().switchTrack(allay, player);
        return InteractionResult.sidedSuccess(clientSide);
    }

    /**
     * Moves the allay to the next track after its own that no other allay plays and its instrument can play,
     * going around to the first after the last, and tells the player which it plays.
     * It keeps its place in the line-up.
     */
    private void switchTrack(final Allay allay, final Player player) {
        if (tracks == null)
            return;
        int from = -1;
        for (final Map.Entry<Integer, Member> entry : members.entrySet())
            if (entry.getValue().allay == allay)
                from = entry.getKey();
        if (from < 0)
            return;
        final Member member = members.get(from);

        for (int step = 1; step < tracks.size(); step++) {
            final int to = (from + step) % tracks.size();
            if (members.containsKey(to))
                continue;
            final Track track = tracks.get(to);
            final Choice choice = choose(member.instrument, MobPerformers.soundIndex(allay), track);
            if (choice == null)
                continue;

            // The looper takes the old track back from its next note
            silence(member);
            members.remove(from);
            MobPerformers.setSoundIndex(allay, choice.soundIndex());
            members.put(to, new Member(allay, member.item, member.instrument, choice.soundIndex(), choice.kit(),
                new HashMap<>(), member.joinOrder));
            MobPerformers.setSeat(allay, seatAt(to, member.joinOrder));
            playback.releaseHeldNotesOf(track.performer(), track.instrumentId());

            player.displayClientMessage(Component.translatable("songcraft_instruments.allay_band.track",
                performerName(track), instrumentName(track), to + 1, tracks.size()), true);
            return;
        }
        player.displayClientMessage(Component.translatable("songcraft_instruments.allay_band.no_other_track"), true);
    }

    private Component performerName(final Track track) {
        final List<Recording.Performer> performers = recording.performers();
        return ((track.performer() >= 0) && (track.performer() < performers.size()))
            ? Component.literal(performers.get(track.performer()).name())
            : Component.translatable("songcraft_instruments.allay_band.unknown_performer");
    }
    private static Component instrumentName(final Track track) {
        final ResourceLocation id = ResourceLocation.tryParse(track.instrumentId());
        final Item item = (id == null) ? null : BuiltInRegistries.ITEM.get(id);
        return ((item == null) || (item == Items.AIR))
            ? Component.literal(track.instrumentId())
            : item.getDescription();
    }

    /**
     * @return The sound type of the instrument to play the track with: the current one if it can,
     * or else the first that has all of the track's hits, or else the first that can; null if none can.
     * Drums play along with the rest of their kit, and don't turn to a melody just because one of their sound types
     * could play it (see {@link #strays}).
     */
    private static @Nullable Choice choose(final MobInstrument instrument, final int current, final Track track) {
        final List<SoundSet> soundSets = instrument.soundSets();
        if ((current >= 0) && (current < soundSets.size()))
            for (final List<SoundSet> kit : kitsOf(instrument, current))
                if (canPlay(kit, track, false))
                    return new Choice(current, kit);
        for (final boolean exactOnly : new boolean[] {true, false})
            for (int i = 0; i < soundSets.size(); i++)
                for (final List<SoundSet> kit : kitsOf(instrument, i))
                    if (canPlay(kit, track, exactOnly) && !strays(instrument, soundSets.get(i), track))
                        return new Choice(i, kit);
        return null;
    }

    /**
     * @return Whether turning to the given sound type for the track would have a drum play a melody it wasn't recorded with.
     * The Drum's Timpani is pitched: allays only play other melodies with it if it's the sound type they already play.
     */
    private static boolean strays(final MobInstrument instrument, final SoundSet sounds, final Track track) {
        return (track.kind() == Kind.PITCHED)
            && (BandSounds.kind(instrument.soundSets().get(0).location()) == Kind.DRUM)
            && !track.soundTypes().contains(sounds.location().toString());
    }

    /**
     * @return The kits the sound type plays in, each with it first and then the rest of the kit the instrument has;
     * the sound type alone if it's in none
     */
    private static List<List<SoundSet>> kitsOf(final MobInstrument instrument, final int index) {
        final SoundSet own = instrument.soundSets().get(index);
        final List<List<SoundSet>> kits = new ArrayList<>();
        for (final List<ResourceLocation> kit : BandSounds.kitsWith(own.location())) {
            final List<SoundSet> sets = new ArrayList<>(List.of(own));
            for (final ResourceLocation location : kit)
                for (final SoundSet sounds : instrument.soundSets())
                    if ((sounds != own) && sounds.location().equals(location) && !sets.contains(sounds))
                        sets.add(sounds);
            kits.add(sets);
        }
        if (kits.isEmpty())
            kits.add(List.of(own));
        return kits;
    }

    /** @return The hits the kit's drums have between them */
    private static DrumRole[] kitRoles(final List<SoundSet> kit) {
        return kit.stream()
            .map((sounds) -> BandSounds.roles(sounds.location()))
            .filter(Objects::nonNull)
            .flatMap(Arrays::stream)
            .toArray(DrumRole[]::new);
    }

    /**
     * @param exactOnly Whether the drums must have each of the track's hits, rather than a stand-in for it
     */
    private static boolean canPlay(final List<SoundSet> kit, final Track track, final boolean exactOnly) {
        final ResourceLocation soundType = kit.get(0).location();
        return switch (track.kind()) {
            case PITCHED -> BandSounds.kind(soundType) == Kind.PITCHED;
            case DRUM -> {
                final DrumRole[] drums = kitRoles(kit);
                yield (drums.length > 0)
                    && track.roles().stream().allMatch((role) -> BandSounds.playedAs(role, drums, exactOnly) != null);
            }
            // Pads of no known pitch are only played as they were recorded
            case PADS -> track.soundTypes().equals(Set.of(soundType.toString()));
            case UNKNOWN -> false;
        };
    }

    /**
     * Lets go of every allay, such as when the record changes or the looper is broken
     * @param forget Whether they forget the band, rather than coming back to it as they're loaded again
     * (see {@link #letGo})
     */
    private void disband(final boolean forget) {
        members.values().forEach((member) -> {
            silence(member);
            letGo(member.allay, forget);
        });
        leaving.keySet().forEach((allay) -> letGo(allay, forget));
        members.clear();
        leaving.clear();
        flight.clear();
        gazes.clear();
        recording = null;
        tracks = null;
        recordGoneAt = -1;
    }

    //#endregion


    //#region Playing

    /**
     * Plays a note of the recording through the allay playing its track, if any
     * @return Whether an allay plays it, so the looper leaves it out. Dampens are always left to the looper too,
     * as they stop the performer's other tracks as well.
     */
    public boolean takesOver(final Recording recording, final int[] note) {
        if ((recording != this.recording) || (tracks == null) || members.isEmpty())
            return false;

        if (note[Recording.TYPE] == Recording.TYPE_DAMPEN) {
            boolean dampened = false;
            for (final Map.Entry<Integer, Member> entry : members.entrySet()) {
                if (tracks.get(entry.getKey()).performer() == note[Recording.PERFORMER]) {
                    dampen(entry.getValue());
                    dampened = true;
                }
            }
            // The record's dampen is kept for the rest of the performer's part, and the allays' get one of their own
            if (dampened && (capture != null))
                capture.dampen(note[Recording.PERFORMER]);
            return false;
        }

        final int trackIndex = tracks.trackOf(note);
        final Member member = members.get(trackIndex);
        if ((member == null) || !member.allay.isAlive())
            return false;

        if (capture != null)
            capture.replaced(note);
        play(member, tracks.get(trackIndex), trackIndex, recording, note);
        return true;
    }

    private void play(final Member member, final Track track, final int trackIndex, final Recording recording, final int[] note) {
        final String soundType = recording.soundType(note);
        final SourceKey key = new SourceKey(soundType, note[Recording.SOUND_INDEX], note[Recording.PITCH]);

        // A let go of note stops what the allay plays for it. Held notes it holds for tapped ones are let go of
        // when the track's next note has started, as their time is up, not as the key was let go of
        if (!BandTracks.isAttack(note)) {
            final List<Played> played = member.sounding.get(key);
            if ((played != null) && !played.isEmpty() && played.stream().allMatch((sound) -> sound.releaseAt() >= 0))
                return;
            stop(member, member.sounding.remove(key), true);
            return;
        }
        // The same note again: a held one is let go of first, while a tapped one rings on
        stop(member, member.sounding.remove(key), false);

        final ResourceLocation location = ResourceLocation.tryParse(soundType);
        final boolean recordedHeld = note[Recording.TYPE] == Recording.TYPE_HELD;
        final NoteSound recorded = (location == null) ? null
            : BandSounds.recordedSound(location, note[Recording.SOUND_INDEX], recordedHeld);
        if (recorded == null)
            return;

        final List<Target> targets = translate(member.kit, track.kind(), location, recorded, note[Recording.PITCH]);
        if (targets.isEmpty())
            return;

        // A tapped note played on a held instrument is held until just after the track's next note starts
        final int tick = note[Recording.TIMESTAMP];
        final int next = tracks.nextOnset(trackIndex, tick);
        final long holdUntil = now(member)
            + ((next < 0) ? MAX_HOLD_TICKS : (Mth.clamp(next - tick, MIN_HOLD_TICKS, MAX_HOLD_TICKS) + LEGATO_TICKS));

        final int recordedVolume = Mth.clamp(note[Recording.VOLUME], 0, NoteSoundMetadata.MAX_VOLUME);
        final int volume = recordedVolume * playback.host().getVolume() / LooperVolumeControls.MAX_VOLUME;
        final int performer = note[Recording.PERFORMER];
        final List<Speaker> speakers = playback.getPairedSpeakers();
        final InitiatorID source = InitiatorID.fromEntity(member.allay);
        final List<Played> played = new ArrayList<>(targets.size());
        for (final Target target : targets) {
            final SoundSet sounds = target.sounds();
            final NoteSoundMetadata meta = new NoteSoundMetadata(member.allay.blockPosition(),
                NoteSoundMetadata.clampPitch(target.pitch()), volume, note[Recording.PARTICLE_COLOR],
                member.instrument.id(), Optional.empty());

            if (sounds.notes() != null) {
                final NoteSound sound = sounds.notes()[target.index()];
                if (!silent) {
                    NoteSoundPacketUtil.sendPlayerPlayNotePackets(member.allay, sound, meta);
                    speakers.forEach((speaker) -> speaker.playNote(sound, meta, source));
                }
                played.add(new Played(sound, null, meta, -1, recordedVolume, performer));
                if (capture != null)
                    capture.note(performer, sound, meta.pitch(), recordedVolume, meta.particleColor(), meta.instrumentId());
            } else {
                final HeldNoteSound sound = sounds.held()[target.index()];
                if (!silent) {
                    HeldNoteSoundPacketUtil.sendPlayerPlayNotePackets(member.allay, sound, meta, HeldSoundPhase.ATTACK);
                    speakers.forEach((speaker) -> speaker.playHeldNote(sound, meta, HeldSoundPhase.ATTACK, source));
                }
                played.add(new Played(null, sound, meta, recordedHeld ? -1 : holdUntil, recordedVolume, performer));
                if (capture != null)
                    capture.heldNote(performer, sound, true, meta.pitch(), recordedVolume, meta.particleColor(),
                        meta.instrumentId());
            }
        }
        member.sounding.put(key, played);
    }

    /**
     * @return The samples the allay's sound types play the recorded note with
     */
    private static List<Target> translate(final List<SoundSet> kit, final Kind kind, final ResourceLocation location,
                                          final NoteSound recorded, final int pitch) {
        // Played as recorded on the same sound type
        for (final SoundSet sounds : kit)
            if (sounds.location().equals(location))
                return (recorded.index < sounds.length())
                    ? List.of(new Target(sounds, recorded.index, pitch))
                    : List.of();

        final SoundSet own = kit.get(0);
        return switch (kind) {
            case PITCHED -> {
                final List<Target> targets = new ArrayList<>();
                for (final int midiNote : BandSounds.recordedNotes(recorded, pitch)) {
                    final int[] fit = BandSounds.fit(own, midiNote);
                    targets.add(new Target(own, fit[0], fit[1]));
                }
                yield targets;
            }
            case DRUM -> {
                final Target target = drumHit(kit, location, recorded.index, pitch);
                yield (target == null) ? List.of() : List.of(target);
            }
            case PADS, UNKNOWN -> List.of();
        };
    }

    /**
     * @return The sample of the allay's drums that plays the recorded hit: the same kind of hit, or else its closest
     * stand-in, from the first drums of the kit that have it. Several hits of that kind are spread over the drums'
     * own, keeping their order.
     */
    private static @Nullable Target drumHit(final List<SoundSet> kit, final ResourceLocation location, final int index,
                                            final int pitch) {
        final DrumRole[] from = BandSounds.roles(location);
        final DrumRole role = BandSounds.role(location, index);
        if ((from == null) || (role == null))
            return null;
        final DrumRole playedAs = BandSounds.playedAs(role, kitRoles(kit), false);
        if (playedAs == null)
            return null;

        int rank = 0, count = 0;
        for (int i = 0; i < from.length; i++) {
            if (from[i] != role)
                continue;
            if (i < index)
                rank++;
            count++;
        }

        for (final SoundSet sounds : kit) {
            final DrumRole[] to = BandSounds.roles(sounds.location());
            if (to == null)
                continue;
            final List<Integer> candidates = new ArrayList<>();
            for (int i = 0; i < Math.min(to.length, sounds.length()); i++)
                if (to[i] == playedAs)
                    candidates.add(i);
            if (candidates.isEmpty())
                continue;

            final int pick = (count <= 1) ? 0 : Math.round(rank * (candidates.size() - 1) / (float) (count - 1));
            return new Target(sounds, candidates.get(pick), pitch);
        }
        return null;
    }

    /**
     * Lets go of what the allay plays for a note
     * @param stopTapped Whether tapped notes are stopped too, rather than left to ring
     */
    private void stop(final Member member, final @Nullable List<Played> played, final boolean stopTapped) {
        if (played == null)
            return;
        final InitiatorID source = InitiatorID.fromEntity(member.allay);
        for (final Played note : played) {
            if (note.held() != null) {
                if (!silent) {
                    HeldNoteSoundPacketUtil.sendPlayerPlayNotePackets(member.allay, note.held(), note.meta(), HeldSoundPhase.RELEASE);
                    playback.getPairedSpeakers().forEach((speaker) ->
                        speaker.playHeldNote(note.held(), note.meta(), HeldSoundPhase.RELEASE, source));
                }
                if (capture != null)
                    capture.heldNote(note.performer(), note.held(), false, note.meta().pitch(), note.volume(),
                        note.meta().particleColor(), note.meta().instrumentId());
            }
            // Also stops the speakers' copies, which are named by the allay as their source
            else if (stopTapped && (note.note() != null)) {
                if (!silent && (member.allay.level() instanceof ServerLevel level))
                    S2CNoteReleasePacket.sendToLevel(new S2CNoteReleasePacket(Optional.of(member.allay.getId()),
                        source, note.note(), note.meta().pitch()), level);
                if (capture != null)
                    capture.release(note.performer(), note.note(), note.meta().pitch(), note.meta().instrumentId());
            }
        }
    }

    /**
     * Lets go of the held notes of tapped ones whose time is up
     */
    private void releaseDue(final long now) {
        for (final Member member : members.values()) {
            member.sounding.values().removeIf((played) -> {
                if (played.stream().noneMatch((note) -> (note.releaseAt() >= 0) && (note.releaseAt() <= now)))
                    return false;
                stop(member, played, false);
                return true;
            });
        }
    }

    /**
     * Lets go of every held note the allay plays, leaving tapped ones to ring
     */
    private void silence(final Member member) {
        member.sounding.values().forEach((played) -> stop(member, played, false));
        member.sounding.clear();
    }

    /**
     * Stops everything the allay plays, as the track's performer dampened their notes
     */
    private void dampen(final Member member) {
        silence(member);
        if (silent)
            return;
        // Speakers don't get the dampen packet, so their copies are released instead
        final InitiatorID source = InitiatorID.fromEntity(member.allay);
        playback.getPairedSpeakers().forEach((speaker) -> speaker.releaseHeldNotesFrom(source));
        if (member.allay.level() instanceof ServerLevel level)
            SCPacketHandler.sendToTracking(new S2CDampenNotesPacket(member.allay.getId()), level, member.allay.blockPosition());
    }

    /**
     * Lets go of every held note the allays play, as the looper stops, pauses or starts over
     */
    public void silenceAll() {
        members.values().forEach(this::silence);
    }

    /** @return The game time it is for the allay: made up while the band plays silently */
    private long now(final Member member) {
        return silent ? silentTime : member.allay.level().getGameTime();
    }

    /**
     * Plays the rest of the record through the allays at once, from the given tick to its end, without them being
     * heard, for the capture to take down: as a looper recording over the record is stopped before it ended,
     * its copy still has all of the allays' parts. Each note is played just as it would be heard, held notes let go
     * of when they'd be, and the allays let go of what they hold as the record ends.
     * What the allays are heard holding still is let go of for real afterwards, though not taken down again.
     * @param atTick Told the record's tick before the notes of each are played, for the capture to take them down at
     */
    public void playRestSilently(final Recording recording, final int fromTick, final IntConsumer atTick) {
        if ((capture == null) || (recording != this.recording) || (tracks == null) || members.isEmpty()
            || !(playback.host().getHostLevel() instanceof ServerLevel level))
            return;

        // What the allays are heard holding as they stop being heard
        final Map<Member, List<Played>> heard = new HashMap<>();
        members.values().forEach((member) -> heard.put(member, member.sounding.values().stream()
            .flatMap(List::stream).filter((played) -> played.held() != null).toList()));

        final long start = level.getGameTime();
        silent = true;
        try {
            for (int tick = fromTick; tick <= recording.length(); tick++) {
                atTick.accept(tick);
                silentTime = start + (tick - fromTick);
                releaseDue(silentTime);
                recording.forEachNoteAt(tick, (note) -> takesOver(recording, note));
            }
            // Let go of as the record ends, as they are when it's played through
            atTick.accept(recording.length());
            silenceAll();
        } finally {
            silent = false;
        }

        final BandCapture taking = capture;
        capture = null;
        heard.forEach((member, played) -> stop(member, played, false));
        capture = taking;
    }

    //#endregion
}
