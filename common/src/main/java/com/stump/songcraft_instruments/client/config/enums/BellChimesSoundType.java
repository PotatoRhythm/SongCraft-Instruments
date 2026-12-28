package com.stump.songcraft_instruments.client.config.enums;

import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.SoundOption;

import java.util.function.Supplier;

/**
 * The Bell Chimes' sounds: the bells and chimes of the games in the team's instrument plan.
 */
public enum BellChimesSoundType implements LayoutSoundType {
    SKY_BELLS(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_BELLS)),
    SKY_SMALL_BELL(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_SMALL_BELL)),
    WWM_FANGXIANG_CHIMES(3, () -> new SoundOption(SCSounds.WWM_2)),
    GW2_MAGNANIMOUS_CHOIR_BELL(2, () -> new SoundOption(SCSounds.GW2_BELL)),
    GW2_UNBREAKABLE_CHOIR_BELL(3, () -> new SoundOption(SCSounds.GW2_PELL));

    private final int rows;
    private final Supplier<SoundOption> soundArr;
    private BellChimesSoundType(final int rows, final Supplier<SoundOption> soundType) {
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
