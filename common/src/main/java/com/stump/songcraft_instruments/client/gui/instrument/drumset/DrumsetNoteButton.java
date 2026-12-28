package com.stump.songcraft_instruments.client.gui.instrument.drumset;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.DrumIcon;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.NoteButtonRenderer;
import com.stump.songcraft_instruments.client.keymap.InstrumentKeyMappings;
import com.stump.songcraft_instruments.client.platform.ClientServices;
import com.stump.songcraft_instruments.networking.buttonidentifier.DrumsetNoteIdentifier;
import com.stump.songcraft_instruments.networking.buttonidentifier.NoteButtonIdentifier;

public class DrumsetNoteButton extends NoteButton {

    public final int index;

    public DrumsetNoteButton(DrumsetScreen screen, int index) {
        super(
                screen.getSoundOption().getNoteSounds()[index],
                ModClientConfigs.DRUMSET_LABEL_TYPE.get().getLabelSupplier(),
                screen
        );

        this.index = index;
    }

    public Key getKey() {
        return ClientServices.CLIENT.getKey(InstrumentKeyMappings.DRUMSET_MAPPINGS[index]);
    }

    @Override
    public NoteButtonIdentifier getIdentifier() {
        return new DrumsetNoteIdentifier(index);
    }

    @Override
    public int getNoteOffset() {
        return index;
    }

    /**
     * The icon of each button, in the order of every drumset sound type:
     * bass, snare, cross-stick, ghost, high tom, low tom (bottom row),
     * bass 2, snare 2, ghost 2, mid tom (middle row),
     * crash, ride, closed, open and foot hi-hat (top row)
     */
    private static final DrumIcon[] ICONS = {
            DrumIcon.BASS, DrumIcon.SLAP, DrumIcon.RIM_LEFT, DrumIcon.SLAP, DrumIcon.TONE, DrumIcon.TONE,
            DrumIcon.BASS, DrumIcon.SLAP, DrumIcon.SLAP, DrumIcon.TONE,
            DrumIcon.METAL, DrumIcon.METAL, DrumIcon.METAL, DrumIcon.METAL, DrumIcon.METAL
    };

    @Override
    protected NoteButtonRenderer initNoteRenderer() {
        return new NoteButtonRenderer(this, () ->
                instrumentScreen.getResourceFromRoot(ICONS[index].getPath(), false)
        );
    }
}