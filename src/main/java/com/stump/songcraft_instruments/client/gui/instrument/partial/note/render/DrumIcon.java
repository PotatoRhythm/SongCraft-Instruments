package com.stump.songcraft_instruments.client.gui.instrument.partial.note.render;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The icons drum buttons show for the kind of hit they play.
 * They come from the Djem Djem Drum's columns (Bass, Tone, Slap and R) and the Glorious Drum's rim hits (ka),
 * found in each drum theme's {@code note/label} folder.
 */
@OnlyIn(Dist.CLIENT)
public enum DrumIcon {
    /** Kicks and other low, deep hits */
    BASS("0"),
    /** Toms and other open, ringing hits */
    TONE("1"),
    /** Snares and other sharp, bright hits */
    SLAP("2"),
    /** Cymbals, hi-hats and other metallic sounds */
    METAL("3"),
    /** Cross-sticks, rim shots and short clicks, on the left of the pads */
    RIM_LEFT("rim_left"),
    /** Cross-sticks, rim shots and short clicks, on the right of the pads */
    RIM_RIGHT("rim_right");

    private final String fileName;

    DrumIcon(final String fileName) {
        this.fileName = fileName;
    }

    /**
     * @return This icon's path from its theme's root
     */
    public String getPath() {
        return "note/label/" + fileName + ".png";
    }
}
