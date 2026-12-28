package com.stump.songcraft_instruments.block.blockentity.looper;

import com.stump.songcraft_instruments.block.blockentity.LooperBlockEntity;
import com.stump.songcraft_instruments.capability.RecordingCapabilityProvider;
import com.stump.songcraft_instruments.config.ModServerConfigs;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.recording.Recording;
import com.stump.songcraft_instruments.recording.RecordingBuilder;
import com.stump.songcraft_instruments.recording.RecordingCodec;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteID;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Writes recorded notes into the looper's {@link LooperBlockEntity#getDraft draft},
 * which becomes the inserted record's recording once the recording is finalized.
 */
public class LooperRecordWriter {
    private final LooperBlockEntity looper;
    /** The held notes that were recorded, but whose releases weren't yet */
    private final Set<HeldNoteID> heldNotes = new HashSet<>();

    public LooperRecordWriter(final LooperBlockEntity looper) {
        this.looper = looper;
    }


    /**
     * Writes a new note to the writable record.
     */
    public void writeNote(NoteSound sound, NoteSoundMetadata soundMeta, int timestamp, int particleRgb, UUID performer) {
        final RecordingBuilder draft = looper.getDraft();
        if (draft == null)
            return;

        draft.addNote(timestamp, getPerformerIndex(draft, performer),
            soundMeta.pitch(), soundMeta.volume(), particleRgb,
            soundMeta.instrumentId().toString(), sound.baseSoundLocation.toString(), sound.index
        );
        looper.setChanged();
    }
    /**
     * @return Whether the note was recorded, and its release wasn't yet
     */
    public boolean isHolding(final HeldNoteID note) {
        return heldNotes.contains(note);
    }
    /**
     * Writes a new note to the writable record.
     */
    public void writeHeldNote(HeldNoteID note, HeldSoundPhase phase,
                              NoteSoundMetadata soundMeta, int timestamp,
                              int particleRgb, UUID performer) {
        final RecordingBuilder draft = looper.getDraft();
        if (draft == null)
            return;

        if (phase == HeldSoundPhase.ATTACK)
            heldNotes.add(note);
        else
            heldNotes.remove(note);

        final HeldNoteSound sound = note.sound();

        draft.addHeldNote(timestamp, getPerformerIndex(draft, performer),
            soundMeta.pitch(), soundMeta.volume(), particleRgb,
            soundMeta.instrumentId().toString(), sound.baseSoundLocation().toString(), sound.index(),
            (phase == HeldSoundPhase.RELEASE) ? Recording.PHASE_RELEASE : Recording.PHASE_ATTACK
        );
        looper.setChanged();
    }

    /**
     * Writes the early stop of a regular note, as when its MIDI key is let go
     */
    public void writeRelease(NoteSound sound, int pitch, ResourceLocation instrumentId, int timestamp, UUID performer) {
        final RecordingBuilder draft = looper.getDraft();
        // Stops are held to the note limit too, so that they can't grow a record without end
        if (draft == null || isCapped(looper.getLevel()))
            return;

        draft.addRelease(timestamp, getPerformerIndex(draft, performer), pitch,
            instrumentId.toString(), sound.baseSoundLocation.toString(), sound.index
        );
        looper.setChanged();
    }

    public void writeDampen(int timestamp, UUID performer) {
        final RecordingBuilder draft = looper.getDraft();
        if (draft == null || isCapped(looper.getLevel()))
            return;

        draft.addDampen(timestamp, getPerformerIndex(draft, performer));
        looper.setChanged();
    }

    /**
     * Each player recording on a record is a performer, identified in its notes by their index in the
     * recording's performer list. Performers are played back as separate initiators, so that dampening
     * and held notes of one do not affect the others.
     * @return The index of the performer, added to the recording if not yet present
     */
    private int getPerformerIndex(final RecordingBuilder draft, final UUID performer) {
        return draft.performerIndex(performer, () -> getPlayerName(performer), () -> getPlayerParticleColors(performer));
    }

    /**
     * @return The particle colors the performer's client sent when the recording started. Empty if unknown.
     */
    private int[] getPlayerParticleColors(final UUID playerId) {
        final Player player = looper.getLevel().getPlayerByUUID(playerId);
        return (player != null) ? RecordingCapabilityProvider.getParticleColors(player) : new int[0];
    }

    /**
     * @return The name of the (online) performer, as shown on the record's tooltip
     */
    private String getPlayerName(final UUID playerId) {
        final Player player = looper.getLevel().getPlayerByUUID(playerId);
        return (player != null) ? player.getGameProfile().getName() : playerId.toString();
    }

    /**
     * Discards everything recorded so far
     */
    public void clearRecordedNotes() {
        if (looper.getDraft() != null)
            looper.getDraft().clear();
        heldNotes.clear();
        looper.setTicks(0);
        looper.setChanged();
    }

    /**
     * A capped looper is a looper that cannot have any more notes in it, as defined in {@link ModServerConfigs#RECORD_MAX_NOTES}.
     * A negative limit will make the looper uncappable by the config, though recordings always end at {@link RecordingCodec#MAX_TICK} ticks.
     * @return Whether this looper is capped
     */
    public boolean isCapped(final Level level) {
        final RecordingBuilder draft = looper.getDraft();
        if (draft == null)
            return true;

        // The notes of a record recorded over are burned in as well, but for those of the parts allays played instead
        final Recording backing = looper.session().getBacking();
        final int noteCount = draft.noteCount()
            + ((backing != null) ? backing.noteCount() - looper.session().bandReplacedNoteCount() : 0);

        // The instrument and sound type palettes are merged when recording over a record, and a file holds a limited number
        final int paletteSize = draft.paletteSize() + ((backing != null)
            ? Math.max(backing.instrumentIds().size(), backing.soundTypes().size()) : 0);

        final int cap = ModServerConfigs.RECORD_MAX_NOTES.get();
        return ((cap >= 0) && (noteCount >= cap))
            || (paletteSize >= RecordingCodec.MAX_STRING_PALETTE - 1)
            || (looper.getTicks() > RecordingCodec.MAX_TICK);
    }
}
