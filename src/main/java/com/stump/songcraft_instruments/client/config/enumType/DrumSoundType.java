package com.stump.songcraft_instruments.client.config.enumType;

import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.DrumIcon;
import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.SoundOption;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

import static com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.DrumIcon.*;

/**
 * The Drum's sounds: the drums and cymbals of the games in the team's instrument plan.
 * The pad sound types list each pad's icon in sound order, picked by listening to (and measuring) what the pad plays,
 * then evened out where needed so the pads look balanced on screen.
 */
@OnlyIn(Dist.CLIENT)
public enum DrumSoundType implements LayoutSoundType {
    HATO_CAJON(LayoutSoundType.DRUM_PADS, () -> new SoundOption(SCSounds.HEARTOPIA_CAJON),
        BASS, TONE, TONE, BASS, SLAP, TONE, TONE, SLAP),
    HATO_CONGA_BONGOS(LayoutSoundType.DRUM_PADS, () -> new SoundOption(SCSounds.HEARTOPIA_CONGA_BONGOS),
        TONE, TONE, TONE, TONE, SLAP, SLAP, BASS, BASS),
    FF14_BONGO(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.FF14_BONGO),
        BASS, BASS, BASS, BASS, TONE, TONE, TONE, TONE),
    SKY_DRUM(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_DRUM),
        TONE, SLAP, SLAP, TONE, SLAP, RIM_LEFT, RIM_RIGHT, SLAP),
    SKY_DUNDUN(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_DUNDUN),
        BASS, TONE, TONE, BASS, TONE, SLAP, SLAP, TONE),
    SKY_FORTUNE_DRUM(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_FORTUNE_DRUM),
        BASS, BASS, TONE, TONE),
    FF14_MARCHING_DRUMS(3, () -> new SoundOption(SCSounds.FF14_MARCHING_DRUMS)),
    FF14_DRUM_KIT(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.FF14_DRUM_KIT),
        BASS, BASS, SLAP, SLAP, TONE, TONE, METAL, METAL),
    GW2_FRAME_DRUM(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.GW2_FRAME_DRUM),
        SLAP, BASS, BASS, BASS, SLAP, TONE, TONE, TONE, TONE, TONE),
    SKY_TR_909(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_TR_909),
        BASS, SLAP, SLAP, BASS, TONE, METAL, METAL, TONE),
    SKY_DANCE(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_DANCE),
        SLAP, TONE, SLAP, RIM_LEFT, BASS, RIM_RIGHT),
    SKY_CYMBALS(LayoutSoundType.PADS, () -> new SoundOption(SCSounds.SKY_CYMBALS),
        METAL, METAL, METAL, METAL);

    private final int rows;
    private final Supplier<SoundOption> soundArr;
    private final DrumIcon[] padIcons;
    private DrumSoundType(final int rows, final Supplier<SoundOption> soundType, final DrumIcon... padIcons) {
        this.rows = rows;
        this.soundArr = soundType;
        this.padIcons = padIcons;
    }

    @Override
    public Supplier<SoundOption> getSoundArr() {
        return soundArr;
    }

    @Override
    public int rows() {
        return rows;
    }

    @Override
    public @Nullable DrumIcon[] padIcons() {
        return (padIcons.length == 0) ? null : padIcons;
    }
}
