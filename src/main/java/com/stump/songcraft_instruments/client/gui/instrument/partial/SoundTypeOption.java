package com.stump.songcraft_instruments.client.gui.instrument.partial;

import com.stump.songcraft_instruments.client.config.enumType.SoundType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;

/**
 * The sound types an instrument can switch between, via a button next to its volume slider.
 * @see InstrumentScreen#soundTypeOption
 *
 * @param values All sound types of the instrument
 * @param config The config value storing the chosen sound type
 * @param buttonKey The translation key of the button cycling through the sound types
 */
@OnlyIn(Dist.CLIENT)
public record SoundTypeOption<T extends Enum<T> & SoundType>(
    T[] values,
    EnumValue<T> config,
    String buttonKey
) {}
