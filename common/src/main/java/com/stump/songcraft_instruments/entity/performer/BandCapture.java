package com.stump.songcraft_instruments.entity.performer;

import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import net.minecraft.resources.ResourceLocation;

/**
 * Takes down what a looper's allays play, as a looper recording over its record does: the parts they took over
 * are recorded as they play them, on their own instruments, in place of the record's notes for them.
 * Each note is told along with the index of the record's performer whose part it is.
 * @see AllayBand#setCapture
 */
public interface BandCapture {
    /** An allay played the record's note (as {@link com.stump.songcraft_instruments.recording.Recording#note} gives it) in its place */
    void replaced(int[] note);

    /**
     * @param volume As recorded, before the looper's volume
     * @param color The note's particle color
     */
    void note(int performer, NoteSound sound, int pitch, int volume, int color, ResourceLocation instrumentId);

    /**
     * @param attack Whether the note starts, rather than is let go of
     * @param volume As recorded, before the looper's volume
     */
    void heldNote(int performer, HeldNoteSound sound, boolean attack, int pitch, int volume, int color,
                  ResourceLocation instrumentId);

    /** A tapped note stopped early */
    void release(int performer, NoteSound sound, int pitch, ResourceLocation instrumentId);

    /** The performer's notes were dampened, which stops the allays playing their parts as well */
    void dampen(int performer);
}
