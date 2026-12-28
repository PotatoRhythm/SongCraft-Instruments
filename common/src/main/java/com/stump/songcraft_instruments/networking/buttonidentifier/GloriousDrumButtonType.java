package com.stump.songcraft_instruments.networking.buttonidentifier;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.SCSounds;

/**
 * The two notes of the glorious drum. Shared with servers, as it identifies the drum's notes to them
 */
public enum GloriousDrumButtonType {
    DON(SCSounds.GLORIOUS_DRUM[0], "glorious_drum.don"),
    KA(SCSounds.GLORIOUS_DRUM[1], "glorious_drum.ka");

    private final String transKey;
    private final NoteSound sound;

    GloriousDrumButtonType(NoteSound sound, String transKey) {
        this.sound = sound;
        this.transKey = SCInstrumentMod.MODID + ".label." + transKey;
    }

    public NoteSound getSound() {
        return sound;
    }
    public String getTransKey() {
        return transKey;
    }

}
