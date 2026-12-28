package com.stump.songcraft_instruments.client.gui.instrument.partial.note.grid;

import com.stump.songcraft_instruments.client.gui.instrument.partial.grid.GridInstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.held.HeldNoteButtonRenderer;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.held.IHoldableNoteButton;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;

public class HeldGridNoteButton extends NoteGridButton implements IHoldableNoteButton {
    private boolean isHeld = false;
    private HeldNoteSound heldNoteSound;
    /**
     * How many notes are holding this button down: our own, and those of others playing along.
     * Counted apart, as another player may end a note that began before this screen was opened,
     * which would otherwise end one of ours
     */
    private int ownPresses = 0, foreignPresses = 0;

    public HeldGridNoteButton(int column, int row, GridInstrumentScreen instrumentScreen, HeldNoteSound[] heldNoteSounds) {
        super(column, row, instrumentScreen);
        this.heldNoteSound = heldNoteSounds[posToIndex()];
    }

    @Override
    public HeldNoteSound getHeldNoteSound() {
        return heldNoteSound;
    }
    @Override
    public void setHeldNoteSound(HeldNoteSound heldNoteSound) {
        this.heldNoteSound = heldNoteSound;
    }

    @Override
    public boolean isPlaying() {
        return isHeld();
    }

    @Override
    public boolean isHeld() {
        return isHeld;
    }
    @Override
    public void setHeld(boolean held) {
        isHeld = held;
    }

    @Override
    public void release() {
        releaseHeld(false);
    }
    @Override
    public void releaseHeld(int notePitch, boolean targetPitch, HeldNoteSound heldSound) {
        super.release();
        IHoldableNoteButton.super.releaseHeld(notePitch, targetPitch, heldSound);
    }

    @Override
    protected void playLocalSound(final NoteSound sound, final int pitch) {
        playLocalHeldSound(sound, pitch);
    }
    @Override
    protected void sendNotePlayPacket(NoteSound sound, int pitch) {
        sendNoteHeldPacket(sound, pitch, HeldSoundPhase.ATTACK);
    }


    @Override
    public void playAttackAnimation(boolean isForeign) {
        if (isForeign)
            foreignPresses++;
        else
            ownPresses++;

        IHoldableNoteButton.super.playAttackAnimation(isForeign);
        updateForeignPlaying();
    }
    @Override
    public void playReleaseAnimation(boolean isForeign) {
        if (isForeign)
            foreignPresses = Math.max(0, foreignPresses - 1);
        else
            ownPresses = Math.max(0, ownPresses - 1);

        IHoldableNoteButton.super.playReleaseAnimation(isForeign);
        updateForeignPlaying();
    }
    /**
     * Shows the button as ours for as long as we hold it, whoever else does
     */
    private void updateForeignPlaying() {
        if (isHeld())
            getRenderer().foreignPlaying = ownPresses == 0;
    }


    @Override
    protected HeldNoteButtonRenderer initNoteRenderer() {
        return new HeldNoteButtonRenderer(this, this::getLabelTexture);
    }

    @Override
    public boolean releaseAnimationPlayable() {
        return (ownPresses == 0) && (foreignPresses == 0);
    }
}
