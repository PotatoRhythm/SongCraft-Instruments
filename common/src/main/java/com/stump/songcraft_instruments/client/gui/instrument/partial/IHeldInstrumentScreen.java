package com.stump.songcraft_instruments.client.gui.instrument.partial;

import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.held.IHoldableNoteButton;
import com.stump.songcraft_instruments.client.sound.HeldNoteSounds;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound.Phase;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.NoSuchElementException;

public interface IHeldInstrumentScreen {
    HeldNoteSound[] getHeldNoteSounds();

    default InstrumentScreen asScreen() {
        return (InstrumentScreen) this;
    }

    default void foreignPlayHeld(final InstrumentPlayedEvent<?> event) {
        if (!(event instanceof HeldNoteSoundPlayedEvent e))
            return;
        // Release handled separately at IHeldInstrumentScreen#releaseForeign
        if (e.phase == HeldSoundPhase.RELEASE)
            return;

        try {

            final NoteButton note = asScreen().getNoteButton(
                event.soundMeta().noteIdentifier(),
                e.sound().getSound(Phase.ATTACK),
                event.soundMeta().pitch()
            );

            final IHoldableNoteButton heldNote = (IHoldableNoteButton) note;
            heldNote.playAttackAnimation(true);

        } catch (Exception ignore) {
            // Button was prolly just not found
        }
    }

    default void releaseForeign(final HeldNoteSoundPlayedEvent event) {
        try {

            final NoteButton note = asScreen().getNoteButton(
                event.soundMeta().noteIdentifier(),
                event.sound().getSound(Phase.ATTACK),
                event.soundMeta().pitch()
            );

            final IHoldableNoteButton heldNote = (IHoldableNoteButton) note;
            // Don't play release if already released
            if (!heldNote.isHeld())
                return;

            heldNote.playReleaseAnimation(true);

        } catch (Exception ignore) {
            // Button was prolly just not found
        }
    }

    default void closeHeldScreen() {
        final Player player = Minecraft.getInstance().player;

        // Release all sounds
        HeldNoteSounds.getUnique(
                HeldNoteSounds.release(
                        InitiatorID.fromEntity(player)
                )
        ).forEach((sound) -> {
            try {
                NoteButton btn = (NoteButton) getNoteButton(sound.heldSoundContainer, sound.notePitch);
                HeldNoteSounds.notifyRelease(
                        sound,
                        btn.getIdentifier()
                );
            } catch (NoSuchElementException ignored) {
                HeldNoteSounds.notifyRelease(sound, null);
            }
        });

        // Mark all buttons as no longer held
        asScreen().notesIterable().forEach(btn -> {
            if (btn instanceof IHoldableNoteButton holdableBtn) {
                holdableBtn.setHeld(false);
            }
        });
    }

    default IHoldableNoteButton getNoteButton(final HeldNoteSound noteSound, final int pitch) {
        //FIXME duplicate of InstrumentScreen#getNoteButton. Convert to generic of sound type.

        for (final NoteButton note : asScreen().notesIterable()) {
            if (!(note instanceof IHoldableNoteButton heldNote))
                continue;
            final HeldNoteSound sound = heldNote.getHeldNoteSound();

            if (!noteSound.equals(sound))
                continue;

            if (!asScreen().identifyByPitch() || (note.getPitch() == pitch))
                return (IHoldableNoteButton) note;
        }

        throw new NoSuchElementException("Could not find a note in "+asScreen().getInstrumentId()+" based on the given identifier");
    }
}
