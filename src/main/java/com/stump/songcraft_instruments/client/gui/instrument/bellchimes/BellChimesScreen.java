package com.stump.songcraft_instruments.client.gui.instrument.bellchimes;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enumType.BellChimesSoundType;
import com.stump.songcraft_instruments.client.config.enumType.SoundType;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentThemeLoader;
import com.stump.songcraft_instruments.client.gui.instrument.partial.SoundTypeOption;
import com.stump.songcraft_instruments.client.gui.instrument.partial.layout.LayoutGridInstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.layout.LayoutPadScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The Bell Chimes' note grid, for the bells and chimes.
 * Choosing a sound played on pads switches over to its pads.
 */
@OnlyIn(Dist.CLIENT)
public class BellChimesScreen extends LayoutGridInstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(SCInstrumentMod.MODID, "bell_chimes");

    /**
     * @return The screen for the chosen sound type: the pads or the note grid
     */
    public static InstrumentScreen create() {
        return LayoutGridInstrumentScreen.create(new BellChimesScreen());
    }

    public BellChimesScreen() {}
    public BellChimesScreen(final SoundType soundType) {
        super(soundType);
    }

    @Override
    protected InstrumentScreen newGridScreen(final SoundType soundType) {
        return new BellChimesScreen(soundType);
    }

    @Override
    public ResourceLocation getInstrumentId() {
        return INSTRUMENT_ID;
    }

    @Override
    public SoundTypeOption<BellChimesSoundType> soundTypeOption() {
        return new SoundTypeOption<>(BellChimesSoundType.values(), ModClientConfigs.BELL_CHIMES_SOUND_TYPE,
            "button.songcraft_instruments.bell_chimes.soundType");
    }


    public static final InstrumentThemeLoader THEME_LOADER = new InstrumentThemeLoader(INSTRUMENT_ID);
    @Override
    public InstrumentThemeLoader getThemeLoader() {
        return THEME_LOADER;
    }

    /** The pads take this instrument's colours onto the Djem Djem Drum's textures */
    public static final InstrumentThemeLoader PAD_THEME_LOADER = LayoutPadScreen.themeLoader(INSTRUMENT_ID);
    @Override
    protected InstrumentThemeLoader padThemeLoader() {
        return PAD_THEME_LOADER;
    }
}
