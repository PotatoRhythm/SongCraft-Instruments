package com.stump.songcraft_instruments.client.gui.instrument.djemdjemdrum;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.label.INoteLabel;
import com.stump.songcraft_instruments.client.gui.options.partial.LabelOptionsScreen;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import org.jetbrains.annotations.Nullable;

public class DjemDjemDrumOptionsScreen extends LabelOptionsScreen<DjemDjemDrumNoteLabel> {
    public DjemDjemDrumOptionsScreen(@Nullable InstrumentScreen screen) {
        super(screen);
    }

    @Override
    public INoteLabel[] getLabels() {
        return DjemDjemDrumNoteLabel.availableVals();
    }

    @Override
    protected EnumValue<DjemDjemDrumNoteLabel> labelConfig() {
        return ModClientConfigs.DJEM_DJEM_DRUM_LABEL_TYPE;
    }
}
