package com.stump.songcraft_instruments.client.midi;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.held.IHoldableNoteButton;
import com.stump.songcraft_instruments.client.midi.MidiOverflowResult.OverflowType;
import com.stump.songcraft_instruments.sound.NoteSound;
import net.minecraft.util.Mth;
import org.apache.commons.lang3.NotImplementedException;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public abstract class InstrumentMidiReceiver {
    public static final int MIN_MIDI_VELOCITY = 6;

    public final InstrumentScreen instrument;
    public InstrumentMidiReceiver(InstrumentScreen instrument) {
        this.instrument = instrument;
        MidiController.loadByConfigs();
    }

    private final Map<Byte, PressedMIDINote> pressedMidiNotes = new HashMap<>();
    /**
     * Notes whose keys were let go while the sustain pedal kept them ringing, by MIDI note
     */
    private final Map<Byte, PressedMIDINote> sustainedMidiNotes = new HashMap<>();

    /**
     * Whether the MIDI sustain pedal is down. Kept across instruments, since the pedal stays where it is
     * when an instrument is opened
     */
    private static boolean sustainPedalDown = false;

    private static final int CONTROL_CHANGE = 0xB0, NOTE_ON = 0x90, NOTE_OFF = 0x80, SUSTAIN_PEDAL_CONTROL = 64;

    /**
     * Fires when a MIDI note is being pressed successfully, only if this is {@link InstrumentScreen#isMidiInstrument a midi instrument}.
     * @param note The raw note being pressed by the MIDI device, {@link InstrumentMidiReceiver#getLowC relative to low C} {@code note % 12}
     * @param key The scale played by the MIDI device; the absolute value of current pitch saved in the client configs (Always set to 0 here)
     * @return The pressed note button. Null if none.
     */
    protected abstract @Nullable NoteButton handleMidiPress(int note, int key);

    /**
     * @return The lowest-pitched note button of this instrument.
     * Must be overwritten for an overflowable instrument.
     */
    protected NoteButton getLowestNote() {
        throw new NotImplementedException("Overflow instrument does not implement getLowestNote");
    }
    /**
     * @return The highest-pitched note button of this instrument.
     * Must be overwritten for an overflow-able instrument.
     */
    protected NoteButton getHighestNote() {
        throw new NotImplementedException("Overflow instrument does not implement getHighestNote");
    }
    

    public void onMidi(final MidiEvent event) {
        if (handleSustainPedal(event))
            return;
        if (!canPerformMidi(event))
            return;

        final byte[] message = event.message.getMessage();

        final byte midiNote = message[1];
        int note = getLowC(midiNote);

        if (isMIDIOutOfBounds(note))
            return;


        final int prevVolume = instrument.volume;
        handleDynamicTouch(message[2]);

        final int prevPitch = instrument.getPitch();
        final boolean wasTransposed = instrument.isTransposed();

        // So we don't do transpositions on a sharpened scale
        instrument.resetTransposition();

        //NOTE: Math.abs(getPitch()) was here instead, but transposition seems fair enough
        final int pitch = 0;


        // Handle MIDI overflow
        final MidiOverflowResult overflowRes = handleMidiOverflow(note);

        if (overflowRes != null) {
            note = overflowRes.fixedOctaveNote();

            // Handle overflowing from Minecraft pitch limitations
            int newInsPitch = overflowRes.pitchOffset() + instrument.getPitch();
            if (newInsPitch < NoteSound.getMinPitch() || newInsPitch > NoteSound.getMaxPitch()) {
                instrument.setPitch(0);
            }
        }


        // Actually play the note
        int basePitch = instrument.getPitch();
        final NoteButton pressedNote = handleMidiPress(note, pitch);

        if (pressedNote != null) {
            pressedNote.unlockInput();
            PressedMIDINote pressedMidiNote = playNote(pressedNote, overflowRes, basePitch);

            if (pressedMidiNote != null) {
                // Remember the note to later release it
                pressedMidiNotes.put(midiNote, pressedMidiNote);

                // The key's new note takes over from the one the pedal was holding,
                // which stopping would also stop when they're the same sound and pitch
                final PressedMIDINote sustained = sustainedMidiNotes.remove(midiNote);
                if (sustained != null)
                    replaceNote(sustained, pressedMidiNote);
            }
        }

        // Notes played by other means aren't to be sharpened along
        instrument.restorePitch(prevPitch, wasTransposed);
        instrument.setVolume(prevVolume);
    }

    /**
     * Plays the note button, accounting for the provided overflow.
     * @param noteBtn The note button to play
     * @param midiOverflow The MIDI overflow context
     * @param basePitch The pitch of the instrument, before any transformations
     * @return A pressed MIDI note result if succeeded; null otherwise
     */
    public PressedMIDINote playNote(NoteButton noteBtn, @Nullable MidiOverflowResult midiOverflow, int basePitch) {
        if (midiOverflow == null) {
            noteBtn.play();
            return new PressedMIDINote(noteBtn.getPitch(), noteBtn, noteBtn.getSound());
        } else {
            int newPitch = basePitch + midiOverflow.pitchOffset();
            noteBtn.play(midiOverflow.newNoteSound(), newPitch);
            return new PressedMIDINote(newPitch, noteBtn, midiOverflow.newNoteSound());
        }
    }


    protected boolean canPerformMidi(final MidiEvent event) {
        final byte[] message = event.message.getMessage();

        if (message.length != 3)
            return false;

        // Ignore last 4 bits (channel bits)
        final int eventType = message[0] & 0xF0;
        final int midiChannel = message[0] & 0x0F;

        if ((eventType != NOTE_ON) && (eventType != NOTE_OFF))
            return false;
        // A note on with velocity 0 is a note off
        final boolean isPress = (eventType == NOTE_ON) && (message[2] != 0);

        // Let go of the key's previous note. A press without a release in between lets go of it too
        final PressedMIDINote prevNote = pressedMidiNotes.remove(message[1]);
        if (prevNote != null)
            onKeyReleased(message[1], prevNote);

        if (!isPress)
            return false;

        if (!ModClientConfigs.ACCEPT_ALL_CHANNELS.get())
            return midiChannel == ModClientConfigs.MIDI_CHANNEL.get();

        return true;
    }


    //#region Sustain pedal

    /**
     * @return Whether this instrument's notes are held by the sustain pedal. Drums let every hit ring out instead.
     */
    protected boolean usesSustainPedal() {
        return true;
    }

    /**
     * @return Whether notes keep ringing after their keys are let go, per the pedal and the {@link ModClientConfigs#SUSTAIN_PEDAL setting}
     */
    private boolean isSustaining() {
        return usesSustainPedal() && ModClientConfigs.SUSTAIN_PEDAL.get().sustains(sustainPedalDown);
    }

    /**
     * Keeps track of the sustain pedal while no instrument is open
     * @return Whether the event was of the sustain pedal
     */
    public static boolean trackSustainPedal(final MidiEvent event) {
        final byte[] message = event.message.getMessage();

        if ((message.length != 3) || ((message[0] & 0xF0) != CONTROL_CHANGE) || (message[1] != SUSTAIN_PEDAL_CONTROL))
            return false;

        if (!ModClientConfigs.ACCEPT_ALL_CHANNELS.get() && ((message[0] & 0x0F) != ModClientConfigs.MIDI_CHANNEL.get()))
            return true;

        sustainPedalDown = message[2] >= 64;
        return true;
    }

    /**
     * Stops the notes the pedal was holding once it lets go of them
     * @return Whether the event was of the sustain pedal
     */
    private boolean handleSustainPedal(final MidiEvent event) {
        final boolean wasSustaining = isSustaining();
        if (!trackSustainPedal(event))
            return false;

        if (wasSustaining && !isSustaining())
            releaseSustainedNotes();

        return true;
    }

    private void onKeyReleased(final byte midiNote, final PressedMIDINote note) {
        if (!isSustaining()) {
            stopNote(note);
            return;
        }

        // Only the key goes up; the note rings on until the pedal lets go of it
        if (!(note.pressedNote() instanceof IHoldableNoteButton))
            note.pressedNote().release();

        final PressedMIDINote replaced = sustainedMidiNotes.put(midiNote, note);
        if (replaced != null)
            replaceNote(replaced, note);
    }

    /**
     * Stops every note the pedal is holding, whose keys are no longer pressed
     */
    public void releaseSustainedNotes() {
        final List<PressedMIDINote> sustained = new ArrayList<>(sustainedMidiNotes.values());
        sustainedMidiNotes.clear();
        sustained.forEach(this::stopNote);
    }
    /**
     * Forgets the notes the pedal is holding, for when they were stopped another way, like by dampening
     */
    public void forgetSustainedNotes() {
        final List<PressedMIDINote> sustained = new ArrayList<>(sustainedMidiNotes.values());
        sustainedMidiNotes.clear();
        sustained.forEach(InstrumentMidiReceiver::releaseButton);
    }

    /**
     * Ends a note the pedal was holding, whose key now plays another.
     * If that's the same note, stopping it would stop the new one too, so only its hold on the button ends
     */
    private void replaceNote(final PressedMIDINote prevNote, final PressedMIDINote newNote) {
        if (isSameNote(prevNote, newNote))
            releaseButton(prevNote);
        else
            stopNote(prevNote);
    }

    /**
     * Ends the note's hold on its button, leaving its sound alone. Held notes' buttons count how many
     * notes are holding them, so each has to be let go exactly once or the button stays down
     */
    private static void releaseButton(final PressedMIDINote note) {
        if (note.pressedNote() instanceof IHoldableNoteButton heldBtn)
            heldBtn.playReleaseAnimation(false);
    }

    /**
     * Stops a note whose key was let go: a held note is released, and a regular note fades out,
     * unless this instrument lets its notes ring out
     */
    private void stopNote(final PressedMIDINote note) {
        final NoteButton button = note.pressedNote();

        if (button instanceof IHoldableNoteButton heldBtn) {
            heldBtn.releaseHeld(note.notePitch(), true, heldBtn.toHeldSound(note.sound()));
            return;
        }

        button.release();
        if (usesSustainPedal() && (note.sound() != null))
            button.stopNote(note.sound(), note.notePitch());
    }

    /**
     * @return Whether both notes are of the same sound and pitch, which stopping one stops both of
     */
    private static boolean isSameNote(final PressedMIDINote a, final PressedMIDINote b) {
        return (a.notePitch() == b.notePitch()) && Objects.equals(a.sound(), b.sound());
    }

    /**
     * Lets go of every note, for when the MIDI device is gone and won't tell of its keys being let go
     */
    public void releaseAllNotes() {
        sustainPedalDown = false;

        final List<PressedMIDINote> pressed = new ArrayList<>(pressedMidiNotes.values());
        pressedMidiNotes.clear();
        pressed.forEach(this::stopNote);

        releaseSustainedNotes();
    }

    //#endregion

    /**
     * @return Whether a MIDI key is holding the given button down, for its note to stop once let go.
     * Held notes' buttons keep track of it on their own, and drum hits don't depend on the key.
     */
    public boolean isHoldingDown(final NoteButton button) {
        if (!usesSustainPedal() || (button instanceof IHoldableNoteButton))
            return false;

        for (final PressedMIDINote note : pressedMidiNotes.values())
            if (note.pressedNote() == button)
                return true;

        return false;
    }

    /**
     * Handles changing the volume of the instrument
     * depending on the velocity of the MIDI press.
     * @param velocity The MIDI-IN velocity
     */
    protected void handleDynamicTouch(int velocity) {
        final float sensitivity = ModClientConfigs.MIDI_IN_SENSITIVITY.get().floatValue();

        // 0 sensitivity = fixed touch:
        if (!ModClientConfigs.FIXED_TOUCH.get() && (sensitivity != 0)) {
            double volMultiplier = (velocity / 127D) / sensitivity;
            instrument.volume = (int)Mth.clamp(instrument.volume * volMultiplier, MIN_MIDI_VELOCITY, 100);
        }
    }


    protected boolean shouldSharpen(final int layoutNote, final int key) {
        final boolean higherThan3 = layoutNote > key + 4;

        // Much testing and maths later
        // The logic here is that accidentals only occur when the note number is
        // the same divisible as the pitch itself
        boolean shouldSharpen = (layoutNote % 2) != (key % 2);
        
        // Negate logic for notes higher than 3 on the scale
        if (higherThan3)
            shouldSharpen = !shouldSharpen;

        // Negate logic for notes beyond the 12th note
        if (layoutNote < key)
            shouldSharpen = !shouldSharpen;

        return shouldSharpen;
    }
    /**
     * Minecraft pitch limitations will want us to go down a pitch instead of up.
     */
    protected boolean shouldFlatten(final boolean shouldSharpen) {
        return shouldSharpen && (instrument.getPitch() == NoteSound.getMaxPitch());
    }
    
    protected void transposeMidi(final boolean shouldSharpen, final boolean shouldFlatten) {
        if (shouldFlatten)
            instrument.transposeDown();
        else if (shouldSharpen)
            instrument.transposeUp();
    }


    /**
     * @param note The MIDI note to check
     * @return Whether the provided {@code note} is not in bounds of:
     * <p>{@link InstrumentMidiReceiver#minMidiNote minMidiNote} < {@code note} < {@link InstrumentMidiReceiver#maxMidiNote maxMidiNote}</p>
     */
    protected boolean isMIDIOutOfBounds(int note) {
        final int minNote = canMidiOverflow() ? minMidiOverflow() : minMidiNote();
        final int maxNote = canMidiOverflow() ? maxMidiOverflow() : maxMidiNote();
        return (note < minNote) || (note >= maxNote);
    }


    /**
     * @return Whether this instrument may be overflown
     */
    protected boolean canMidiOverflow() {
        return allowMidiOverflow();
    }

    /**
     * Extends the usual limitation of octaves by providing the
     * {@link InstrumentMidiReceiver#getLowestNote lowest}/{@link InstrumentMidiReceiver#getHighestNote highest} note button,
     * pitched up or down.
     * @param note The current note
     * @return The MIDI overflow result, or null when not overflowing.
     */
    public @Nullable MidiOverflowResult handleMidiOverflow(int note) {
        if (!canMidiOverflow())
            return null;

        if (note < minMidiNote()) {
            return new MidiOverflowResult(
                getLowestNote().getSound(),
                note - minMidiNote(),
                toOctaveInRange(note),
                OverflowType.BOTTOM
            );
        } else if (note >= maxMidiNote()) {
            return new MidiOverflowResult(
                getHighestNote().getSound(),
                note - maxMidiNote() + 1,
                toOctaveInRange(note),
                OverflowType.TOP
            );
        }

        return null;
    }

    /**
     * @return The given note, moved by whole octaves into the nearest octave of this instrument's range
     */
    private int toOctaveInRange(final int note) {
        if (note < minMidiNote())
            return note + Math.floorDiv(minMidiNote() - note + 11, 12) * 12;
        if (note >= maxMidiNote())
            return note - Math.floorDiv(note - maxMidiNote() + 12, 12) * 12;

        return note;
    }


    protected int minMidiNote() {
        return 0;
    }
    protected abstract int maxMidiNote();


    /**
     * Extends the usual limitation of octaves to every note a MIDI device can send,
     * by pitching the instrument's nearest sound higher/lower
     * @see InstrumentMidiReceiver#handleMidiOverflow
     */
    public boolean allowMidiOverflow() {
        return false;
    }

    protected int maxMidiOverflow() {
        return maxMidiNote() + 128;
    }
    protected int minMidiOverflow() {
        return minMidiNote() - 128;
    }


    /**
     * @return The MIDI note relative to {@link #getBaseMidiNote() the instrument's lowest C},
     * as well as the preferred shift accounted. Assumes middle C is 60 as per MIDI specifications.
     */
    protected int getLowC(final int note) {
        return note - ModClientConfigs.OCTAVE_SHIFT.get() * 12 - getBaseMidiNote();
    }
    /**
     * @return The MIDI note the instrument's lowest C plays at. C3 (48) unless overridden.
     */
    protected int getBaseMidiNote() {
        return NoteSound.DEFAULT_GRID_BASE_NOTE;
    }

}
