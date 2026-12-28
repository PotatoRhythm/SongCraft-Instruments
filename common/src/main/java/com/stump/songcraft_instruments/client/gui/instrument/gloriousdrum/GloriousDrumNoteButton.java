package com.stump.songcraft_instruments.client.gui.instrument.gloriousdrum;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.NoteButtonRenderer;
import com.stump.songcraft_instruments.client.keymap.InstrumentKeyMappings;
import com.stump.songcraft_instruments.client.keymap.InstrumentKeyMappings.GloriousDrumKeys;
import com.stump.songcraft_instruments.networking.buttonidentifier.GloriousDrumButtonType;
import com.stump.songcraft_instruments.networking.buttonidentifier.GloriousDrumNoteIdentifier;

public class GloriousDrumNoteButton extends NoteButton {

    public final GloriousDrumButtonType btnType;
    public final boolean isRight;

    public GloriousDrumNoteButton(GloriousDrumButtonType btnType, boolean isRight, AratakisGreatAndGloriousDrumScreen drumScreen) {
        super(
            btnType.getSound(),
            ModClientConfigs.GLORIOUS_DRUM_LABEL_TYPE.get().getLabelSupplier(),
            drumScreen
        );

        this.btnType = btnType;
        this.isRight = isRight;
    }

    @Override
    public GloriousDrumNoteIdentifier getIdentifier() {
        return new GloriousDrumNoteIdentifier(btnType, isRight);
    }


    public Key getKey() {
        final GloriousDrumKeys keys = switch (btnType) {
            case DON -> InstrumentKeyMappings.DON;
            case KA -> InstrumentKeyMappings.KA;
        };
        return keys.getKey(isRight);
    }


    @Override
    protected NoteButtonRenderer initNoteRenderer() {
        return new NoteButtonRenderer(this, () ->
            instrumentScreen.getResourceFromRoot("note/label/" + switch (btnType) {
                case DON -> "don";
                case KA -> "ka_" + (isRight ? "right" : "left");
            }+".png", false)
        );
    }


    @Override
    public int getNoteOffset() {
        return (btnType == GloriousDrumButtonType.DON) ? 0 : 1;
    }
    
}
