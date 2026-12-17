package com.stump.songcraft_instruments.entity;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperPlayback;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperVolumeControls;
import com.stump.songcraft_instruments.block.blockentity.speaker.Speaker;
import com.stump.songcraft_instruments.entity.BandSounds.DrumRole;
import com.stump.songcraft_instruments.entity.BandSounds.Kind;
import com.stump.songcraft_instruments.entity.BandTracks.Track;
import com.stump.songcraft_instruments.entity.MobPerformers.MobInstrument;
import com.stump.songcraft_instruments.entity.MobPerformers.SoundSet;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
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
 *     <li>While they play, allays line up in front of the looper in the order they joined and hover there,
 *     rather than following their player or fetching items, facing the way the looper does or looking at
 *     the nearest player. When the looper stops, such as when it's paused, they wait there a minute
 *     ({@link #WAIT_TICKS}) before they wander off, keeping their tracks.</li>
 *     <li>Speakers paired to the looper relay what its allays play, as they relay the looper.</li>
 *     <li>Held notes play as held notes on held instruments. Tapped notes played on a held instrument are held
 *     until just after the track's next note starts ({@link #LEGATO_TICKS}), at most {@link #MAX_HOLD_TICKS},
 *     whenever the recorded key was let go of, and held notes played on a tapped instrument
 *     are stopped as they're let go.</li>
 * </ul>
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
public final class AllayBand {

    /** How close an allay comes to join, as close as allays come to dance to music, and how far it may go once in */
    private static final double JOIN_RANGE = MusicListeners.ALLAY_DANCE_RANGE, KEEP_RANGE = 16;
    /** How often allays are checked on, in ticks */
    private static final int REFRESH_TICKS = 10;
    /** How long after its band last checked on it an allay may join another, in ticks */
    private static final int CLAIM_TICKS = 40;
    /**
     * How long allays wait at a looper that stopped playing, such as when it's paused, before they wander off,
     * in ticks: a minute. A looper that plays may still take them once {@link #CLAIM_TICKS} have passed.
     */
    private static final int WAIT_TICKS = 20 * 60;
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
     * @return Whether the mob plays a looper's track, and so doesn't play on its own: also while it waits at a looper
     * that stopped playing for it to play again, for up to {@link #WAIT_TICKS}
     */
    public static boolean isPlayingAlong(final Mob mob) {
        final Claim claim = CLAIMS.get(mob.getUUID());
        return (claim != null) && claim.band().isWaiting(claim, mob, mob.level().getGameTime());
    }

    /** @return Whether the band checked on the allay lately, so no other band may take it */
    private boolean isCurrent(final Claim claim, final long now) {
        return (now - claim.checkedAt() <= CLAIM_TICKS) && hasMember(claim);
    }
    /**
     * @return Whether the allay is still with the band: checked on lately, or waiting for the looper to play again
     * while it still holds its instrument and the looper is still there
     */
    private boolean isWaiting(final Claim claim, final Mob mob, final long now) {
        if (isCurrent(claim, now))
            return true;
        return (now - claim.checkedAt() <= WAIT_TICKS) && hasMember(claim) && !playback.host().isHostRemoved()
            && members.values().stream().anyMatch((member) -> (member.allay == mob)
                && (MobPerformers.heldInstrument(mob) == member.item));
    }
    private boolean hasMember(final Claim claim) {
        return members.values().stream().anyMatch((member) -> CLAIMS.get(member.allay.getUUID()) == claim);
    }

    static void clearClaims() {
        CLAIMS.clear();
    }

    //#endregion


    //#region Line-up

    /** How far in front of the looper the middle of the band is, and how far apart its allays are across, in blocks */
    private static final double FRONT_DISTANCE = 3, SPACING = 1.5;
    /** How much further back each allay out from the middle of its row is than the one inside it, in blocks */
    private static final double STEP_BACK = 0.75;
    /** How high above the looper's base the band hovers, in blocks */
    private static final double HEIGHT = 1.5;
    /** The most allays in a row; a bigger band stacks into a pyramid, and how far apart its rows are, in blocks */
    private static final int ROW_SIZE = 5;
    private static final double ROW_HEIGHT = 1;
    /** How fast an allay flies to its place: as fast as allays follow their player, to keep up with moving vehicles */
    private static final float PLACE_SPEED = 2.25f;
    /** How close to its place an allay flies itself the last of the way rather than path there, in blocks */
    private static final double STEER_DISTANCE = 1.5;
    /** How much of the way to its place an allay steering itself goes each tick, and how much of its drift it keeps */
    private static final double STEER = 0.15, DRIFT = 0.5;
    /** How close a player must be for an allay playing along to look at them */
    private static final double LOOK_RANGE = 8;

    /**
     * Keeps an allay playing along in its place in the band's line, and has it look at the nearest player,
     * or out to the audience, the way the looper faces. Called after its brain has picked where to go and look,
     * before it moves and turns its head.
     */
    public static void stayWithBand(final Allay allay) {
        final Claim claim = CLAIMS.get(allay.getUUID());
        if ((claim == null) || !claim.band().isWaiting(claim, allay, allay.level().getGameTime()))
            return;
        final AllayBand band = claim.band();
        final Vec3 place = band.placeOf(allay);
        if (place == null)
            return;

        // Flies to its place, wherever its brain would rather take it (its player, items, a stroll),
        // pathing there from afar and steering itself in close, to hold still right in its place
        final Brain<?> brain = allay.getBrain();
        if (allay.position().distanceToSqr(place) > STEER_DISTANCE * STEER_DISTANCE) {
            final BlockPos block = BlockPos.containing(place);
            final boolean headingThere = brain.getMemory(MemoryModuleType.WALK_TARGET)
                .map((target) -> target.getTarget().currentBlockPosition().equals(block))
                .orElse(false);
            if (!headingThere)
                brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(block, PLACE_SPEED, 0));
        } else {
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            allay.getNavigation().stop();
            allay.setDeltaMovement(allay.getDeltaMovement().scale(DRIFT).add(place.subtract(allay.position()).scale(STEER)));
        }

        final Player player = allay.level().getNearestPlayer(allay, LOOK_RANGE);
        if (player != null) {
            allay.getLookControl().setLookAt(player.getX(), player.getEyeY(), player.getZ());
        } else {
            final Vec3 ahead = place.add(Vec3.atLowerCornerOf(band.facing().getNormal()).scale(8));
            allay.getLookControl().setLookAt(ahead.x, allay.getEyeY(), ahead.z);
        }
    }

    /** @return The way the band faces: the way the looper faces, out to its audience */
    private Direction facing() {
        return playback.host().getBandFacing();
    }

    /**
     * @return Where the allay hovers while it plays: in an arc in front of the looper, across the way it faces,
     * stacking into a pyramid past {@link #ROW_SIZE} allays.
     * The middle one or two of a row are the furthest forward, and each allay out from them a step further back;
     * the allays take them front to back in the order they joined, the first in the middle.
     * A place blocked by blocks moves up, then to the looper's back.
     * Null if the allay isn't in the band.
     */
    private @Nullable Vec3 placeOf(final Allay allay) {
        final List<Integer> order = new ArrayList<>(members.keySet());
        order.sort(Comparator.comparingLong((track) -> members.get(track).joinOrder()));
        int index = -1;
        for (int i = 0; i < order.size(); i++)
            if (members.get(order.get(i)).allay == allay)
                index = i;
        if (index < 0)
            return null;

        final Level level = allay.level();
        final Vec3 looper = Vec3.atBottomCenterOf(playback.host().getSoundPos());
        final Vec3 forward = Vec3.atLowerCornerOf(facing().getNormal()),
            side = Vec3.atLowerCornerOf(facing().getClockWise().getNormal());
        // Rows of at most 5, as few as fit the band, the lower ones taking any extra: 7 allays are 4 below 3.
        // Each row is centered on the looper
        final int count = order.size(), rows = (count + ROW_SIZE - 1) / ROW_SIZE;
        int row = 0, slot = index, rowCount = count / rows + ((count % rows > 0) ? 1 : 0);
        while (slot >= rowCount) {
            slot -= rowCount;
            row++;
            rowCount = count / rows + ((row < count % rows) ? 1 : 0);
        }
        // Front to back in the order they joined: the first of the row in the middle, the furthest forward,
        // then out to either side by turns
        final double fromMiddle = frontToBack(slot, rowCount);
        // 0 for the middle one or two, 1 for those next to them, and so on
        final int stepsOut = (int) Math.abs(fromMiddle);
        final double across = fromMiddle * SPACING, height = HEIGHT + row * ROW_HEIGHT,
            ahead = FRONT_DISTANCE - stepsOut * STEP_BACK;
        for (final double front : new double[] {ahead, -ahead})
            for (final double up : new double[] {height, height + 1}) {
                final Vec3 place = looper.add(forward.scale(front)).add(side.scale(across)).add(0, up, 0);
                if (level.noCollision(allay.getType().getDimensions().makeBoundingBox(place)))
                    return place;
            }
        return looper.add(0, height + 1, 0);
    }

    /**
     * @param slot Which of a row's places, front to back
     * @param rowCount How many allays the row has
     * @return How far across from the row's middle the place is, in places: the middle first, then out to the right
     * and left by turns
     */
    private static double frontToBack(final int slot, final int rowCount) {
        final double middle = (rowCount - 1) / 2.0;
        final Integer[] columns = new Integer[rowCount];
        for (int i = 0; i < rowCount; i++)
            columns[i] = i;
        // Nearest the middle first; of two as near, the one to the right (further across) first
        Arrays.sort(columns, Comparator.<Integer>comparingDouble((column) -> Math.abs(column - middle))
            .thenComparing(Comparator.reverseOrder()));
        return columns[slot] - middle;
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

        if ((recording != this.recording) || (tracks == null)) {
            disband();
            this.recording = recording;
            tracks = new BandTracks(recording);
            recordingHash = recording.hashCode();
        }

        final long now = level.getGameTime();
        releaseDue(now);

        if (now < nextRefresh)
            return;
        nextRefresh = now + REFRESH_TICKS;
        refresh(level, now);
    }

    private void refresh(final ServerLevel level, final long now) {
        final Vec3 center = Vec3.atCenterOf(playback.host().getSoundPos());

        for (final Iterator<Map.Entry<Integer, Member>> it = members.entrySet().iterator(); it.hasNext(); ) {
            final Member member = it.next().getValue();
            // An allay that joined another looper while this one was stopped stays with that one
            if (stillPlays(member, level, center) && !isClaimed(member.allay, now)) {
                CLAIMS.put(member.allay.getUUID(), new Claim(this, now));
                continue;
            }
            silence(member);
            CLAIMS.computeIfPresent(member.allay.getUUID(), (uuid, claim) -> (claim.band() == this) ? null : claim);
            it.remove();
        }
        // Forgets allays whose band no longer checks on them
        CLAIMS.values().removeIf((claim) -> now - claim.checkedAt() > WAIT_TICKS + CLAIM_TICKS);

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
        return (claim != null) && (claim.band() != this) && claim.band().isCurrent(claim, now);
    }

    private boolean stillPlays(final Member member, final Level level, final Vec3 center) {
        final Allay allay = member.allay;
        return allay.isAlive() && !allay.isRemoved() && (allay.level() == level)
            && (allay.distanceToSqr(center) <= KEEP_RANGE * KEEP_RANGE)
            && (MobPerformers.heldInstrument(allay) == member.item)
            && (MobPerformers.soundIndex(allay) == member.soundIndex);
    }

    /**
     * Has the allay take the first free track it can play, if any
     */
    private void join(final Allay allay, final long now) {
        final MobInstrument instrument = MobPerformers.instrumentOf(allay);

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

            seat(allay, instrument, i, choice, nextJoinOrder++, now);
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
        MobPerformers.setSeat(allay, new MobPerformers.Seat(recordingHash, trackIndex, order));
        CLAIMS.put(allay.getUUID(), new Claim(this, now));
        // The allay plays the track's notes from here on; the looper's own still held would hang
        playback.releaseHeldNotesOf(track.performer(), track.instrumentId());
    }

    /** @return The seat the allay remembers in a band playing this band's record, or null if it has none */
    private @Nullable MobPerformers.Seat savedSeat(final Allay allay) {
        final MobPerformers.Seat seat = MobPerformers.seat(allay);
        return ((seat != null) && (seat.recording() == recordingHash)) ? seat : null;
    }

    /**
     * Sneaking and using an empty hand on an allay playing along switches it to another track,
     * rather than taking its instrument back. Cancelled on the client as well, so it doesn't show the allay letting go.
     */
    @SubscribeEvent
    public static void onInteract(final PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Allay allay) || !(allay instanceof IBandAllay bandAllay)
                || (event.getHand() != InteractionHand.MAIN_HAND)
                || !event.getEntity().isShiftKeyDown() || !event.getItemStack().isEmpty())
            return;

        final boolean clientSide = allay.level().isClientSide;
        if (!(clientSide ? bandAllay.songcraft_instruments$playsAlong() : isPlayingAlong(allay)))
            return;

        if (!clientSide)
            CLAIMS.get(allay.getUUID()).band().switchTrack(allay, event.getEntity());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(clientSide));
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
            MobPerformers.setSeat(allay, new MobPerformers.Seat(recordingHash, to, member.joinOrder));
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
        final Item item = (id == null) ? null : ForgeRegistries.ITEMS.getValue(id);
        return ((item == null) || (item == Items.AIR))
            ? Component.literal(track.instrumentId())
            : item.getDescription();
    }

    /**
     * @return The sound type of the instrument to play the track with: the current one if it can,
     * or else the first that has all of the track's hits, or else the first that can; null if none can.
     * Drums play along with the rest of their kit.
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
                    if (canPlay(kit, track, exactOnly))
                        return new Choice(i, kit);
        return null;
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
     * Lets go of every allay, such as when the record changes
     */
    private void disband() {
        members.values().forEach((member) -> {
            silence(member);
            CLAIMS.computeIfPresent(member.allay.getUUID(), (uuid, claim) -> (claim.band() == this) ? null : claim);
        });
        members.clear();
        recording = null;
        tracks = null;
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
