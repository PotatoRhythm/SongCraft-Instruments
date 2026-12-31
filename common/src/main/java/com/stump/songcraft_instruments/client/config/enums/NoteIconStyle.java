package com.stump.songcraft_instruments.client.config.enums;

import java.util.Locale;

/**
 * The style of the buttons and note symbols drawn on grid instruments.
 */
public enum NoteIconStyle {
    /** Uses whichever style the instrument specifies as its default */
    INSTRUMENT_DEFAULT,
    /** The original Genshin note symbols */
    GENSHIN,
    /** Guild Wars 2 buttons, which have their note letters built in */
    GW2,
    /** Jianpu-style numbered notation, with dots marking the lower/higher octaves */
    JIANPU;

    public String getKey() {
        return "button.songcraft_instruments.note_icon_style." + name().toLowerCase(Locale.ROOT);
    }
}
