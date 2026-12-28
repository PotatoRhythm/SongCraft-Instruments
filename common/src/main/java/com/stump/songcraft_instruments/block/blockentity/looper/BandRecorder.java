package com.stump.songcraft_instruments.block.blockentity.looper;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.blockentity.LooperBlockEntity;
import com.stump.songcraft_instruments.entity.performer.BandCapture;
import com.stump.songcraft_instruments.recording.Recording;
import com.stump.songcraft_instruments.recording.RecordingBuilder;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * <p>Records what the allays playing along with the record being recorded over play, into the new record.</p>
 * The parts they take over are recorded as they play them, on their own instruments and sound types, in place of
 * the record's notes for them (see {@link #isReplaced}), so recording over a record with allays playing along
 * re-instruments it, even with no player playing a note. A recording stopped before the record ends still has the
 * allays' whole parts (see {@link #finishRest}).
 * <p>Each performer of the record the allays play some of gets a part of the allays' in its place, with their name
 * and colors (see {@link #allayParts}). What the allays didn't play of the performer's part, such as before an allay
 * joined or after it switched tracks, is kept as recorded in that same part, so the record doesn't gain parts.</p>
 * <p>Which notes the allays played is kept in the looper's data, so it survives the world being reloaded
 * mid-recording.</p>
 */
public class BandRecorder implements BandCapture {
    /** The key of the notes the allays played in the looper's data, by their index in the record */
    private static final String REPLACED_TAG = "BandReplaced";

    private final LooperBlockEntity looper;
    /** The record recorded over */
    private final Recording backing;
    /** The record's notes the allays played in their place, by index */
    private final BitSet replaced;
    /** The index of each of the record's notes, by identity; made once needed */
    private @Nullable Map<int[], Integer> noteIndices;
    /**
     * The tick notes are taken down at while the rest of the record is played through at once
     * (see {@link #finishRest}), or -1 for the looper's own
     */
    private int restTick = -1;

    public BandRecorder(final LooperBlockEntity looper, final Recording backing) {
        this.looper = looper;
        this.backing = backing;
        replaced = BitSet.valueOf(looper.looperData().getLongArray(REPLACED_TAG));
    }

    /** Forgets which notes the allays played, as a new recording starts or it's over */
    public static void forget(final LooperBlockEntity looper) {
        looper.looperData().remove(REPLACED_TAG);
    }


    /** @return Whether the record's note of the given index was played by an allay, so it's left out of the new record */
    public boolean isReplaced(final int noteIndex) {
        return replaced.get(noteIndex);
    }

    /** @return How many of the record's notes are left out of the new record, which the record's limit doesn't count */
    public int replacedCount() {
        return replaced.cardinality();
    }

    /**
     * @return For each of the record's performers, the index of the part the allays played of it in the draft,
     * which the rest of its part joins; -1 for those the allays played none of
     */
    public int[] allayParts(final RecordingBuilder draft) {
        final int[] parts = new int[backing.performers().size()];
        for (int i = 0; i < parts.length; i++)
            parts[i] = draft.indexOfPerformer(allayPartId(i));
        return parts;
    }

    /**
     * Has the allays play the rest of the record, from the looper's tick to its end, and takes it down at once, as the
     * recording stops before the record ended, so the new record has the allays' whole parts
     * @param playback The playback the allays play along with
     */
    public void finishRest(final LooperPlayback playback) {
        final int fromTick = looper.getTicks();
        if (fromTick > backing.length())
            return;
        playback.setBandCapture(this);
        try {
            playback.playBandRestSilently(backing, fromTick, (tick) -> restTick = tick);
        } finally {
            restTick = -1;
        }
    }


    @Override
    public void replaced(final int[] note) {
        // Notes past the record's limit aren't taken down, so the record's own are kept in their place
        if (draft() == null)
            return;
        if (noteIndices == null) {
            noteIndices = new IdentityHashMap<>(backing.noteCount());
            for (int i = 0; i < backing.noteCount(); i++)
                noteIndices.put(backing.note(i), i);
        }
        final Integer index = noteIndices.get(note);
        if ((index == null) || replaced.get(index))
            return;
        replaced.set(index);
        looper.looperData().putLongArray(REPLACED_TAG, replaced.toLongArray());
    }

    @Override
    public void note(final int performer, final NoteSound sound, final int pitch, final int volume,
                     final int color, final ResourceLocation instrumentId) {
        final RecordingBuilder draft = draft();
        if (draft == null)
            return;
        draft.addNote(tick(), allayPart(draft, performer), pitch, volume, color,
            instrumentId.toString(), sound.baseSoundLocation.toString(), sound.index);
        looper.setChanged();
    }

    @Override
    public void heldNote(final int performer, final HeldNoteSound sound, final boolean attack,
                         final int pitch, final int volume, final int color, final ResourceLocation instrumentId) {
        final RecordingBuilder draft = draft();
        if (draft == null)
            return;
        draft.addHeldNote(tick(), allayPart(draft, performer), pitch, volume, color,
            instrumentId.toString(), sound.baseSoundLocation().toString(), sound.index(),
            attack ? Recording.PHASE_ATTACK : Recording.PHASE_RELEASE);
        looper.setChanged();
    }

    @Override
    public void release(final int performer, final NoteSound sound, final int pitch,
                        final ResourceLocation instrumentId) {
        final RecordingBuilder draft = draft();
        if (draft == null)
            return;
        draft.addRelease(tick(), allayPart(draft, performer), pitch,
            instrumentId.toString(), sound.baseSoundLocation.toString(), sound.index);
        looper.setChanged();
    }

    @Override
    public void dampen(final int performer) {
        final RecordingBuilder draft = draft();
        if (draft == null)
            return;
        draft.addDampen(tick(), allayPart(draft, performer));
        looper.setChanged();
    }


    /** @return The draft to record into, or null if the looper isn't recording or is full */
    private @Nullable RecordingBuilder draft() {
        final RecordingBuilder draft = looper.getDraft();
        return ((draft == null) || !looper.session().isRecording() || looper.writer().isCapped(looper.getLevel()))
            ? null : draft;
    }

    /**
     * @return The recording's tick, no later than the end of the record recorded over: the allays' last notes are
     * let go of just after it
     */
    private int tick() {
        return Math.min((restTick >= 0) ? restTick : looper.getTicks(), backing.length());
    }

    /**
     * @return The ID of the part the allays play of the record's performer of the given index: one for each,
     * even of performers that are the same player, so each part's dampens stop only that part
     */
    private UUID allayPartId(final int performer) {
        final Recording.Performer recorded = backing.performers().get(performer);
        return UUID.nameUUIDFromBytes((SCInstrumentMod.MODID + ":allay_band:" + performer + ":" + recorded.id())
            .getBytes(StandardCharsets.UTF_8));
    }

    /** @return The index of the part the allays play of the record's performer, named and colored as they are */
    private int allayPart(final RecordingBuilder draft, final int performer) {
        final Recording.Performer recorded = backing.performers().get(performer);
        return draft.performerIndex(allayPartId(performer), recorded::name, recorded::colors);
    }
}
