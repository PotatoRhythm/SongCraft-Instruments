package com.stump.songcraft_instruments.client.config.enums;

import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.SoundOption;

import java.util.function.Supplier;

public enum BassGuitarSoundType implements SoundType {
    PICKED(() -> new SoundOption(SCSounds.BASS_PICKED, true)),
    FINGER(() -> new SoundOption(SCSounds.BASS_FINGER, true)),
    SLAP(() -> new SoundOption(SCSounds.BASS_SLAP, true));

    private final Supplier<SoundOption> soundArr;
    private BassGuitarSoundType(final Supplier<SoundOption> soundType) {
        this.soundArr = soundType;
    }

    @Override
    public Supplier<SoundOption> getSoundArr() {
        return soundArr;
    }
}