package com.stump.songcraft_instruments.client.gui.instrument.drumset;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.label.INoteLabel;
import com.stump.songcraft_instruments.client.gui.options.partial.LabelOptionsScreen;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import org.jetbrains.annotations.Nullable;

public class DrumsetOptionsScreen extends LabelOptionsScreen<DrumsetNoteLabel> {

    public DrumsetOptionsScreen(@Nullable InstrumentScreen screen) {
        super(screen);
    }

    @Override
    public INoteLabel[] getLabels() {
        return DrumsetNoteLabel.availableVals();
    }

    @Override
    protected EnumValue<DrumsetNoteLabel> labelConfig() {
        return ModClientConfigs.DRUMSET_LABEL_TYPE;
    }
}
