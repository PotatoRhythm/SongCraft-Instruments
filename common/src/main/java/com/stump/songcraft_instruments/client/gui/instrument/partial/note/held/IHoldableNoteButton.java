package com.stump.songcraft_instruments.client.gui.instrument.partial.note.held;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.sound.HeldNoteSoundPlayer;
import com.stump.songcraft_instruments.client.gui.instrument.partial.IHeldInstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.particle.ColorSetManager;
import com.stump.songcraft_instruments.client.sound.HeldNoteSounds;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;

public interface IHoldableNoteButton {
    boolean isHeld();
    void setHeld(final boolean held);

    HeldNoteSound getHeldNoteSound();
    void setHeldNoteSound(final HeldNoteSound sound);

    boolean releaseAnimationPlayable();


    /**
     * Releases the active note
     * @param notePitch The note pitch to target
     * @param targetPitch Should only release the provided pitch?
     * @param heldSound The sound being released
     */
    default void releaseHeld(int notePitch, boolean targetPitch, HeldNoteSound heldSound) {
        final InitiatorID initiatorId = InitiatorID.fromEntity(Minecraft.getInstance().player);

        if (targetPitch) {
            HeldNoteSounds.release(initiatorId, heldSound, notePitch);
            sendNoteHeldPacket(heldSound, notePitch, HeldSoundPhase.RELEASE);
        } else {
            HeldNoteSounds.release(initiatorId, heldSound).stream()
                .map((soundInstance) -> soundInstance.notePitch)
                .distinct()
                .forEach((instPitch) ->
                    sendNoteHeldPacket(heldSound, instPitch, HeldSoundPhase.RELEASE)
                );
        }

        playReleaseAnimation(false);
    }
    /**
     * Releases the active note
     * @param notePitch The note pitch to target
     * @param targetPitch Should only release the provided pitch?
     */
    default void releaseHeld(int notePitch, boolean targetPitch) {
        releaseHeld(notePitch, targetPitch, getHeldNoteSound());
    }
    /**
     * Releases all notes of the matching sound type
     * @param targetPitch Should only release the active pitch?
     */
    default void releaseHeld(boolean targetPitch) {
        releaseHeld(asNoteBtn().getPitch(), targetPitch);
    }


    default void playAttackAnimation(final boolean isForeign) {
        setHeld(true);
        asNoteBtn().getRenderer().playNoteAnimation(isForeign);
    }
    default void playReleaseAnimation(final boolean isForeign) {
        final HeldNoteButtonRenderer renderer = (HeldNoteButtonRenderer) asNoteBtn().getRenderer();
        // In case pressed on top of a foreign/local player;
        // and local/foreign player is still holding.
        renderer.foreignPlaying = !isForeign;

        if (!releaseAnimationPlayable())
            return;

        setHeld(false);
        renderer.playRelease();
    }


    default void playLocalHeldSound(final NoteSound sound, final int pitch) {
        playAttackAnimation(false);

        final InstrumentScreen screen = asNoteBtn().instrumentScreen;

        HeldNoteSound held = toHeldSound(sound);
        if (held != null)
            HeldNoteSoundPlayer.startAsLocalPlayer(held, pitch, ColorSetManager.getNoteRGB(asNoteBtn().soundIndex(),
                    pitch), screen.volume(), screen.getInstrumentId());
    }

    // TODO: should never send null sound packet
    default void sendNoteHeldPacket(HeldNoteSound sound, int pitch, HeldSoundPhase phase) {
        if (sound == null) {
            SCInstrumentMod.LOGGER.error("Tried sending null held sound packet");
            return;
        }
        SCPacketHandler.sendToServer(new C2SHeldNoteSoundPacket(
            sound,
            asNoteBtn().getSoundMetadata(sound.index(), pitch),
            phase
        ));
    }
    default void sendNoteHeldPacket(NoteSound sound, int pitch, HeldSoundPhase phase) {
        sendNoteHeldPacket(toHeldSound(sound), pitch, phase);
    }


    /**
     * @return The first-matching note sound
     * of the provided held sound array.
     */
    default HeldNoteSound toHeldSound(NoteSound noteSound) {
        HeldNoteSound[] sounds = heldInstrumentScreen().getHeldNoteSounds();
        if (sounds == null)
            return null;
        for (HeldNoteSound held : sounds) {
            if (held != null && noteSound.equals(held.attack()))
                return held;
        }
        return null;
    }


    default NoteButton asNoteBtn() {
        return (NoteButton) this;
    }
    default IHeldInstrumentScreen heldInstrumentScreen() {
        return (IHeldInstrumentScreen) asNoteBtn().instrumentScreen;
    }
}
