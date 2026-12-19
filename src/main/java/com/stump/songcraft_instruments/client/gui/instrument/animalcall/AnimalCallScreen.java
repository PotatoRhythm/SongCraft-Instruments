package com.stump.songcraft_instruments.client.gui.instrument.animalcall;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enumType.AnimalCallSoundType;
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
 * The Animal Call's note grid, for Sky's animal calls and krill horn.
 * Choosing a sound played on pads switches over to its pads.
 */
@OnlyIn(Dist.CLIENT)
public class AnimalCallScreen extends LayoutGridInstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(SCInstrumentMod.MODID, "animal_call");

    /**
     * @return The screen for the chosen sound type: the pads or the note grid
     */
    public static InstrumentScreen create() {
        return LayoutGridInstrumentScreen.create(new AnimalCallScreen());
    }

    public AnimalCallScreen() {}
    public AnimalCallScreen(final SoundType soundType) {
        super(soundType);
    }

    @Override
    protected InstrumentScreen newGridScreen(final SoundType soundType) {
        return new AnimalCallScreen(soundType);
    }

    @Override
    public ResourceLocation getInstrumentId() {
        return INSTRUMENT_ID;
    }

    @Override
    public SoundTypeOption<AnimalCallSoundType> soundTypeOption() {
        return new SoundTypeOption<>(AnimalCallSoundType.values(), ModClientConfigs.ANIMAL_CALL_SOUND_TYPE,
            "button.songcraft_instruments.animal_call.soundType");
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
