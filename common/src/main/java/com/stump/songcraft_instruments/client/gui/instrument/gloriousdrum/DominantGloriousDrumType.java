package com.stump.songcraft_instruments.client.gui.instrument.gloriousdrum;

import com.stump.songcraft_instruments.networking.buttonidentifier.GloriousDrumButtonType;

import java.util.Locale;

public enum DominantGloriousDrumType {
    DON, KA, BOTH;

    public static final String DDT_KEY = "button.songcraft_instruments.dominantDrumType";

    public String getKey() {
        return (this == BOTH)
            ? (DDT_KEY + ".both")
            : ((this == KA) ? GloriousDrumButtonType.KA : GloriousDrumButtonType.DON).getTransKey();
    }

    public String getDescKey() {
        return DDT_KEY + "." + name().toLowerCase(Locale.ENGLISH) + ".tooltip";
    }
}
