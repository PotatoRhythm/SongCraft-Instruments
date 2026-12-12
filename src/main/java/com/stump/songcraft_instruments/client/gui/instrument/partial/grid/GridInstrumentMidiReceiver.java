package com.stump.songcraft_instruments.client.gui.instrument.partial.grid;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enumType.MidiOutOfRangeType;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.grid.NoteGridButton;
import com.stump.songcraft_instruments.client.midi.InstrumentMidiReceiver;
import com.stump.songcraft_instruments.client.midi.MidiOverflowResult;
import com.stump.songcraft_instruments.client.midi.PressedMIDINote;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.util.LabelUtil;
import org.jetbrains.annotations.Nullable;

public class GridInstrumentMidiReceiver extends InstrumentMidiReceiver {

    public GridInstrumentMidiReceiver(GridInstrumentScreen instrument) {
        super(instrument);
    }
    protected GridInstrumentScreen gridInstrument() {
        return (GridInstrumentScreen) instrument;
    }

    @Override
    public boolean allowMidiOverflow() {
        return true;
    }

    protected int maxMidiNote() {
        return LabelUtil.NOTES_PER_SCALE * gridInstrument().rows();
    }

    /**
     * @return The pitch the sound's grid starts at, so MIDI notes play at their own pitch
     * @see NoteSound#gridBaseNote
     */
    @Override
    protected int getBaseMidiNote() {
        final NoteSound[] sounds = gridInstrument().getInitSounds();

        if (!ModClientConfigs.MIDI_TRUE_PITCH.get() || (sounds == null) || (sounds.length == 0))
            return super.getBaseMidiNote();

        return sounds[0].gridBaseNote;
    }

    @Override
    protected NoteButton getHighestNote() {
        return gridInstrument().getNoteButton(gridInstrument().columns() - 1, gridInstrument().rows() - 1);
    }
    @Override
    protected NoteButton getLowestNote() {
        return gridInstrument().getNoteButton(0, 0);
    }


    @Override
    protected @Nullable NoteButton handleMidiPress(int note, int key) {
        final GridInstrumentScreen instrumentScreen = (GridInstrumentScreen) instrument;

        final int layoutNote = note % 12;
        final boolean higherThan3 = layoutNote > key + 4;

        // Handle transposition
        final boolean shouldSharpen = shouldSharpen(layoutNote, key);
        final boolean shouldFlatten = shouldFlatten(shouldSharpen);

        transposeMidi(shouldSharpen, shouldFlatten);

        // A sharpened/flattened note is still the same note - just pitched up/down.
        // Thus, go backwards/forwards to stay on the same note.

        int playedNote = note + (shouldFlatten ? 1 : shouldSharpen ? -1 : 0);

        playedNote = ((playedNote + (higherThan3 ? 1 : 0)) / 2)
            // 12th note should go to the next row
            + playedNote / (12 + key);

        return instrumentScreen.getNoteButtonByMIDINote(playedNote);
    }

    @Override
    public PressedMIDINote playNote(NoteButton noteBtn, @Nullable MidiOverflowResult midiOverflow, int basePitch) {
        if (midiOverflow == null) {
            noteBtn.play();

            if (noteBtn instanceof NoteGridButton gridButton) {
                return new PressedMIDINote(
                        gridButton.getLastPlayedPitch(),
                        noteBtn,
                        gridButton.getLastPlayedSound()
                );
            }

            return new PressedMIDINote(
                    noteBtn.getPitch(),
                    noteBtn,
                    noteBtn.getSound()
            );
        }

        final GridInstrumentScreen screen = gridInstrument();
        final NoteSound[] sounds = screen.getInitSounds();

        if (sounds == null || sounds.length == 0) {
            final Integer newPitch = toPlayablePitch(
                    basePitch
                            + midiOverflow.pitchOffset()
                            + ModClientConfigs.TRANSPOSE.get()
            );
            if (newPitch == null)
                return null;

            noteBtn.play(midiOverflow.newNoteSound(), newPitch);

            return new PressedMIDINote(
                    newPitch,
                    noteBtn,
                    midiOverflow.newNoteSound()
            );
        }

        // The overflow's pitch offset is from the grid's lowest or highest note
        final int overflowSoundPitch =
                midiOverflow.type() == MidiOverflowResult.OverflowType.BOTTOM
                        ? minMidiNote()
                        : maxMidiNote() - 1;

        int targetPitch =
                overflowSoundPitch
                        + midiOverflow.pitchOffset()
                        + basePitch
                        + ModClientConfigs.TRANSPOSE.get();

        // Notes past the samples' range
        final int lowestPitch = getSampleChromaticPitch(0),
            highestPitch = getSampleChromaticPitch(sounds.length - 1);

        switch (ModClientConfigs.MIDI_OUT_OF_RANGE.get()) {
            case IGNORE -> {
                if ((targetPitch < lowestPitch) || (targetPitch > highestPitch))
                    return null;
            }
            case FOLD -> targetPitch = foldIntoRange(targetPitch,
                lowestPitch - MidiOutOfRangeType.FOLD_STRETCH_LIMIT,
                highestPitch + MidiOutOfRangeType.FOLD_STRETCH_LIMIT
            );
            case STRETCH -> {}
        }

        // Find the available sample closest to the desired pitch.
        NoteSound closestSound = null;
        int closestPitch = 0;
        int closestDistance = Integer.MAX_VALUE;

        for (int i = 0; i < sounds.length; i++) {
            if ((noteBtn instanceof NoteGridButton gridButton) && !gridButton.canTransposeTo(i))
                continue;

            final int samplePitch = getSampleChromaticPitch(i);
            final int distance = Math.abs(targetPitch - samplePitch);

            if (distance < closestDistance) {
                closestSound = sounds[i];
                closestPitch = samplePitch;
                closestDistance = distance;
            }
        }

        if (closestSound == null)
            return null;

        final Integer newPitch = toPlayablePitch(targetPitch - closestPitch);
        if (newPitch == null)
            return null;

        noteBtn.play(closestSound, newPitch);

        return new PressedMIDINote(newPitch, noteBtn, closestSound);
    }

    /**
     * Fits a sample's pitch offset to what OpenAL can play (at most 10x a sample's speed).
     * Past that, Stretch plays nothing rather than a wrong pitch, and Fold moves the note by octaves.
     * @return The pitch offset to play, or null to play nothing
     */
    @Nullable
    private static Integer toPlayablePitch(final int pitch) {
        if ((pitch >= NoteSound.MIN_PLAY_PITCH) && (pitch <= NoteSound.MAX_PLAY_PITCH))
            return pitch;

        if (ModClientConfigs.MIDI_OUT_OF_RANGE.get() == MidiOutOfRangeType.STRETCH)
            return null;

        return foldIntoRange(pitch, NoteSound.MIN_PLAY_PITCH, NoteSound.MAX_PLAY_PITCH);
    }

    /**
     * @return The given pitch, moved by whole octaves to within the given range
     */
    private static int foldIntoRange(int pitch, final int min, final int max) {
        while (pitch < min)
            pitch += 12;
        while (pitch > max)
            pitch -= 12;

        return pitch;
    }

    private int getSampleChromaticPitch(int index) {
        final int[] naturalNotePitches = {
                0, 2, 4, 5, 7, 9, 11
        };

        final int column = index % gridInstrument().columns();
        final int row = index / gridInstrument().columns() - gridInstrument().getLowerSampleRows();

        return row * 12 + naturalNotePitches[column];
    }
}
