package com.stump.songcraft_instruments.client.config.enums;

import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.SoundOption;

import java.util.function.Supplier;

public enum PipaSoundType implements LayoutSoundType {
    REGULAR(3, () -> new SoundOption(SCSounds.PIPA_REGULAR)),
    TREMOLO(3, () -> new SoundOption(SCSounds.PIPA_TERMOLO)),
    SKY_PIPA(2, () -> new SoundOption(SCSounds.SKY_PIPA)),
    WWM_PIPA(3, () -> new SoundOption(SCSounds.WWM_3));

    private final int rows;
    private final Supplier<SoundOption> soundArr;
    private PipaSoundType(final int rows, final Supplier<SoundOption> soundType) {
        this.rows = rows;
        this.soundArr = soundType;
    }

    @Override
    public Supplier<SoundOption> getSoundArr() {
        return soundArr;
    }

    @Override
    public int rows() {
        return rows;
    }
}
