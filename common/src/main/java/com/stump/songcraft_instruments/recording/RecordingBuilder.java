package com.stump.songcraft_instruments.recording;

import com.stump.songcraft_instruments.recording.Recording.Performer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * The notes of a recording in progress, kept by the looper recording them until it is finalized with {@link #build}.
 */
public final class RecordingBuilder {
    private final List<String> instrumentIds = new ArrayList<>(), soundTypes = new ArrayList<>();
    private final List<Performer> performers = new ArrayList<>();
    private final List<int[]> notes = new ArrayList<>();

    public RecordingBuilder() {}

    /**
     * Continues an unfinished recording, as saved by the looper
     */
    public RecordingBuilder(final Recording draft) {
        instrumentIds.addAll(draft.instrumentIds());
        soundTypes.addAll(draft.soundTypes());
        performers.addAll(draft.performers());
        for (int i = 0; i < draft.noteCount(); i++)
            notes.add(draft.note(i).clone());
    }


    public int noteCount() {
        return notes.size();
    }
    public boolean isEmpty() {
        return notes.isEmpty();
    }

    /**
     * @return The size of the larger of the instrument ID and sound type palettes
     */
    public int paletteSize() {
        return Math.max(instrumentIds.size(), soundTypes.size());
    }

    public void clear() {
        instrumentIds.clear();
        soundTypes.clear();
        performers.clear();
        notes.clear();
    }

    /**
     * @param name Looked up only if the performer is new
     * @param colors Looked up only if the performer is new
     * @return The index of the performer, added if not yet present
     */
    public int performerIndex(final UUID id, final Supplier<String> name, final Supplier<int[]> colors) {
        final int index = indexOfPerformer(id);
        if (index >= 0)
            return index;

        performers.add(new Performer(id, name.get(), colors.get()));
        return performers.size() - 1;
    }


    public void addDampen(final int timestamp, final int performer) {
        notes.add(new int[] {timestamp, Recording.TYPE_DAMPEN, performer});
    }

    /**
     * Adds a release of a regular note played with the given sound and pitch
     */
    public void addRelease(final int timestamp, final int performer, final int pitch,
                           final String instrumentId, final String soundType, final int soundIndex) {
        notes.add(new int[] {
            timestamp, Recording.TYPE_RELEASE, performer,
            pitch, 0, 0,
            paletteIndex(instrumentIds, instrumentId), paletteIndex(soundTypes, soundType), soundIndex
        });
    }

    public void addNote(final int timestamp, final int performer,
                        final int pitch, final int volume, final int particleColor,
                        final String instrumentId, final String soundType, final int soundIndex) {
        notes.add(new int[] {
            timestamp, Recording.TYPE_REGULAR, performer,
            pitch, volume, particleColor,
            paletteIndex(instrumentIds, instrumentId), paletteIndex(soundTypes, soundType), soundIndex
        });
    }

    /**
     * @param phase {@link Recording#PHASE_ATTACK} or {@link Recording#PHASE_RELEASE}
     */
    public void addHeldNote(final int timestamp, final int performer,
                            final int pitch, final int volume, final int particleColor,
                            final String instrumentId, final String soundType, final int soundIndex,
                            final int phase) {
        notes.add(new int[] {
            timestamp, Recording.TYPE_HELD, performer,
            pitch, volume, particleColor,
            paletteIndex(instrumentIds, instrumentId), paletteIndex(soundTypes, soundType), soundIndex,
            phase
        });
    }

    private static int paletteIndex(final List<String> palette, final String value) {
        final int index = palette.indexOf(value);
        if (index != -1)
            return index;

        palette.add(value);
        return palette.size() - 1;
    }


    /**
     * Lays these notes over {@code base}'s, as when recording a new part over a synced looper's record.
     * Each part keeps its own performers, even when the same player recorded both, so that every part
     * is credited with the colors it was recorded with.
     * @param length The tick the recording loops back at
     */
    public Recording buildOver(final Recording base, final int length) {
        final int[] ownParts = new int[base.performers().size()];
        Arrays.fill(ownParts, -1);
        return buildOver(base, length, (note) -> false, ownParts);
    }

    /**
     * As {@link #buildOver(Recording, int)}, with some of {@code base}'s notes played again in these, such as by
     * allays playing along (see {@code BandRecorder}): those are left out, and the rest of a performer's part joins
     * the part that played it again, so the record doesn't gain parts. A dampen of the performer's that part already
     * has at the same tick isn't added twice.
     * @param leftOut Whether {@code base}'s note of the given index is left out
     * @param mergeInto For each of {@code base}'s performers, the index of the performer of these its part joins,
     *                  or -1 for it to stay a part of its own
     */
    public Recording buildOver(final Recording base, final int length, final IntPredicate leftOut,
                               final int[] mergeInto) {
        final RecordingBuilder merged = new RecordingBuilder();

        final int[] newPerformers = new int[performers.size()];
        final int[] basePerformers = new int[base.performers().size()];
        for (int i = 0; i < basePerformers.length; i++) {
            if (mergeInto[i] >= 0)
                continue;
            basePerformers[i] = merged.performers.size();
            merged.performers.add(base.performers().get(i));
        }
        for (int i = 0; i < newPerformers.length; i++) {
            newPerformers[i] = merged.performers.size();
            merged.performers.add(performers.get(i));
        }
        for (int i = 0; i < basePerformers.length; i++)
            if (mergeInto[i] >= 0)
                basePerformers[i] = newPerformers[mergeInto[i]];

        // The dampens these have, by performer and tick
        final Set<Long> dampens = new HashSet<>();
        for (final int[] note : notes)
            if (note[Recording.TYPE] == Recording.TYPE_DAMPEN)
                dampens.add(dampenKey(note[Recording.PERFORMER], note[Recording.TIMESTAMP]));

        // Added first, so that base notes play before new ones of the same tick
        for (int i = 0; i < base.noteCount(); i++) {
            final int[] note = base.note(i);
            if (leftOut.test(i))
                continue;
            final int joins = mergeInto[note[Recording.PERFORMER]];
            if ((joins >= 0) && (note[Recording.TYPE] == Recording.TYPE_DAMPEN)
                    && dampens.contains(dampenKey(joins, note[Recording.TIMESTAMP])))
                continue;
            merged.notes.add(merged.remap(note, basePerformers, base.instrumentIds(), base.soundTypes()));
        }
        for (final int[] note : notes)
            merged.notes.add(merged.remap(note, newPerformers, instrumentIds, soundTypes));

        return merged.build(length);
    }
    private static long dampenKey(final int performer, final int tick) {
        return ((long) performer << 32) | (tick & 0xFFFFFFFFL);
    }

    /** @return The index of the performer of the given ID, or -1 if it has none */
    public int indexOfPerformer(final UUID id) {
        for (int i = 0; i < performers.size(); i++)
            if (performers.get(i).id().equals(id))
                return i;
        return -1;
    }

    /**
     * @return A copy of a note from another recording, with its performer and palette indices pointing into this one
     */
    private int[] remap(final int[] note, final int[] performerMap,
                        final List<String> fromInstrumentIds, final List<String> fromSoundTypes) {
        final int[] copy = note.clone();
        copy[Recording.PERFORMER] = performerMap[note[Recording.PERFORMER]];

        if (note[Recording.TYPE] != Recording.TYPE_DAMPEN) {
            copy[Recording.INSTRUMENT_ID] = paletteIndex(instrumentIds, fromInstrumentIds.get(note[Recording.INSTRUMENT_ID]));
            copy[Recording.SOUND_TYPE] = paletteIndex(soundTypes, fromSoundTypes.get(note[Recording.SOUND_TYPE]));
        }
        return copy;
    }

    /**
     * @param length The tick the recording loops back at, or -1 if it is unfinished
     */
    public Recording build(final int length) {
        final List<int[]> sorted = new ArrayList<>(notes.size());
        for (final int[] note : notes)
            sorted.add(note.clone());
        // Stable, so notes of the same tick keep the order they were played in
        sorted.sort(Comparator.comparingInt((note) -> note[Recording.TIMESTAMP]));

        return new Recording(length, instrumentIds, soundTypes, performers, sorted.toArray(int[][]::new));
    }
}
